import { useEffect, useRef } from 'react';
import { disconnectSocket, getOrCreateSocket, registerOnConnect, subscribeToUser } from '../realtime/socketClient';
import { useUserStore } from '../store/userStore';

const useChatRealtime = ({ enabled = true, onRefresh, onMessage }) => {
    const accessToken = useUserStore((state) => state.accessToken);
    const user = useUserStore((state) => state.user);
    const onRefreshRef = useRef(onRefresh);
    const onMessageRef = useRef(onMessage);

    useEffect(() => {
        onRefreshRef.current = onRefresh;
        onMessageRef.current = onMessage;
    }, [onRefresh, onMessage]);

    useEffect(() => {
        if (!enabled || !accessToken || !user?.id) {
            disconnectSocket();
            return undefined;
        }

        const stompClient = getOrCreateSocket(accessToken);
        if (!stompClient) {
            return undefined;
        }

        let unsubscribeUser = () => {};
        const subscribe = () => {
            unsubscribeUser();
            unsubscribeUser = subscribeToUser(stompClient, user.id, {
                onRefresh: () => onRefreshRef.current?.(),
                onMessage: (payload) => onMessageRef.current?.(payload)
            });
        };

        subscribe();
        const unregisterOnConnect = registerOnConnect(subscribe);

        return () => {
            unregisterOnConnect();
            unsubscribeUser();
        };
    }, [enabled, accessToken, user?.id]);
};

export default useChatRealtime;
