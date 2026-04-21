import { Card } from 'antd';
import styles from './common-ui.module.css';

const SurfaceCard = ({
    variant = 'default',
    accent,
    hoverable = false,
    padded = true,
    loose = false,
    className = '',
    style,
    children,
    ...props
}) => {
    const variantClass = {
        default: '',
        muted: styles.cardMuted,
        glass: styles.cardGlass,
        accent: styles.cardAccent
    }[variant] || '';

    const bodyClass = loose ? styles.cardBodyLoose : padded ? styles.cardBodyPadded : styles.cardCompact;
    const mergedStyle = accent
        ? {
            '--surface-accent': accent,
            ...style
        }
        : style;

    return (
        <Card
            {...props}
            className={[
                styles.card,
                accent && styles.cardAccentEdge,
                hoverable && styles.cardHoverable,
                variantClass,
                bodyClass,
                className
            ].filter(Boolean).join(' ')}
            style={mergedStyle}
        >
            {children}
        </Card>
    );
};

export default SurfaceCard;
