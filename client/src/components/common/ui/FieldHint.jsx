import styles from './common-ui.module.css';

const FieldHint = ({ children, className = '' }) => {
    return <span className={[styles.fieldHint, className].filter(Boolean).join(' ')}>{children}</span>;
};

export default FieldHint;
