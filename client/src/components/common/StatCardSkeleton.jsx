import { Skeleton } from 'antd';
import SurfaceCard from './ui/SurfaceCard';

/**
 * 统计卡片骨架屏
 */
const StatCardSkeleton = () => {
    return (
        <SurfaceCard>
            <Skeleton.Input active size="small" style={{ width: 80, height: 16 }} />
            <Skeleton.Input active size="large" style={{ width: 100, height: 32 }} />
            <Skeleton.Input active size="small" style={{ width: 120, height: 14 }} />
        </SurfaceCard>
    );
};

export default StatCardSkeleton;
