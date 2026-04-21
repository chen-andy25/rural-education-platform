import { Alert } from 'antd';
import styles from './common-patterns.module.css';

const InfoNotice = ({ tone = 'info', title, description, showIcon = true, action }) => {
    const toneClass = {
        info: styles.noticeInfo,
        success: styles.noticeSuccess,
        warning: styles.noticeWarning,
        error: styles.noticeError
    }[tone] || styles.noticeInfo;

    return (
        <Alert
            showIcon={showIcon}
            message={title}
            description={description}
            action={action}
            className={[styles.notice, toneClass].filter(Boolean).join(' ')}
            type={tone === 'error' ? 'error' : tone === 'warning' ? 'warning' : tone === 'success' ? 'success' : 'info'}
        />
    );
};

export default InfoNotice;
