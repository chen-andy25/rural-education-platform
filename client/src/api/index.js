import axios from 'axios';
import { useUserStore } from '../store/userStore';

const apiBaseURL = import.meta.env.VITE_API_BASE_URL ?? '/api';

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
    baseURL: apiBaseURL,
    withCredentials: true,
    timeout: 30000
});

export const authApi = axios.create({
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

let refreshPromise = null;

export const refreshAccessToken = () => {
    if (refreshPromise) {
        return refreshPromise;
    }

    refreshPromise = authApi
        .post('/auth/refresh')
        .then((response) => {
            const refreshed = response?.data?.data;
            if (!refreshed?.access_token) {
                throw new Error('Refresh response missing access_token');
            }
            useUserStore.getState().setAuth({
                user: refreshed.user,
                accessToken: refreshed.access_token
            });
            return refreshed.access_token;
        })
        .finally(() => {
            refreshPromise = null;
        });

    return refreshPromise;
};

api.interceptors.response.use(
    (response) => response,
    async (error) => {
        const originalRequest = error.config;
        const status = error?.response?.status;
        const errorCode = error?.response?.data?.error;

        if (status === 401 && errorCode === 'AUTH_INVALID_TOKEN') {
            useUserStore.getState().clearAuth();
            return Promise.reject(error);
        }

        const hasUser = Boolean(useUserStore.getState().user);
        const shouldRefresh = status === 401
            && (errorCode === 'AUTH_TOKEN_EXPIRED' || (errorCode === 'AUTH_REQUIRED' && hasUser))
            && !PUBLIC_AUTH_PATHS.has(normalizeRequestPath(originalRequest?.url));
        if (!shouldRefresh || !originalRequest || originalRequest._retry) {
            return Promise.reject(error);
        }

        originalRequest._retry = true;

        try {
            const newAccessToken = await refreshAccessToken();
            originalRequest.headers = originalRequest.headers ?? {};
            originalRequest.headers.Authorization = `Bearer ${newAccessToken}`;
            return api(originalRequest);
        } catch (refreshError) {
            useUserStore.getState().clearAuth();
            return Promise.reject(refreshError);
        }
    }
);

export default api;
