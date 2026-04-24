import SectionHeading from '../ui/SectionHeading';
import styles from './common-patterns.module.css';

const HeroSection = ({
    badge,
    badgeAlign = 'inherit',
    title,
    description,
    actions,
    aside,
    centered = false,
    children
}) => {
    return (
        <section className={[styles.hero, centered && styles.heroCentered].filter(Boolean).join(' ')}>
            <div className={[styles.heroInner, aside && styles.heroSplit].filter(Boolean).join(' ')}>
                <div className={styles.heroContent}>
                    <SectionHeading
                        title={title}
                        subtitle={description}
                        eyebrow={badge}
                        eyebrowAlign={badgeAlign}
                        centered={centered}
                    />
                    {actions ? (
                        <div className={[styles.heroActions, centered && styles.heroActionsCentered].filter(Boolean).join(' ')}>
                            {actions}
                        </div>
                    ) : null}
                    {children}
                </div>
                {aside ? <div className={styles.heroAside}>{aside}</div> : null}
            </div>
        </section>
    );
};

export default HeroSection;
