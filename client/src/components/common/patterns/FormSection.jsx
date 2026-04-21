import SurfaceCard from '../ui/SurfaceCard';
import SectionHeading from '../ui/SectionHeading';
import styles from './common-patterns.module.css';

const FormSection = ({ title, subtitle, actions, children, className = '' }) => {
    return (
        <SurfaceCard className={[styles.formSection, className].filter(Boolean).join(' ')}>
            {(title || subtitle || actions) ? (
                <SectionHeading title={title} subtitle={subtitle} actions={actions} level={4} />
            ) : null}
            {children}
        </SurfaceCard>
    );
};

export default FormSection;
