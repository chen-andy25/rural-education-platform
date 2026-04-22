import { useEffect, useRef } from 'react';
import { disconnectSocket, getOrCreateSocket, registerOnConnect, subscribeToEvents } from '../realtime/socketClient';
import { useUserStore } from '../store/userStore';

const shouldRefreshForScopes = (eventScopes, requestedScopes) => {
    if (!requestedScopes || requestedScopes.length === 0) {
        return true;
    }
    if (!Array.isArray(eventScopes) || eventScopes.length === 0) {
        return true;
    }
    return requestedScopes.some((scope) => eventScopes.includes(scope));
};

const useDashboardRealtime = ({ enabled = true, onRefresh, scopes = [], onEvent }) => {
    const accessToken = useUserStore((state) => state.accessToken);
    const user = useUserStore((state) => state.user);
    const onRefreshRef = useRef(onRefresh);
    const onEventRef = useRef(onEvent);
    const scopesKey = Array.isArray(scopes) ? scopes.join('|') : '';

    useEffect(() => {
        onRefreshRef.current = onRefresh;
    }, [onRefresh]);

    useEffect(() => {
        onEventRef.current = onEvent;
    }, [onEvent]);

    useEffect(() => {
        if (!enabled || !accessToken || !user?.id) {
            disconnectSocket();
            return undefined;
        }

        const stompClient = getOrCreateSocket(accessToken);
        if (!stompClient) {
            return undefined;
        }

        let unsubscribeEvents = () => {};
        const subscribe = () => {
            unsubscribeEvents();
            unsubscribeEvents = subscribeToEvents(stompClient, user.id, {
                onDashboardRefresh: (payload) => {
                    if (shouldRefreshForScopes(payload?.scopes, scopes)) {
                        onRefreshRef.current?.(payload);
                    }
                },
                onEvent: (payload) => {
                    onEventRef.current?.(payload);
                }
            });
        };

        subscribe();
        const unregisterOnConnect = registerOnConnect(subscribe);

        return () => {
            unregisterOnConnect();
            unsubscribeEvents();
        };
    }, [enabled, accessToken, user?.id, scopesKey]);
};

export default useDashboardRealtime;
