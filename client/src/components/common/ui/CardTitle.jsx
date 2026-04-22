import styles from './common-ui.module.css';

const SIZE_CLASS_MAP = {
    sm: styles.cardTitleSm,
    md: styles.cardTitleMd,
    lg: styles.cardTitleLg,
    xl: styles.cardTitleXl
};

const CardTitle = ({
    as: Component = 'div',
    size = 'md',
    className = '',
    children,
    style
}) => {
    return (
        <Component
            className={[styles.cardTitle, SIZE_CLASS_MAP[size] || SIZE_CLASS_MAP.md, className].filter(Boolean).join(' ')}
            style={style}
        >
            {children}
        </Component>
    );
};

export default CardTitle;
