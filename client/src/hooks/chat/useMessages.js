import { message } from '../../components/common/primitives';
import { useCallback, useEffect, useRef, useState } from 'react';
import api from '../../api';
import { checkHasBadWords, getModerationWarning, moderateText } from '../../utils/contentModeration';
import {
    extractUserInfo,
    mergeIncomingMessage,
    normalizeMessage,
    parsePositiveInteger,
    updateConversationPreview,
    upsertConversation
} from './helpers';

const useMessages = ({
    active,
    activeConversation,
    currentUserId,
    getMessagesPath,
    manualTarget,
    readOnly,
    sendPath,
    setConversations
}) => {
    const [messages, setMessages] = useState([]);
    const [draft, setDraft] = useState('');
    const [sending, setSending] = useState(false);
    const msgEndRef = useRef(null);

    const scrollToBottom = useCallback((smooth = true) => {
        setTimeout(() => msgEndRef.current?.scrollIntoView({ behavior: smooth ? 'smooth' : 'auto' }), 50);
    }, []);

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

    useEffect(() => {
        loadMessages(active);
    }, [active, loadMessages]);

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
        } catch (error) {
            setMessages((prev) => prev.filter((item) => String(item.id) !== optimisticId));
            setDraft(rawText);
            message.error(error?.response?.data?.message || '发送失败');
        } finally {
            setSending(false);
        }
    }, [active, activeConversation, currentUserId, draft, manualTarget, readOnly, scrollToBottom, sendPath, setConversations]);

    return {
        appendMessage,
        draft,
        handleSend,
        loadMessages,
        messages,
        msgEndRef,
        sending,
        setDraft,
        setMessages
    };
};

export default useMessages;

