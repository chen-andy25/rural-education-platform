import SurfaceCard from '../ui/SurfaceCard';
import SectionHeading from '../ui/SectionHeading';
import styles from './common-patterns.module.css';

const AuthPanel = ({ badge, title, subtitle, notice, footer, children }) => {
    return (
        <div className={styles.authShell}>
            <SurfaceCard variant="glass" loose className={styles.authPanel}>
                <SectionHeading
                    title={title}
                    subtitle={subtitle}
                    eyebrow={badge}
                    centered
                />
                {notice}
                {children}
                {footer}
            </SurfaceCard>
        </div>
    );
};

export default AuthPanel;
