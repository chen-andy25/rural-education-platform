import styles from './common-ui.module.css';

const InputGroup = ({ children, className = '' }) => {
    return <div className={[styles.inputGroup, className].filter(Boolean).join(' ')}>{children}</div>;
};

export default InputGroup;
