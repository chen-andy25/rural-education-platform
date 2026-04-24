import { useCallback, useEffect, useMemo, useState } from 'react';
import { message } from '../../components/common/primitives';
import api from '../../api';
import { extractUserId, normalizeConversation } from './helpers';

const useConversations = ({ listPath }) => {
    const [loading, setLoading] = useState(false);
    const [conversations, setConversations] = useState([]);
    const [active, setActive] = useState(null);
    const [manualTarget, setManualTarget] = useState(null);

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

    useEffect(() => {
        loadConversations();
    }, [loadConversations]);

    return {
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
    };
};

export default useConversations;

