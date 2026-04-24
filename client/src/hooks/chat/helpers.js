import { checkHasBadWords, moderateText } from '../../utils/contentModeration';

export const DEFAULT_USER_INFO = { name: '未知用户', role: '', username: '' };
const OPTIMISTIC_MESSAGE_WINDOW_MS = 10000;

export const parsePositiveInteger = (value) => {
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

export const normalizeConversation = (item) => ({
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

export const upsertConversation = (conversations, nextConversation) => {
    const nextId = String(extractUserId(nextConversation));
    const remaining = conversations.filter((item) => String(extractUserId(item)) !== nextId);
    return [nextConversation, ...remaining];
};

export const updateConversationPreview = (conversation, messagePayload, currentUserId) => {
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

export const mergeIncomingMessage = (messages, incomingMessage, currentUserId) => {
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

