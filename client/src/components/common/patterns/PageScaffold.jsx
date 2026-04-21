import SectionHeading from '../ui/SectionHeading';
import styles from './common-patterns.module.css';

const PageScaffold = ({
    title,
    subtitle,
    eyebrow,
    actions,
    children,
    className = '',
    centered = false
}) => {
    return (
        <section className={[styles.scaffold, className].filter(Boolean).join(' ')}>
            {(title || subtitle || eyebrow || actions) ? (
                <SectionHeading
                    title={title}
                    subtitle={subtitle}
                    eyebrow={eyebrow}
                    actions={actions}
                    centered={centered}
                    level={3}
                />
            ) : null}
            {children}
        </section>
    );
};

export default PageScaffold;
