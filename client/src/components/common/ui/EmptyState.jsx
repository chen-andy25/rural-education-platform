import { Empty } from 'antd';
import styles from './common-ui.module.css';

const EmptyState = ({ icon, title = '暂无内容', description, actions }) => {
    return (
        <div className={styles.emptyState}>
            {icon ? <div className={styles.emptyMedia}>{icon}</div> : <Empty image={Empty.PRESENTED_IMAGE_SIMPLE} />}
            {icon ? <div className={styles.emptyTitle}>{title}</div> : null}
            {description ? <div className={styles.emptyDescription}>{description}</div> : null}
            {actions ? <div className={styles.emptyActions}>{actions}</div> : null}
        </div>
    );
};

export default EmptyState;
