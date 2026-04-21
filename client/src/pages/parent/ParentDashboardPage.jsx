import { List } from '../../components/common/primitives';
import { useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { MetricGrid, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';

const ParentDashboardPage = () => {
    const [dashboard, setDashboard] = useState(null);

    useEffect(() => {
        let disposed = false;

        api.get('/parent/dashboard')
            .then((response) => {
                if (disposed) return;
                setDashboard(response?.data?.data || null);
            })
            .catch(() => {
                if (disposed) return;
            });

        return () => {
            disposed = true;
        };
    }, []);

    const notices = useMemo(() => ([
        { title: `已绑定孩子 ${dashboard?.stats?.totalChildren || 0} 人`, tone: 'info', label: '提醒' },
        { title: `待确认匹配 ${dashboard?.stats?.pendingMatches || 0} 条`, tone: 'warning', label: '待处理' },
        { title: `最近评估日期 ${dashboard?.stats?.latestAssessmentDate || '暂无'}`, tone: 'success', label: '追踪中' }
    ]), [dashboard]);

    return (
        <PageScaffold title="家长仪表盘" subtitle="快速查看孩子绑定情况、匹配确认和最近心理评估。">
            <MetricGrid
                columns={3}
                items={[
                    { title: '孩子数量', value: dashboard?.stats?.totalChildren || 0, hint: '已绑定监护关系' },
                    { title: '待确认匹配', value: dashboard?.stats?.pendingMatches || 0, hint: '建议尽快处理', accent: '#C18C5D' },
                    { title: '最近评估日期', value: dashboard?.stats?.latestAssessmentDate || '-', hint: '来自心理评估记录' }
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
