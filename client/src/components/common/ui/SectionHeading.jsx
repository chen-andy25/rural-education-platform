import { Typography } from 'antd';
import styles from './common-ui.module.css';

const { Paragraph, Title } = Typography;

const SectionHeading = ({
    title,
    subtitle,
    eyebrow,
    eyebrowAlign = 'inherit',
    actions,
    centered = false,
    level = 2,
    className = '',
    children
}) => {
    return (
        <div className={[styles.heading, centered && styles.headingCentered, className].filter(Boolean).join(' ')}>
            <div className={styles.headingCopy}>
                {eyebrow ? (
                    <div
                        className={[
                            styles.eyebrow,
                            eyebrowAlign === 'left' && styles.eyebrowLeft
                        ].filter(Boolean).join(' ')}
                    >
                        {eyebrow}
                    </div>
                ) : null}
                {title ? (
                    <Title level={level} className={styles.title}>
                        {title}
                    </Title>
                ) : null}
                {subtitle ? <Paragraph className={styles.subtitle}>{subtitle}</Paragraph> : null}
                {children}
            </div>
            {actions ? <div className={styles.headingActions}>{actions}</div> : null}
        </div>
    );
};

export default SectionHeading;
