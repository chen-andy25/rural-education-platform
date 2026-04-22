import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import viteCompression from 'vite-plugin-compression'

const backendTarget = 'http://localhost:3002';

const getPackageName = (id) => {
    const normalizedId = id.replace(/\\/g, '/');
    const nodeModulesPath = normalizedId.split('node_modules/')[1];

    if (!nodeModulesPath) return null;

    const segments = nodeModulesPath.split('/');
    return segments[0].startsWith('@')
        ? `${segments[0]}/${segments[1]}`
        : segments[0];
};

export default defineConfig({
    plugins: [
        react(),
        viteCompression({
            verbose: true,
            disable: false,
            threshold: 10240, // 压缩大于 10kb 的文件
            algorithm: 'gzip',
            ext: '.gz',
        })
    ],
    build: {
        chunkSizeWarningLimit: 550,
        rollupOptions: {
            output: {
                manualChunks(id) {
                    if (!id.includes('node_modules')) return;

                    const packageName = getPackageName(id);

                    if (!packageName) {
                        return 'vendor-misc';
                    }

                    if (['react', 'react-dom', 'scheduler'].includes(packageName)) {
                        return 'react-core';
                    }

                    if (['react-router', 'react-router-dom'].includes(packageName)) {
                        return 'router';
                    }

                    if (['axios', 'dayjs'].includes(packageName)) {
                        return 'data-utils';
                    }

                    if (['@stomp/stompjs', 'sockjs-client'].includes(packageName)) {
                        return 'realtime';
                    }

                    if (packageName === 'antd') {
                        return 'ui-antd';
                    }

                    if (
                        packageName.startsWith('@ant-design')
                        || packageName.startsWith('@rc-component')
                        || packageName.startsWith('rc-')
                    ) {
                        return `ui-${packageName.replace(/[@/]/g, '-')}`;
                    }

                    return 'vendor-misc';
                }
            }
        }
    },
    server: {
        port: 5173,
        proxy: {
            '/auth': {
                target: backendTarget,
                changeOrigin: true
            },
            '/api': {
                target: backendTarget,
                changeOrigin: true,
                rewrite: (path) => path.replace(/^\/api/, '')
            },
            '/ws': {
                target: backendTarget,
                ws: true
            },
            '/uploads': {
                target: backendTarget,
                changeOrigin: true
            }
        }
    },
    define: {
        global: 'globalThis',
        'global.This': 'globalThis'
    },
    resolve: {
        alias: {
            '@': '/src'
        }
    }
})
