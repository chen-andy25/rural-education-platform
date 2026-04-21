import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

let stompClient = null;
let currentToken = null;
const subscriptions = {};
const userListeners = new Map();
const onConnectListeners = new Set();

const resetSubscriptions = () => {
    Object.values(subscriptions).forEach((subscription) => subscription?.unsubscribe?.());
    Object.keys(subscriptions).forEach((key) => {
        delete subscriptions[key];
    });
};

const reportSocketError = (message, error) => {
    console.error(`[socket] ${message}`, error);
};

const dispatchToUserListeners = (userId, payload) => {
    const listeners = userListeners.get(String(userId));
    if (!listeners) return;
    listeners.forEach((listener) => {
        if (payload.event === 'chat:refresh' && listener.onRefresh) {
            listener.onRefresh();
        }
        if (payload.event === 'chat:message' && listener.onMessage) {
            listener.onMessage(payload.data);
        }
    });
};

const ensureUserSubscription = (client, userId) => {
    if (!client?.connected) return;

    const subscriptionKey = String(userId);
    if (subscriptions[subscriptionKey]) return;

    subscriptions[subscriptionKey] = client.subscribe(`/user/${userId}/queue/chat`, (message) => {
        try {
            const payload = JSON.parse(message.body);
            dispatchToUserListeners(userId, payload);
        } catch (error) {
            reportSocketError('STOMP message parse error', error);
        }
    });
};

export const getOrCreateSocket = (accessToken) => {
    if (!accessToken) return null;

    if (currentToken !== accessToken) {
        currentToken = accessToken;
        if (stompClient && stompClient.active) {
            stompClient.deactivate();
        }
        stompClient = null;
        resetSubscriptions();
        userListeners.clear();
    }

    if (!stompClient) {
        stompClient = new Client({
            webSocketFactory: () => new SockJS('/ws'),
            connectHeaders: {
                Authorization: `Bearer ${accessToken}`
            },
            reconnectDelay: 5000,
            heartbeatIncoming: 10000,
            heartbeatOutgoing: 10000,
            onConnect: () => {
                resetSubscriptions();
                userListeners.forEach((_, userId) => ensureUserSubscription(stompClient, userId));
                onConnectListeners.forEach((listener) => listener(stompClient));
            },
            onDisconnect: () => {
                resetSubscriptions();
            },
            onStompError: (frame) => {
                reportSocketError('STOMP error', frame);
            }
        });

        stompClient.activate();
    }

    return stompClient;
};

export const registerOnConnect = (listener) => {
    onConnectListeners.add(listener);
    return () => {
        onConnectListeners.delete(listener);
    };
};

export const subscribeToUser = (client, userId, callbacks) => {
    const userKey = String(userId);
    const listener = {
        onRefresh: callbacks?.onRefresh,
        onMessage: callbacks?.onMessage
    };

    if (!userListeners.has(userKey)) {
        userListeners.set(userKey, new Set());
    }
    userListeners.get(userKey).add(listener);
    ensureUserSubscription(client, userId);

    return () => {
        const listeners = userListeners.get(userKey);
        if (!listeners) return;

        listeners.delete(listener);
        if (listeners.size > 0) {
            return;
        }

        userListeners.delete(userKey);
        subscriptions[userKey]?.unsubscribe?.();
        delete subscriptions[userKey];
    };
};

export const disconnectSocket = () => {
    if (stompClient && stompClient.active) {
        stompClient.deactivate();
    }
    stompClient = null;
    currentToken = null;
    resetSubscriptions();
    userListeners.clear();
};
