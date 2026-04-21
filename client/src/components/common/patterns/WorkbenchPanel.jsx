import PageScaffold from './PageScaffold';
import SurfaceCard from '../ui/SurfaceCard';
import styles from './common-patterns.module.css';

const WorkbenchPanel = ({
    title,
    subtitle,
    actions,
    main,
    aside,
    mainTitle,
    asideTitle
}) => {
    return (
        <PageScaffold title={title} subtitle={subtitle} actions={actions}>
            <div className={styles.workbenchGrid}>
                <SurfaceCard className={styles.workbenchMain} loose>
                    {mainTitle ? <div>{mainTitle}</div> : null}
                    {main}
                </SurfaceCard>
                <SurfaceCard className={styles.workbenchAside} variant="accent" loose>
                    {asideTitle ? <div>{asideTitle}</div> : null}
                    {aside}
                </SurfaceCard>
            </div>
        </PageScaffold>
    );
};

export default WorkbenchPanel;
