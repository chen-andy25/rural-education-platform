import SurfaceCard from '../ui/SurfaceCard';
import SectionHeading from '../ui/SectionHeading';
import styles from './common-patterns.module.css';

const ChartPanel = ({ title, subtitle, children, className = '' }) => {
    return (
        <SurfaceCard className={[styles.chartPanel, className].filter(Boolean).join(' ')}>
            {(title || subtitle) ? <SectionHeading title={title} subtitle={subtitle} level={4} /> : null}
            {children}
        </SurfaceCard>
    );
};

export default ChartPanel;
