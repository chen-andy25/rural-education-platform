import { Avatar, Input, Modal, Select, Space, Tooltip, Typography, message } from '../../components/common/primitives';
import { PlusOutlined, SendOutlined, UserOutlined, WarningOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import api from '../../api';
import { getRoleLabel, getRoleTone } from '../../config/roleUi';
import { useChatRealtime } from '../../hooks';
import { useUserStore } from '../../store/userStore';
import { moderateText, checkHasBadWords, getModerationWarning } from '../../utils/contentModeration';
import { AppButton, ChatShell, EmptyState, FieldHint, StatusTag } from '../../components/common';
import styles from './ChatWorkspacePage.module.css';

const { Paragraph } = Typography;
const DEFAULT_USER_INFO = { name: '未知用户', role: '', username: '' };

const parsePositiveInteger = (value) => {
    const parsedValue = Number(value);
    return Number.isInteger(parsedValue) && parsedValue > 0 ? parsedValue : null;
};

const extractUserId = (item) => {
    if (!item) return null;
    if (item.user?.id) return item.user.id;
    if (item.user_id) return item.user_id;
    if (item.id) return item.id;
    return null;
};

const extractUserInfo = (item) => {
    if (!item) return DEFAULT_USER_INFO;
    const user = item.user || item;
    return {
        name: user?.name || user?.username || '未知用户',
        role: user?.role || '',
        username: user?.username || ''
    };
};

const normalizeConversation = (item) => ({
    ...item,
    user_id: extractUserId(item),
    id: extractUserId(item),
    ...extractUserInfo(item)
});

const normalizeMessage = (item) => {
    const isModerated = checkHasBadWords(item.message);
    const displayText = isModerated ? moderateText(item.message) : item.message;
    return {
        id: item.id,
        sender_id: item.senderId || item.sender_id,
        receiver_id: item.receiverId || item.receiver_id,
        message: item.message,
        type: item.type,
        status: item.status,
        created_at: item.createdAt || item.created_at,
        isModerated,
        displayText
    };
};

const ChatWorkspacePage = ({
    title,
    listPath,
    getMessagesPath,
    sendPath,
    targetsPath = '',
    readOnly = false,
    contactRoles = []
}) => {
    const currentUserId = useUserStore((state) => state.user?.id);
    const [loading, setLoading] = useState(false);
    const [sending, setSending] = useState(false);
    const [conversations, setConversations] = useState([]);
    const [active, setActive] = useState(null);
    const [manualTarget, setManualTarget] = useState(null);
    const [messages, setMessages] = useState([]);
    const [draft, setDraft] = useState('');
    const [contactModalOpen, setContactModalOpen] = useState(false);
    const [contactLoading, setContactLoading] = useState(false);
    const [contactKeyword, setContactKeyword] = useState('');
    const [contactOptions, setContactOptions] = useState([]);
    const [selectedContactId, setSelectedContactId] = useState(null);
    const msgEndRef = useRef(null);

    const displayConversations = useMemo(() => {
        if (!manualTarget) return conversations;
        const exists = conversations.some((item) => String(extractUserId(item)) === String(extractUserId(manualTarget)));
        return exists ? conversations : [manualTarget, ...conversations];
    }, [conversations, manualTarget]);

    const activeConversation = useMemo(
        () => displayConversations.find((item) => String(extractUserId(item)) === String(active)),
        [displayConversations, active]
    );

    const getLastMessage = (item) => {
        if (!item) return '';
        if (item.lastMessage?.message) return item.lastMessage.message;
        if (item.last_message) return item.last_message;
        if (item.message) return item.message;
        return '';
    };

    const getUnreadCount = (item) => {
        if (!item) return 0;
        if (item.unreadCount !== undefined) return item.unreadCount;
        if (item.unread_count !== undefined) return item.unread_count;
        return 0;
    };

    const loadConversations = useCallback(async ({ silent = false } = {}) => {
        if (!silent) setLoading(true);
        try {
            const response = await api.get(listPath);
            const rows = (response?.data?.data || []).map(normalizeConversation);

            setConversations(rows);

            if (rows.length > 0) {
                setActive((prev) => prev ?? extractUserId(rows[0]));
            } else {
                setActive(null);
                setManualTarget(null);
            }
        } catch (error) {
            if (!silent) {
                message.error(error?.response?.data?.message || '加载会话失败');
            }
        } finally {
            if (!silent) setLoading(false);
        }
    }, [listPath]);

    const loadMessages = useCallback(async (targetId, { silent = false } = {}) => {
        if (!targetId) return;
        try {
            const response = await api.get(getMessagesPath(targetId));
            setMessages((response?.data?.data || []).map(normalizeMessage));
            setTimeout(() => msgEndRef.current?.scrollIntoView({ behavior: 'smooth' }), 100);
        } catch (error) {
            if (!silent) {
                message.error(error?.response?.data?.message || '加载消息失败');
            }
        }
    }, [getMessagesPath]);

    const handleSend = useCallback(async () => {
        if (readOnly) return;
        if (!active || !draft.trim()) return;

        const numericUserId = parsePositiveInteger(active);
        if (!numericUserId) {
            message.error('无效的沟通对象，请重新选择');
            return;
        }

        const rawText = draft.trim();
        const nextText = checkHasBadWords(rawText) ? moderateText(rawText) : rawText;

        if (nextText !== rawText) {
            message.warning(getModerationWarning());
        }

        setSending(true);
        try {
            await api.post(sendPath, {
                receiverId: numericUserId,
                message: nextText
            });
            setDraft('');
            await loadMessages(active);
            await loadConversations();
        } catch (error) {
            message.error(error?.response?.data?.message || '发送失败');
        } finally {
            setSending(false);
        }
    }, [active, draft, loadConversations, loadMessages, readOnly, sendPath]);

    const handleDraftChange = useCallback((event) => {
        setDraft(event.target.value);
    }, []);

    const loadContactOptions = useCallback(async (keyword = '') => {
        setContactLoading(true);
        try {
            const params = {
                roles: contactRoles.length > 0 ? contactRoles.join(',') : undefined,
                keyword: keyword || undefined,
                limit: 100
            };
            const response = await api.get(targetsPath, { params });
            setContactOptions(response?.data?.data || []);
        } catch (error) {
            message.error(error?.response?.data?.message || '加载沟通对象失败');
        } finally {
            setContactLoading(false);
        }
    }, [contactRoles, targetsPath]);

    const openContactModal = useCallback(async () => {
        setContactKeyword('');
        setSelectedContactId(null);
        setContactModalOpen(true);
        await loadContactOptions('');
    }, [loadContactOptions]);

    const handleSearchContacts = useCallback(async () => {
        await loadContactOptions(contactKeyword.trim());
    }, [contactKeyword, loadContactOptions]);

    const handleAddContact = useCallback(() => {
        if (!selectedContactId) return;

        const picked = contactOptions.find((item) => String(item.id ?? item.user_id) === String(selectedContactId));
        if (!picked) return;

        const pickedUserId = parsePositiveInteger(picked.id ?? picked.user_id);
        if (!pickedUserId) return;

        const conversation = {
            user_id: pickedUserId,
            id: pickedUserId,
            username: picked.username,
            name: picked.name,
            role: picked.role,
            avatar: picked.avatar,
            last_message: '',
            unread_count: 0
        };

        setManualTarget(conversation);
        setActive(pickedUserId);
        setMessages([]);
        setContactModalOpen(false);
    }, [contactOptions, selectedContactId]);

    const handleCloseContactModal = useCallback(() => setContactModalOpen(false), []);

    useEffect(() => {
        loadConversations();
    }, [loadConversations]);

    useEffect(() => {
        loadMessages(active);
    }, [active, loadMessages]);

    const handleRealtimeRefresh = useCallback(async () => {
        await loadConversations({ silent: true });
        if (active) {
            await loadMessages(active, { silent: true });
        }
    }, [active, loadConversations, loadMessages]);

    const handleRealtimeMessage = useCallback(async (payload) => {
        if (!payload) return;

        const relatedUserId =
            Number(payload.sender_id) === Number(currentUserId)
                ? payload.receiver_id
                : payload.sender_id;

        if (String(relatedUserId) === String(active)) {
            await loadMessages(active, { silent: true });
        }

        await loadConversations({ silent: true });
    }, [active, currentUserId, loadConversations, loadMessages]);

    useChatRealtime({
        enabled: Boolean(currentUserId),
        onRefresh: handleRealtimeRefresh,
        onMessage: handleRealtimeMessage
    });

    const renderMessageContent = useCallback((item) => {
        if (item.isModerated) {
            return (
                <div className={styles.messageContent}>
                    <Paragraph className={styles.messageParagraph}>{item.displayText}</Paragraph>
                    <Tooltip title={getModerationWarning()}>
                        <FieldHint className={styles.moderationFlag}>
                            <WarningOutlined /> 已自动审核
                        </FieldHint>
                    </Tooltip>
                </div>
            );
        }

        return <Paragraph className={styles.messageParagraph}>{item.displayText}</Paragraph>;
    }, []);

    const sidebarContent = useMemo(() => (
        <div className={styles.sidebarList}>
            {displayConversations.length === 0 && !loading ? (
                <EmptyState
                    title="暂无会话"
                    description="点击新增沟通对象后，就可以开始交流。"
                    actions={!readOnly ? <AppButton icon={<PlusOutlined />} onClick={openContactModal}>新增沟通对象</AppButton> : null}
                />
            ) : null}
            {displayConversations.map((item) => {
                const itemUserId = extractUserId(item);
                const isActive = String(active) === String(itemUserId);
                const userInfo = extractUserInfo(item);
                const lastMessage = getLastMessage(item);
                const unread = getUnreadCount(item);

                return (
                    <button
                        key={itemUserId}
                        type="button"
                        onClick={() => setActive(itemUserId)}
                        className={[styles.conversationItem, isActive && styles.conversationItemActive].filter(Boolean).join(' ')}
                    >
                        <Avatar
                            size={38}
                            icon={<UserOutlined />}
                            className={[styles.conversationAvatar, isActive && styles.conversationAvatarActive].filter(Boolean).join(' ')}
                        />
                        <div className={styles.conversationMeta}>
                            <div className={styles.conversationHeader}>
                                <span className={styles.conversationName}>{userInfo.name}</span>
                                {userInfo.role ? (
                                    <StatusTag tone={getRoleTone(userInfo.role)}>
                                        {getRoleLabel(userInfo.role)}
                                    </StatusTag>
                                ) : null}
                                {unread > 0 ? <StatusTag tone="error">{unread}</StatusTag> : null}
                            </div>
                            <div className={styles.conversationSnippet} title={lastMessage || '暂无消息'}>
                                {lastMessage || '暂无消息'}
                            </div>
                        </div>
                    </button>
                );
            })}
        </div>
    ), [displayConversations, loading, readOnly, openContactModal, active]);

    const messageContent = useMemo(() => (
        <div className={styles.messageViewport}>
            {messages.length === 0 ? (
                <EmptyState
                    title="暂无消息"
                    description={readOnly ? '当前选中的会话还没有聊天记录。' : '发送第一条消息，开始这次沟通。'}
                />
            ) : null}
            {messages.map((item) => {
                const isMine = Number(item.sender_id) === Number(currentUserId);
                return (
                    <div key={item.id} className={[styles.messageRow, isMine && styles.messageRowMine].filter(Boolean).join(' ')}>
                        <div className={[styles.messageBubble, isMine && styles.messageBubbleMine].filter(Boolean).join(' ')}>
                            {renderMessageContent(item)}
                            <span className={[styles.messageTime, isMine && styles.messageTimeMine].filter(Boolean).join(' ')}>
                                {item.created_at}
                            </span>
                        </div>
                    </div>
                );
            })}
            <div ref={msgEndRef} />
        </div>
    ), [messages, readOnly, currentUserId, renderMessageContent]);

    const composer = !readOnly ? (
        <div className={styles.composer}>
            {checkHasBadWords(draft) ? (
                <div className={styles.composerWarning}>
                    <FieldHint className={styles.composerWarningText}>
                        <WarningOutlined /> 检测到不文明用语，发送时将自动用 * 号屏蔽
                    </FieldHint>
                </div>
            ) : null}
            <div className={styles.composerRow}>
                <Input
                    className={styles.composerInput}
                    value={draft}
                    onChange={handleDraftChange}
                    onPressEnter={handleSend}
                    placeholder="输入消息..."
                    size="large"
                />
                <AppButton
                    className={styles.composerButton}
                    icon={<SendOutlined />}
                    loading={sending}
                    onClick={handleSend}
                    size="large"
                >
                    发送
                </AppButton>
            </div>
        </div>
    ) : null;

    return (
        <>
            <ChatShell
                title={title}
                subtitle={readOnly ? '只读查看当前聊天主链路，不影响现有会话结构。' : '统一的自然风格聊天工作台，支持实时刷新与内容审核。'}
                toolbar={!readOnly ? <AppButton variant="soft" icon={<PlusOutlined />} onClick={openContactModal}>新增沟通对象</AppButton> : null}
                sidebar={sidebarContent}
                content={messageContent}
                composer={composer}
                sidebarTitle={`会话列表${loading ? ' · 加载中' : ''}`}
                contentTitle={activeConversation ? `${readOnly ? '监控' : '与'} ${extractUserInfo(activeConversation).name} 的对话` : '请选择会话'}
            />

            {!readOnly && (
                <Modal
                    title="新增沟通对象"
                    open={contactModalOpen}
                    onCancel={handleCloseContactModal}
                    onOk={handleAddContact}
                    okText="开始沟通"
                    confirmLoading={contactLoading}
                    destroyOnClose
                >
                    <Space.Compact className={[styles.compactFullWidth, styles.modalSearch].join(' ')}>
                        <Input
                            placeholder="按姓名或用户名搜索"
                            value={contactKeyword}
                            onChange={(event) => setContactKeyword(event.target.value)}
                            onPressEnter={handleSearchContacts}
                        />
                        <AppButton variant="outline" onClick={handleSearchContacts}>搜索</AppButton>
                    </Space.Compact>
                    <Select
                        className={styles.modalSelect}
                        placeholder="选择沟通对象"
                        loading={contactLoading}
                        value={selectedContactId}
                        onChange={setSelectedContactId}
                        options={contactOptions.map((item) => ({
                            value: item.id ?? item.user_id,
                            label: `${item.name || item.username || '未知'} (${getRoleLabel(item.role)})`
                        }))}
                        showSearch
                        optionFilterProp="label"
                    />
                </Modal>
            )}
        </>
    );
};

export default ChatWorkspacePage;
