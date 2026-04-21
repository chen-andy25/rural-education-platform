import SurfaceCard from '../ui/SurfaceCard';
import FieldHint from '../ui/FieldHint';
import styles from './common-patterns.module.css';
import uiStyles from '../ui/common-ui.module.css';

const MetricCard = ({ title, value, hint, icon, accent, variant = 'default', className = '' }) => {
    return (
        <SurfaceCard
            variant={variant === 'accent' ? 'accent' : 'default'}
            hoverable
            className={[styles.metricCard, className].filter(Boolean).join(' ')}
            style={accent ? { '--app-accent': accent } : undefined}
        >
            <span className={styles.metricCardAccent} />
            <div className={styles.metricCardContent}>
                <div className={styles.metricCardTop}>
                    <span className={styles.metricLabel}>{title}</span>
                    {icon ? <span className={uiStyles.iconBubble}>{icon}</span> : null}
                </div>
                <div className={styles.metricValue}>{value}</div>
                {hint ? <FieldHint className={styles.metricHint}>{hint}</FieldHint> : null}
            </div>
        </SurfaceCard>
    );
};

export default MetricCard;
