import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import zhCN from 'antd/locale/zh_CN';
import dayjs from 'dayjs';
import 'dayjs/locale/zh-cn';
import 'antd/dist/reset.css';
import './styles/global.css';
import App from './App.jsx';
import AppThemeProvider from './components/theme/AppThemeProvider.jsx';

dayjs.locale('zh-cn');

createRoot(document.getElementById('root')).render(
    <StrictMode>
        <AppThemeProvider locale={zhCN}>
            <App />
        </AppThemeProvider>
    </StrictMode>
);
