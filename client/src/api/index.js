import axios from 'axios';
import { useUserStore } from '../store/userStore';

const PUBLIC_AUTH_PATHS = new Set([
    '/auth/login',
    '/auth/register',
    '/auth/refresh'
]);

const normalizeRequestPath = (url = '') => {
    if (!url) {
        return '';
    }

    try {
        const parsed = new URL(url, 'http://localhost');
        return parsed.pathname.replace(/^\/api\/v1/, '');
    } catch {
        return String(url).replace(/^\/api\/v1/, '');
    }
};

const shouldAttachAccessToken = (url) => !PUBLIC_AUTH_PATHS.has(normalizeRequestPath(url));

const api = axios.create({
    baseURL: '',
    withCredentials: true,
    timeout: 30000
});

api.interceptors.request.use((config) => {
    const { accessToken } = useUserStore.getState();

    if (accessToken && shouldAttachAccessToken(config.url)) {
        config.headers.Authorization = `Bearer ${accessToken}`;
    }

    return config;
});

api.interceptors.response.use(
    (response) => response,
    async (error) => {
        const originalRequest = error.config;
        const errorCode = error?.response?.data?.error;
        const isExpired = error?.response?.status === 401 && error?.response?.data?.error === 'AUTH_TOKEN_EXPIRED';

        if (error?.response?.status === 401 && errorCode === 'AUTH_INVALID_TOKEN') {
            useUserStore.getState().clearAuth();
        }

        if (!isExpired || originalRequest?._retry) {
            return Promise.reject(error);
        }

        originalRequest._retry = true;

        try {
            const refreshResponse = await axios.post('/auth/refresh', null, { withCredentials: true });
            const refreshed = refreshResponse?.data?.data;
            useUserStore.getState().setAuth({
                user: refreshed?.user,
                accessToken: refreshed?.access_token
            });

            originalRequest.headers.Authorization = `Bearer ${refreshed?.access_token}`;
            return api(originalRequest);
        } catch (refreshError) {
            useUserStore.getState().clearAuth();
            return Promise.reject(refreshError);
        }
    }
);

export default api;
