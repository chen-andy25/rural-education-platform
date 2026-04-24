import { Col, List, Row } from '../../components/common/primitives';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { useDashboardRealtime, useFetch } from '../../hooks';
import {
    ChartPanel,
    EmptyState,
    MetricGrid,
    PageScaffold,
    StatusTag,
    SurfaceCard
} from '../../components/common';
import { BarChart, LineChart, PieChart } from '../../components/common/Charts';

const TeacherDashboardPage = () => {
    const [progressOverview, setProgressOverview] = useState([]);
    const { data: stats, refresh: refreshStats } = useFetch('/teacher/dashboard/stats', {
        initialData: null
    });
    const { data: tasks, refresh: refreshTasks } = useFetch('/teacher/dashboard/tasks', {
        initialData: [],
        transform: (data) => data || []
    });
    const { data: activities, refresh: refreshActivities } = useFetch('/teacher/dashboard/activities', {
        initialData: [],
        transform: (data) => Array.isArray(data) ? data : []
    });

    const refreshProgressOverview = useCallback(async () => {
        try {
            const studentsResponse = await api.get('/teacher/students');
            const students = Array.isArray(studentsResponse?.data?.data) ? studentsResponse.data.data : [];
            if (students.length === 0) {
                setProgressOverview([]);
                return;
            }

            const progressRequests = students
                .map((row) => ({
                    studentId: row?.student?.id,
                    studentName: row?.student?.user?.name || row?.name || '未知学生'
                }))
                .filter((row) => row.studentId)
                .map(async ({ studentId, studentName }) => {
                    const progressResponse = await api.get(`/teacher/learning-progress/${studentId}`);
                    const progressRows = Array.isArray(progressResponse?.data?.data) ? progressResponse.data.data : [];
                    if (progressRows.length === 0) {
                        return null;
                    }
                    const values = progressRows
                        .map((item) => Number(item?.progress))
                        .filter((value) => Number.isFinite(value));
                    if (values.length === 0) {
                        return null;
                    }
                    const average = Math.round(values.reduce((sum, value) => sum + value, 0) / values.length);
                    return { name: studentName, value: average };
                });

            const settled = await Promise.allSettled(progressRequests);
            const nextOverview = settled
                .filter((result) => result.status === 'fulfilled' && result.value)
                .map((result) => result.value)
                .sort((left, right) => right.value - left.value)
                .slice(0, 8);
            setProgressOverview(nextOverview);
        } catch (error) {
            setProgressOverview([]);
        }
    }, []);

    const refreshDashboard = useCallback(
        () => Promise.all([refreshStats(), refreshTasks(), refreshActivities(), refreshProgressOverview()]),
        [refreshActivities, refreshProgressOverview, refreshStats, refreshTasks]
    );

    useDashboardRealtime({
        onRefresh: refreshDashboard,
        scopes: ['dashboard']
    });

    useEffect(() => {
        refreshProgressOverview();
    }, [refreshProgressOverview]);

    const subjectDist = useMemo(() => ([
        { name: '数学', value: stats?.subject_distribution?.数学 || 0, color: '#5D7052' },
        { name: '英语', value: stats?.subject_distribution?.英语 || 0, color: '#C18C5D' },
        { name: '语文', value: stats?.subject_distribution?.语文 || 0, color: '#8B9E7C' },
        { name: '物理', value: stats?.subject_distribution?.物理 || 0, color: '#A85448' }
    ].filter((d) => d.value > 0)), [stats]);

    const weeklyTrend = useMemo(() => {
        const formatLabel = (date) => `${date.getMonth() + 1}/${date.getDate()}`;
        const toDateKey = (date) => `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`;
        const parseDate = (value) => new Date(String(value).replace(' ', 'T'));

        const days = [];
        for (let index = 6; index >= 0; index -= 1) {
            const day = new Date();
            day.setHours(0, 0, 0, 0);
            day.setDate(day.getDate() - index);
            days.push(day);
        }

        const countByDay = new Map(days.map((day) => [toDateKey(day), 0]));
        (activities || []).forEach((item) => {
            const rawDate = item?.created_at || item?.createdAt;
            if (!rawDate) return;
            const date = parseDate(rawDate);
            if (Number.isNaN(date.getTime())) return;
            date.setHours(0, 0, 0, 0);
            const key = toDateKey(date);
            if (!countByDay.has(key)) return;
            countByDay.set(key, (countByDay.get(key) || 0) + 1);
        });

        return days.map((day) => ({
            label: formatLabel(day),
            value: countByDay.get(toDateKey(day)) || 0
        }));
    }, [activities]);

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
                        {progressOverview.length > 0 ? (
                            <BarChart data={progressOverview} height={200} barColor="#6B7F5E" />
                        ) : (
                            <EmptyState title="暂无学生进度数据" description="学生尚未形成可统计的学习进度记录。" />
                        )}
                    </ChartPanel>
                </Col>
                <Col xs={24} xl={8}>
                    <ChartPanel title="本周活跃度趋势">
                        <LineChart data={weeklyTrend} height={200} lineColor="#A85448" />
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
