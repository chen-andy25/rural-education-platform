import { useCallback } from 'react';
import useChatRealtime from './useChatRealtime';
import useConversations from './chat/useConversations';
import useMessages from './chat/useMessages';
import useContactPicker from './chat/useContactPicker';
import {
    extractUserId,
    extractUserInfo,
    normalizeMessage,
    updateConversationPreview,
    upsertConversation
} from './chat/helpers';
import { useUserStore } from '../store/userStore';

const useChatWorkspace = ({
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
        conversations,
        displayConversations,
        getLastMessage,
        getUnreadCount,
        loading,
        manualTarget,
        loadConversations,
        setActive,
        setConversations,
        setManualTarget
    } = useConversations({ listPath });

    const {
        appendMessage,
        draft,
        handleSend,
        messages,
        msgEndRef,
        sending,
        setDraft,
        setMessages
    } = useMessages({
        active,
        activeConversation,
        currentUserId,
        getMessagesPath,
        manualTarget,
        readOnly,
        sendPath,
        setConversations
    });

    const {
        contactKeyword,
        contactLoading,
        contactModalOpen,
        contactOptions,
        handleAddContact,
        handleCloseContactModal,
        handleSearchContacts,
        openContactModal,
        selectedContactId,
        setContactKeyword,
        setSelectedContactId
    } = useContactPicker({
        contactRoles,
        targetsPath,
        setActive,
        setManualTarget,
        setMessages
    });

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
    }, [active, activeConversation, appendMessage, currentUserId, loadConversations, manualTarget, setConversations]);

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
    };
};

export default useChatWorkspace;
export { extractUserId, extractUserInfo, normalizeMessage } from './chat/helpers';

