import { List } from '../../components/common/primitives';
import { useMemo } from 'react';
import { useDashboardRealtime, useFetch } from '../../hooks';
import { MetricGrid, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';

const ParentDashboardPage = () => {
    const { data: dashboard, refresh: refreshDashboard } = useFetch('/parent/dashboard', {
        initialData: null
    });

    useDashboardRealtime({
        onRefresh: refreshDashboard,
        scopes: ['dashboard', 'children', 'matches']
    });

    const notices = useMemo(() => ([
        { title: `已绑定孩子 ${dashboard?.stats?.total_children || 0} 人`, tone: 'info', label: '提醒' },
        { title: `待确认匹配 ${dashboard?.stats?.pending_matches || 0} 条`, tone: 'warning', label: '待处理' },
        { title: `最近评估日期 ${dashboard?.stats?.latest_assessment_date || '暂无'}`, tone: 'success', label: '追踪中' }
    ]), [dashboard]);

    return (
        <PageScaffold title="家长仪表盘" subtitle="快速查看孩子绑定情况、匹配确认和最近心理评估。">
            <MetricGrid
                columns={3}
                items={[
                    { title: '孩子数量', value: dashboard?.stats?.total_children || 0, hint: '已绑定监护关系' },
                    { title: '待确认匹配', value: dashboard?.stats?.pending_matches || 0, hint: '建议尽快处理', accent: '#C18C5D' },
                    { title: '最近评估日期', value: dashboard?.stats?.latest_assessment_date || '-', hint: '来自心理评估记录' }
                ]}
            />

            <SurfaceCard title="提醒">
                <List
                    dataSource={notices}
                    renderItem={(item) => (
                        <List.Item extra={<StatusTag tone={item.tone}>{item.label}</StatusTag>}>
                            {item.title}
                        </List.Item>
                    )}
                />
            </SurfaceCard>
        </PageScaffold>
    );
};

export default ParentDashboardPage;
