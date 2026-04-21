import styles from './common-ui.module.css';

const OrganicBadge = ({ children, className = '' }) => {
    return <span className={[styles.badge, className].filter(Boolean).join(' ')}>{children}</span>;
};

export default OrganicBadge;
