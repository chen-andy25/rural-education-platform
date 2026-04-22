import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

let stompClient = null;
let currentToken = null;
const subscriptions = {};
const listenerGroups = {
    chat: new Map(),
    events: new Map()
};
const onConnectListeners = new Set();

const resetSubscriptions = () => {
    Object.values(subscriptions).forEach((subscription) => subscription?.unsubscribe?.());
    Object.keys(subscriptions).forEach((key) => {
        delete subscriptions[key];
    });
};

const clearListenerGroups = () => {
    Object.values(listenerGroups).forEach((listeners) => listeners.clear());
};

const reportSocketError = (message, error) => {
    console.error(`[socket] ${message}`, error);
};

const dispatchChatListeners = (userId, payload) => {
    const listeners = listenerGroups.chat.get(String(userId));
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

const dispatchEventListeners = (userId, payload) => {
    const listeners = listenerGroups.events.get(String(userId));
    if (!listeners) return;

    listeners.forEach((listener) => {
        if (payload.event === 'dashboard:refresh' && listener.onDashboardRefresh) {
            listener.onDashboardRefresh(payload);
        }
        if (listener.onEvent) {
            listener.onEvent(payload);
        }
    });
};

const dispatchPayload = (channel, userId, payload) => {
    if (channel === 'chat') {
        dispatchChatListeners(userId, payload);
        return;
    }
    if (channel === 'events') {
        dispatchEventListeners(userId, payload);
    }
};

const ensureChannelSubscription = (client, userId, channel) => {
    if (!client?.connected) return;

    const subscriptionKey = `${channel}:${userId}`;
    if (subscriptions[subscriptionKey]) return;

    subscriptions[subscriptionKey] = client.subscribe(`/user/${userId}/queue/${channel}`, (message) => {
        try {
            const payload = JSON.parse(message.body);
            dispatchPayload(channel, userId, payload);
        } catch (error) {
            reportSocketError(`STOMP ${channel} message parse error`, error);
        }
    });
};

const subscribeToChannel = (channel, client, userId, listener) => {
    const userKey = String(userId);
    const group = listenerGroups[channel];

    if (!group.has(userKey)) {
        group.set(userKey, new Set());
    }
    group.get(userKey).add(listener);
    ensureChannelSubscription(client, userId, channel);

    return () => {
        const listeners = group.get(userKey);
        if (!listeners) return;

        listeners.delete(listener);
        if (listeners.size > 0) {
            return;
        }

        group.delete(userKey);
        const subscriptionKey = `${channel}:${userId}`;
        subscriptions[subscriptionKey]?.unsubscribe?.();
        delete subscriptions[subscriptionKey];
    };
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
        clearListenerGroups();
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
                Object.entries(listenerGroups).forEach(([channel, listeners]) => {
                    listeners.forEach((_, userId) => ensureChannelSubscription(stompClient, userId, channel));
                });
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

export const subscribeToUser = (client, userId, callbacks) => subscribeToChannel('chat', client, userId, {
    onRefresh: callbacks?.onRefresh,
    onMessage: callbacks?.onMessage
});

export const subscribeToEvents = (client, userId, callbacks) => subscribeToChannel('events', client, userId, {
    onDashboardRefresh: callbacks?.onDashboardRefresh,
    onEvent: callbacks?.onEvent
});

export const disconnectSocket = () => {
    if (stompClient && stompClient.active) {
        stompClient.deactivate();
    }
    stompClient = null;
    currentToken = null;
    resetSubscriptions();
    clearListenerGroups();
};
