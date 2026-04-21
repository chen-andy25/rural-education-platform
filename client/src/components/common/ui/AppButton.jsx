import { Button } from 'antd';
import styles from './common-ui.module.css';

const AppButton = ({ variant = 'primary', className = '', children, ...props }) => {
    const variantClass = {
        primary: styles.buttonPrimary,
        outline: styles.buttonOutline,
        ghost: styles.buttonGhost,
        soft: styles.buttonSoft
    }[variant] || styles.buttonPrimary;

    const type = props.type || (variant === 'primary' ? 'primary' : variant === 'ghost' ? 'text' : 'default');

    return (
        <Button
            {...props}
            type={type}
            className={[styles.button, variantClass, className].filter(Boolean).join(' ')}
        >
            {children}
        </Button>
    );
};

export default AppButton;
