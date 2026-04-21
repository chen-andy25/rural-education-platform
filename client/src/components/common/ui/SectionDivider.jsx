import styles from './common-ui.module.css';

const SectionDivider = ({ children, className = '' }) => {
    return <div className={[styles.divider, className].filter(Boolean).join(' ')}>{children}</div>;
};

export default SectionDivider;
