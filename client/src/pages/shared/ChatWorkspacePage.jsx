import { Avatar, Input, Modal, Select, Space, Tooltip, Typography } from '../../components/common/primitives';
import { PlusOutlined, SendOutlined, UserOutlined, WarningOutlined } from '@ant-design/icons';
import { useCallback, useMemo } from 'react';
import { getRoleLabel, getRoleTone } from '../../config/roleUi';
import { useChatWorkspace, extractUserId, extractUserInfo } from '../../hooks';
import { useUserStore } from '../../store/userStore';
import { checkHasBadWords, getModerationWarning } from '../../utils/contentModeration';
import { AppButton, ChatShell, EmptyState, FieldHint, StatusTag } from '../../components/common';
import styles from './ChatWorkspacePage.module.css';

const { Paragraph } = Typography;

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
    const {
        active,
        activeConversation,
        contactKeyword,
        contactLoading,
        contactModalOpen,
        contactOptions,
        displayConversations,
        draft,
        getLastMessage,
        getUnreadCount,
        handleAddContact,
        handleCloseContactModal,
        handleSearchContacts,
        handleSend,
        loading,
        messages,
        msgEndRef,
        openContactModal,
        selectedContactId,
        sending,
        setActive,
        setContactKeyword,
        setDraft,
        setSelectedContactId
    } = useChatWorkspace({
        listPath,
        getMessagesPath,
        sendPath,
        targetsPath,
        readOnly,
        contactRoles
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
    ), [active, displayConversations, getLastMessage, getUnreadCount, loading, openContactModal, readOnly, setActive]);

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
    ), [currentUserId, messages, msgEndRef, readOnly, renderMessageContent]);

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
                    onChange={(event) => setDraft(event.target.value)}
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
