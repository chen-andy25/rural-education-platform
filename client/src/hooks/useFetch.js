import { useCallback, useEffect, useRef, useState } from 'react';
import { message } from '../components/common/primitives';
import api from '../api';

const useFetch = (url, options = {}) => {
    const {
        immediate = true,
        method = 'GET',
        initialData = null,
        onSuccess,
        onError,
        transform = (data) => data
    } = options;

    const [data, setData] = useState(initialData);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);
    const optionsRef = useRef({ onSuccess, onError, transform });
    const abortRef = useRef(null);
    const requestVersionRef = useRef(0);

    useEffect(() => {
        optionsRef.current = { onSuccess, onError, transform };
    }, [onSuccess, onError, transform]);

    const execute = useCallback(
        async (payload = null, overrideUrl = null) => {
            requestVersionRef.current += 1;
            const requestVersion = requestVersionRef.current;
            abortRef.current?.abort();
            const controller = new AbortController();
            abortRef.current = controller;

            setLoading(true);
            setError(null);

            try {
                const requestUrl = overrideUrl || url;
                let response;

                if (method === 'GET') {
                    response = await api.get(requestUrl, { params: payload, signal: controller.signal });
                } else if (method === 'POST') {
                    response = await api.post(requestUrl, payload, { signal: controller.signal });
                } else if (method === 'PUT') {
                    response = await api.put(requestUrl, payload, { signal: controller.signal });
                } else if (method === 'DELETE') {
                    response = await api.delete(requestUrl, { data: payload, signal: controller.signal });
                }

                if (controller.signal.aborted || requestVersion !== requestVersionRef.current) {
                    return null;
                }
                const { onSuccess: successHandler, transform: transformData } = optionsRef.current;
                const result = transformData(response?.data?.data ?? response?.data);
                setData(result);
                successHandler?.(result);
                return result;
            } catch (err) {
                if (err?.name === 'CanceledError' || err?.code === 'ERR_CANCELED') {
                    return null;
                }
                const { onError: errorHandler } = optionsRef.current;
                let errorMsg = '请求失败';

                if (!err?.response) {
                    if (err?.code === 'ERR_NETWORK' || err?.message === 'Network Error') {
                        errorMsg = '无法连接到服务器，请检查网络连接';
                    } else if (err?.code === 'ECONNABORTED') {
                        errorMsg = '请求超时，请稍后重试';
                    } else {
                        errorMsg = '网络错误：' + (err?.message || '未知错误');
                    }
                } else {
                    const status = err.response.status;
                    const data = err.response.data;

                    if (status === 401) {
                        errorMsg = data?.message || '登录已过期，请重新登录';
                    } else if (status === 403) {
                        errorMsg = '没有权限执行此操作';
                    } else if (status === 404) {
                        errorMsg = '请求的资源不存在';
                    } else if (status >= 500) {
                        errorMsg = '服务器内部错误，请稍后重试';
                    } else {
                        errorMsg = data?.message || `请求失败 (${status})`;
                    }
                }

                setError(errorMsg);

                if (errorHandler) {
                    errorHandler(err);
                } else {
                    message.error(errorMsg);
                }

                throw err;
            } finally {
                if (requestVersion === requestVersionRef.current) {
                    setLoading(false);
                }
            }
        },
        [url, method]
    );

    const refresh = useCallback(() => execute(), [execute]);

    const reset = useCallback(() => {
        setData(initialData);
        setError(null);
        setLoading(false);
    }, [initialData]);

    useEffect(() => {
        if (immediate && url) {
            execute();
        }
    }, [execute, immediate, url]);

    useEffect(() => () => {
        abortRef.current?.abort();
    }, []);

    return {
        data,
        loading,
        error,
        execute,
        refresh,
        reset,
        setData
    };
};

export default useFetch;
