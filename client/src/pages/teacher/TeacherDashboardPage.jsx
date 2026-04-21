import { Col, List, Row } from '../../components/common/primitives';
import { useEffect, useMemo, useState } from 'react';
import api from '../../api';
import {
    ChartPanel,
    MetricGrid,
    PageScaffold,
    StatusTag,
    SurfaceCard
} from '../../components/common';
import { PieChart, BarChart, LineChart } from '../../components/common/Charts';

const TeacherDashboardPage = () => {
    const [stats, setStats] = useState(null);
    const [tasks, setTasks] = useState([]);

    useEffect(() => {
        let disposed = false;

        Promise.all([api.get('/teacher/dashboard/stats'), api.get('/teacher/dashboard/tasks')])
            .then(([statsResp, tasksResp]) => {
                if (disposed) return;
                setStats(statsResp?.data?.data || null);
                setTasks(tasksResp?.data?.data || []);
            })
            .catch(() => {
                if (disposed) return;
            });

        return () => {
            disposed = true;
        };
    }, []);

    const subjectDist = useMemo(() => ([
        { name: '数学', value: stats?.subjectDistribution?.数学 || 3, color: '#5D7052' },
        { name: '英语', value: stats?.subjectDistribution?.英语 || 2, color: '#C18C5D' },
        { name: '语文', value: stats?.subjectDistribution?.语文 || 1, color: '#8B9E7C' },
        { name: '物理', value: stats?.subjectDistribution?.物理 || 1, color: '#A85448' }
    ].filter((d) => d.value > 0)), [stats]);

    const studentProgress = [
        { name: '张小明', value: 68 },
        { name: '孙可欣', value: 74 },
        { name: '林浩然', value: 58 }
    ];

    const weeklyActivity = [
        { label: '周一', value: 5 },
        { label: '周二', value: 8 },
        { label: '周三', value: 6 },
        { label: '周四', value: 10 },
        { label: '周五', value: 7 },
        { label: '周六', value: 4 },
        { label: '周日', value: 3 }
    ];

    const normalizedTasks = tasks.length > 0 ? tasks : [
        { id: 1, title: '完成本周学生学习进度反馈', status: 'warning' },
        { id: 2, title: '审核新的匹配请求', status: 'warning' },
        { id: 3, title: '上传下周教学课件', status: 'success' },
        { id: 4, title: '进行心理辅导跟进', status: 'info' }
    ];

    return (
        <PageScaffold title="教师仪表盘" subtitle="查看在辅学生、资源管理和每周教学活跃度。">
            <MetricGrid
                columns={3}
                items={[
                    { title: '在辅学生', value: stats?.totalStudents || 3, hint: '已匹配学生数量' },
                    { title: '待处理匹配', value: stats?.pendingMatches || 1, hint: 'pending / pending_parent', accent: '#C18C5D' },
                    { title: '资源上传', value: stats?.resourcesCount || 6, hint: `未读消息 ${stats?.unreadMessages || 3}`, accent: '#6B7F5E' }
                ]}
            />

            <Row gutter={[16, 16]}>
                <Col xs={24} md={12} xl={8}>
                    <ChartPanel title="辅导科目分布">
                        <PieChart data={subjectDist} width={300} height={200} />
                    </ChartPanel>
                </Col>
                <Col xs={24} md={12} xl={8}>
                    <ChartPanel title="学生进度概览">
                        <BarChart data={studentProgress} height={200} barColor="#7A6E5D" />
                    </ChartPanel>
                </Col>
                <Col xs={24} xl={8}>
                    <ChartPanel title="本周活跃度趋势">
                        <LineChart data={weeklyActivity} height={200} lineColor="#8B9E7C" />
                    </ChartPanel>
                </Col>
            </Row>

            <SurfaceCard title="待办事项">
                <List
                    dataSource={normalizedTasks}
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
