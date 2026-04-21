import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';

let stompClient = null;
let currentToken = null;
let subscriptions = {};
const onConnectListeners = new Set();

const resetSubscriptions = () => {
    subscriptions = {};
};

const reportSocketError = (message, error) => {
    console.error(`[socket] ${message}`, error);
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

export const subscribeToUser = (stompClient, userId, callbacks) => {
    if (!stompClient || !stompClient.connected) return;

    const subKey = `user_${userId}`;
    if (subscriptions[subKey]) return;

    subscriptions[subKey] = stompClient.subscribe(`/user/${userId}/queue/chat`, (message) => {
        try {
            const payload = JSON.parse(message.body);
            if (payload.event === 'chat:refresh' && callbacks.onRefresh) {
                callbacks.onRefresh();
            }
            if (payload.event === 'chat:message' && callbacks.onMessage) {
                callbacks.onMessage(payload.data);
            }
        } catch (e) {
            reportSocketError('STOMP message parse error', e);
        }
    });
};

export const disconnectSocket = () => {
    if (stompClient && stompClient.active) {
        stompClient.deactivate();
    }
    stompClient = null;
    currentToken = null;
    resetSubscriptions();
};
