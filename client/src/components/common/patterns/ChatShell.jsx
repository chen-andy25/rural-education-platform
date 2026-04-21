import PageScaffold from './PageScaffold';
import SurfaceCard from '../ui/SurfaceCard';
import styles from './common-patterns.module.css';

const ChatShell = ({
    title,
    subtitle,
    toolbar,
    sidebar,
    content,
    composer,
    sidebarTitle = '会话列表',
    contentTitle = '当前会话'
}) => {
    return (
        <PageScaffold title={title} subtitle={subtitle}>
            {toolbar}
            <div className={styles.chatGrid}>
                <SurfaceCard className={[styles.chatSidebar, styles.chatBody].join(' ')}>
                    {sidebarTitle ? <div className={styles.chatSectionTitle}>{sidebarTitle}</div> : null}
                    <div className={styles.chatMessages}>{sidebar}</div>
                </SurfaceCard>
                <SurfaceCard className={[styles.chatContent, styles.chatBody].join(' ')}>
                    {contentTitle ? <div className={styles.chatSectionTitle}>{contentTitle}</div> : null}
                    <div className={styles.chatMessages}>{content}</div>
                    {composer ? <div className={styles.chatComposer}>{composer}</div> : null}
                </SurfaceCard>
            </div>
        </PageScaffold>
    );
};

export default ChatShell;
