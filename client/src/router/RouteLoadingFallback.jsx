import { Spin } from 'antd';
import { CardTitle, OrganicBadge, SurfaceCard } from '../components/common';
import styles from './RouteLoadingFallback.module.css';

const RouteLoadingFallback = () => {
    return (
        <div className={styles.page}>
            <SurfaceCard variant="glass" loose className={styles.card}>
                <div className={styles.content}>
                    <OrganicBadge>页面载入中</OrganicBadge>
                    <Spin size="large" />
                    <CardTitle as="div" size="xl">
                        正在准备自然有机界面
                    </CardTitle>
                    <div className={styles.subtitle}>我们正在按需加载当前页面所需的组件与资源。</div>
                </div>
            </SurfaceCard>
        </div>
    );
};

export default RouteLoadingFallback;
