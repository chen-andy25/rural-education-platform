import { Col, List, Row } from '../../components/common/primitives';
import { useCallback, useMemo } from 'react';
import { useDashboardRealtime, useFetch } from '../../hooks';
import {
    ChartPanel,
    EmptyState,
    MetricGrid,
    PageScaffold,
    StatusTag,
    SurfaceCard
} from '../../components/common';
import { PieChart } from '../../components/common/Charts';

const TeacherDashboardPage = () => {
    const { data: stats, refresh: refreshStats } = useFetch('/teacher/dashboard/stats', {
        initialData: null
    });
    const { data: tasks, refresh: refreshTasks } = useFetch('/teacher/dashboard/tasks', {
        initialData: [],
        transform: (data) => data || []
    });

    const refreshDashboard = useCallback(
        () => Promise.all([refreshStats(), refreshTasks()]),
        [refreshStats, refreshTasks]
    );

    useDashboardRealtime({
        onRefresh: refreshDashboard,
        scopes: ['dashboard']
    });

    const subjectDist = useMemo(() => ([
        { name: '数学', value: stats?.subject_distribution?.数学 || 0, color: '#5D7052' },
        { name: '英语', value: stats?.subject_distribution?.英语 || 0, color: '#C18C5D' },
        { name: '语文', value: stats?.subject_distribution?.语文 || 0, color: '#8B9E7C' },
        { name: '物理', value: stats?.subject_distribution?.物理 || 0, color: '#A85448' }
    ].filter((d) => d.value > 0)), [stats]);

    return (
        <PageScaffold title="教师仪表盘" subtitle="查看在辅学生、资源管理和每周教学活跃度。">
            <MetricGrid
                columns={3}
                items={[
                    { title: '协作学生', value: stats?.total_students ?? 0, hint: `其中已匹配 ${stats?.matched_students ?? 0} 人` },
                    { title: '待处理匹配', value: stats?.pending_matches ?? 0, hint: 'pending / pending_parent', accent: '#C18C5D' },
                    { title: '资源上传', value: stats?.resources_count ?? 0, hint: `未读消息 ${stats?.unread_messages ?? 0}`, accent: '#6B7F5E' }
                ]}
            />

            <Row gutter={[16, 16]}>
                <Col xs={24} md={12} xl={8}>
                    <ChartPanel title="辅导科目分布">
                        {subjectDist.length > 0 ? (
                            <PieChart data={subjectDist} width={300} height={200} />
                        ) : (
                            <EmptyState title="暂无科目分布" description="当前还没有可视化所需的真实科目统计。" />
                        )}
                    </ChartPanel>
                </Col>
                <Col xs={24} md={12} xl={8}>
                    <ChartPanel title="学生进度概览">
                        <EmptyState title="暂无实时进度序列" description="后端当前未提供该图所需的真实序列数据，因此不再展示样例学生。" />
                    </ChartPanel>
                </Col>
                <Col xs={24} xl={8}>
                    <ChartPanel title="本周活跃度趋势">
                        <EmptyState title="暂无周活跃趋势" description="等真实周维度活跃序列接入后，这里会自动展示，不再使用固定样例数据。" />
                    </ChartPanel>
                </Col>
            </Row>

            <SurfaceCard title="待办事项">
                <List
                    locale={{ emptyText: '暂无待办事项' }}
                    dataSource={tasks}
                    renderItem={(item) => (
                        <List.Item extra={<StatusTag tone={item.status}>{item.status === 'warning' ? '待处理' : item.status === 'success' ? '已完成' : '进行中'}</StatusTag>}>
                            {item.title}
                        </List.Item>
                    )}
                />
            </SurfaceCard>
        </PageScaffold>
    );
};

export default TeacherDashboardPage;
