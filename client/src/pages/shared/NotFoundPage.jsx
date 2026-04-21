import { CompassOutlined } from '@ant-design/icons';
import { useNavigate } from 'react-router-dom';
import { AppButton, EmptyState, PageScaffold, SurfaceCard } from '../../components/common';
import styles from './NotFoundPage.module.css';

const NotFoundPage = () => {
    const navigate = useNavigate();

    return (
        <div className={styles.page}>
            <SurfaceCard variant="glass" loose className={styles.card}>
                <PageScaffold title="页面不存在" subtitle="你访问的页面已移动、暂未开放，或输入了错误的地址。" centered>
                    <EmptyState
                        icon={<CompassOutlined />}
                        title="404"
                        description="返回首页后，你仍然可以从公共导航或角色门户继续访问平台。"
                        actions={<AppButton onClick={() => navigate('/')}>返回首页</AppButton>}
                    />
                </PageScaffold>
            </SurfaceCard>
        </div>
    );
};

export default NotFoundPage;
