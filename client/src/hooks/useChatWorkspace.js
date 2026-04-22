import { message } from '../components/common/primitives';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import api from '../api';
import useChatRealtime from './useChatRealtime';
import { moderateText, checkHasBadWords, getModerationWarning } from '../utils/contentModeration';
import { useUserStore } from '../store/userStore';

const DEFAULT_USER_INFO = { name: '未知用户', role: '', username: '' };
const OPTIMISTIC_MESSAGE_WINDOW_MS = 10000;

const parsePositiveInteger = (value) => {
    const parsedValue = Number(value);
    return Number.isInteger(parsedValue) && parsedValue > 0 ? parsedValue : null;
};

export const extractUserId = (item) => {
    if (!item) return null;
    if (item.user?.id) return item.user.id;
    if (item.user_id) return item.user_id;
    if (item.id) return item.id;
    return null;
};

export const extractUserInfo = (item) => {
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

export const normalizeMessage = (item) => {
    const isModerated = checkHasBadWords(item.message);
    const displayText = isModerated ? moderateText(item.message) : item.message;
    return {
        id: item.id,
        sender_id: item.sender_id,
        receiver_id: item.receiver_id,
        message: item.message,
        type: item.type,
        status: item.status,
        created_at: item.created_at,
        isModerated,
        displayText
    };
};

const upsertConversation = (conversations, nextConversation) => {
    const nextId = String(extractUserId(nextConversation));
    const remaining = conversations.filter((item) => String(extractUserId(item)) !== nextId);
    return [nextConversation, ...remaining];
};

const updateConversationPreview = (conversation, messagePayload, currentUserId) => {
    const unread = Number(messagePayload.sender_id) === Number(currentUserId)
        ? 0
        : Math.max(1, Number(conversation.unread_count || 0) + 1);

    return {
        ...conversation,
        last_message: messagePayload.message,
        last_message_at: messagePayload.created_at,
        unread_count: unread
    };
};

const dedupeMessages = (messages) => {
    const seenIds = new Set();
    return messages.filter((item) => {
        const key = String(item.id);
        if (seenIds.has(key)) {
            return false;
        }
        seenIds.add(key);
        return true;
    });
};

const toTimestamp = (value) => {
    const timestamp = new Date(value).getTime();
    return Number.isNaN(timestamp) ? 0 : timestamp;
};

const findOptimisticMessageIndex = (messages, incomingMessage, currentUserId) => messages.findIndex((item) =>
    String(item.id).startsWith('temp-')
        && item.status === 'sending'
        && Number(incomingMessage.sender_id) === Number(currentUserId)
        && Number(item.sender_id) === Number(incomingMessage.sender_id)
        && Number(item.receiver_id) === Number(incomingMessage.receiver_id)
        && item.message === incomingMessage.message
        && Math.abs(toTimestamp(item.created_at) - toTimestamp(incomingMessage.created_at)) <= OPTIMISTIC_MESSAGE_WINDOW_MS
);

const mergeIncomingMessage = (messages, incomingMessage, currentUserId) => {
    const sameIdIndex = messages.findIndex((item) => String(item.id) === String(incomingMessage.id));
    if (sameIdIndex >= 0) {
        const nextMessages = [...messages];
        nextMessages[sameIdIndex] = incomingMessage;
        return dedupeMessages(nextMessages);
    }

    const optimisticIndex = findOptimisticMessageIndex(messages, incomingMessage, currentUserId);
    if (optimisticIndex >= 0) {
        const nextMessages = [...messages];
        nextMessages[optimisticIndex] = incomingMessage;
        return dedupeMessages(nextMessages);
    }

    return dedupeMessages([...messages, incomingMessage]);
};

const useChatWorkspace = ({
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

    const getLastMessage = useCallback((item) => {
        if (!item) return '';
        if (item.last_message) return item.last_message;
        if (item.message) return item.message;
        return '';
    }, []);

    const getUnreadCount = useCallback((item) => {
        if (!item) return 0;
        if (item.unread_count !== undefined) return item.unread_count;
        return 0;
    }, []);

    const scrollToBottom = useCallback((smooth = true) => {
        setTimeout(() => msgEndRef.current?.scrollIntoView({ behavior: smooth ? 'smooth' : 'auto' }), 50);
    }, []);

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
            scrollToBottom(!silent);
        } catch (error) {
            if (!silent) {
                message.error(error?.response?.data?.message || '加载消息失败');
            }
        }
    }, [getMessagesPath, scrollToBottom]);

    const appendMessage = useCallback((incomingMessage) => {
        const normalized = normalizeMessage(incomingMessage);
        setMessages((prev) => mergeIncomingMessage(prev, normalized, currentUserId));
        scrollToBottom();
        return normalized;
    }, [currentUserId, scrollToBottom]);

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

        const optimisticId = `temp-${Date.now()}`;
        const optimisticMessage = normalizeMessage({
            id: optimisticId,
            sender_id: currentUserId,
            receiver_id: numericUserId,
            message: nextText,
            type: 'text',
            status: 'sending',
            created_at: new Date().toISOString()
        });

        setDraft('');
        setSending(true);
        setMessages((prev) => [...prev, optimisticMessage]);
        setConversations((prev) => {
            const baseConversation = activeConversation || manualTarget || {
                user_id: numericUserId,
                id: numericUserId,
                ...extractUserInfo(activeConversation || manualTarget)
            };
            return upsertConversation(prev, updateConversationPreview(baseConversation, optimisticMessage, currentUserId));
        });
        scrollToBottom();

        try {
            const response = await api.post(sendPath, {
                receiver_id: numericUserId,
                message: nextText
            });
            const persisted = normalizeMessage(response?.data?.data || optimisticMessage);
            setMessages((prev) => mergeIncomingMessage(
                prev.filter((item) => String(item.id) !== optimisticId),
                persisted,
                currentUserId
            ));
            setConversations((prev) => {
                const baseConversation = activeConversation || manualTarget || {
                    user_id: numericUserId,
                    id: numericUserId,
                    ...extractUserInfo(activeConversation || manualTarget)
                };
                return upsertConversation(prev, updateConversationPreview(baseConversation, persisted, currentUserId));
            });
            await loadConversations({ silent: true });
        } catch (error) {
            setMessages((prev) => prev.filter((item) => String(item.id) !== optimisticId));
            setDraft(rawText);
            message.error(error?.response?.data?.message || '发送失败');
            await loadConversations({ silent: true });
        } finally {
            setSending(false);
        }
    }, [active, activeConversation, currentUserId, draft, loadConversations, manualTarget, readOnly, scrollToBottom, sendPath]);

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

    useEffect(() => {
        loadConversations();
    }, [loadConversations]);

    useEffect(() => {
        loadMessages(active);
    }, [active, loadMessages]);

    const handleRealtimeRefresh = useCallback(async () => {
        await loadConversations({ silent: true });
    }, [loadConversations]);

    const handleRealtimeMessage = useCallback(async (payload) => {
        if (!payload) return;
        const normalized = normalizeMessage(payload);
        const relatedUserId =
            Number(normalized.sender_id) === Number(currentUserId)
                ? normalized.receiver_id
                : normalized.sender_id;

        if (String(relatedUserId) === String(active)) {
            appendMessage(normalized);
        }

        setConversations((prev) => {
            const targetConversation = prev.find((item) => String(extractUserId(item)) === String(relatedUserId))
                || manualTarget
                || {
                    user_id: relatedUserId,
                    id: relatedUserId,
                    ...extractUserInfo(activeConversation)
                };
            return upsertConversation(prev, updateConversationPreview(targetConversation, normalized, currentUserId));
        });
        await loadConversations({ silent: true });
    }, [active, activeConversation, appendMessage, currentUserId, loadConversations, manualTarget]);

    useChatRealtime({
        enabled: Boolean(currentUserId),
        onRefresh: handleRealtimeRefresh,
        onMessage: handleRealtimeMessage
    });

    return {
        active,
        activeConversation,
        contactKeyword,
        contactLoading,
        contactModalOpen,
        contactOptions,
        conversations,
        displayConversations,
        draft,
        getLastMessage,
        getUnreadCount,
        handleAddContact,
        handleCloseContactModal: () => setContactModalOpen(false),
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
    };
};

export default useChatWorkspace;
