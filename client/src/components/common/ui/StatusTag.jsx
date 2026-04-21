import { Tag } from 'antd';
import styles from './common-ui.module.css';

const StatusTag = ({ tone = 'info', children, className = '', ...props }) => {
    const toneClass = {
        info: styles.statusInfo,
        success: styles.statusSuccess,
        warning: styles.statusWarning,
        error: styles.statusError,
        neutral: styles.statusNeutral
    }[tone] || styles.statusInfo;

    return (
        <Tag {...props} className={[styles.statusTag, toneClass, className].filter(Boolean).join(' ')}>
            {children}
        </Tag>
    );
};

export default StatusTag;
