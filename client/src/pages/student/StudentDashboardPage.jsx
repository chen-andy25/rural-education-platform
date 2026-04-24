import { Col, List, Row } from '../../components/common/primitives';
import { useCallback, useMemo } from 'react';
import { useDashboardRealtime, useFetch } from '../../hooks';
import {
    ChartPanel,
    MetricGrid,
    PageScaffold,
    StatusTag,
    SurfaceCard
} from '../../components/common';
import { PieChart, BarChart, LineChart } from '../../components/common/Charts';

const StudentDashboardPage = () => {
    const { data: summary, loading: summaryLoading, refresh: refreshSummary } = useFetch('/wellbeing/summary', {
        initialData: null
    });

    const { data: matches, loading: matchesLoading, refresh: refreshMatches } = useFetch('/student/matches/list', {
        initialData: [],
        transform: (res) => res || []
    });

    const { data: progress, loading: progressLoading, refresh: refreshProgress } = useFetch('/student/learning-progress', {
        initialData: [],
        transform: (res) => Array.isArray(res) ? res : []
    });

    const refreshAll = useCallback(
        () => Promise.all([refreshSummary(), refreshMatches(), refreshProgress()]),
        [refreshMatches, refreshProgress, refreshSummary]
    );

    useDashboardRealtime({
        onRefresh: refreshAll,
        scopes: ['dashboard']
    });

    const pendingMatches = useMemo(
        () => matches.filter((item) => item.status !== 'matched' && item.status !== 'rejected').length,
        [matches]
    );

    const matchedCount = useMemo(
        () => matches.filter((item) => item.status === 'matched').length,
        [matches]
    );

    const tasks = useMemo(() => [
        { title: '查看最新心理评估反馈', status: summary?.recent_assessments?.length ? 'success' : 'warning', label: summary?.recent_assessments?.length ? '已完成' : '待完成' },
        { title: `处理 ${pendingMatches} 个待确认匹配请求`, status: pendingMatches > 0 ? 'warning' : 'success', label: pendingMatches > 0 ? '待完成' : '已完成' },
        { title: `与 ${matchedCount} 位教师保持每周沟通`, status: matchedCount > 0 ? 'info' : 'neutral', label: matchedCount > 0 ? '进行中' : '待开始' },
        { title: '完成本周学习进度更新', status: progress.length > 0 ? 'info' : 'neutral', label: progress.length > 0 ? '进行中' : '待开始' }
    ], [summary, pendingMatches, matchedCount, progress]);

    const loading = summaryLoading || matchesLoading || progressLoading;

    const subjectData = useMemo(() => {
        if (!progress || progress.length === 0) return [];
        return progress.map((p) => ({
            name: p.subject || '未知',
            value: Number(p.progress) || 0,
            target: Number(p.target_score) || 100
        }));
    }, [progress]);

    const matchStatusData = useMemo(() => [
        { name: '已匹配', value: matchedCount, color: '#52c41a' },
        { name: '待确认', value: pendingMatches, color: '#C18C5D' },
        { name: '已拒绝', value: matches.filter((m) => m.status === 'rejected').length, color: '#A85448' }
    ].filter((d) => d.value > 0), [matches, pendingMatches, matchedCount]);

    const weeklyTrend = useMemo(() => {
        const parseDate = (value) => new Date(String(value).replace(' ', 'T'));
        const toDateKey = (date) => `${date.getFullYear()}-${date.getMonth()}-${date.getDate()}`;
        const toLabel = (date) => `${date.getMonth() + 1}/${date.getDate()}`;

        const valuesFallback = [
            ...progress.map((item) => Number(item?.progress)).filter((value) => Number.isFinite(value)),
            Number(summary?.average_score)
        ].filter((value) => Number.isFinite(value));
        const fallbackValue = valuesFallback.length > 0
            ? Math.round(valuesFallback.reduce((sum, value) => sum + value, 0) / valuesFallback.length)
            : 0;

        const progressPoints = (progress || []).map((item) => ({
            date: parseDate(item?.last_updated || item?.created_at),
            value: Number(item?.progress)
        })).filter((item) => Number.isFinite(item.value) && !Number.isNaN(item.date.getTime()));

        const assessmentPoints = (summary?.recent_assessments || []).map((item) => ({
            date: parseDate(item?.assessment_date || item?.created_at),
            value: Number(item?.score)
        })).filter((item) => Number.isFinite(item.value) && !Number.isNaN(item.date.getTime()));

        const allPoints = [...progressPoints, ...assessmentPoints];
        const now = new Date();
        now.setHours(0, 0, 0, 0);

        const result = [];
        for (let index = 3; index >= 0; index -= 1) {
            const weekStart = new Date(now);
            weekStart.setDate(now.getDate() - (index * 7));
            const weekEnd = new Date(weekStart);
            weekEnd.setDate(weekStart.getDate() + 6);
            weekEnd.setHours(23, 59, 59, 999);

            const weekValues = allPoints
                .filter((point) => point.date >= weekStart && point.date <= weekEnd)
                .map((point) => point.value);
            const weekAverage = weekValues.length > 0
                ? Math.round(weekValues.reduce((sum, value) => sum + value, 0) / weekValues.length)
                : fallbackValue;

            result.push({
                key: toDateKey(weekStart),
                label: toLabel(weekStart),
                value: weekAverage
            });
        }

        return result;
    }, [progress, summary?.average_score, summary?.recent_assessments]);

    return (
        <PageScaffold
            title="学生仪表盘"
            subtitle="在同一个视图里查看学习进度、心理状态和匹配协作情况。"
        >
            <MetricGrid
                loading={loading}
                columns={3}
                items={[
                    { title: '心理评估次数', value: summary?.total_assessments ?? 0, hint: '累计评估记录' },
                    { title: '已匹配教师', value: matchedCount, hint: `还有 ${pendingMatches} 个待处理`, accent: '#52c41a' },
                    {
                        title: '平均心理评分',
                        value: summary?.average_score ? Number(summary.average_score).toFixed(1) : '-',
                        hint: '来自历史评估'
                    }
                ]}
            />

            <Row gutter={[16, 16]}>
                <Col xs={24} lg={12}>
                    <ChartPanel title="各学科学习进度" subtitle="按当前学习记录动态生成">
                        <BarChart data={subjectData} height={220} barColor="#5D7052" />
                    </ChartPanel>
                </Col>
                <Col xs={24} lg={12}>
                    <ChartPanel title="匹配状态分布" subtitle="帮助你快速了解协作推进情况">
                        <PieChart data={matchStatusData} width={350} height={220} />
                    </ChartPanel>
                </Col>
            </Row>

            <ChartPanel title="近四周学习综合趋势">
                <LineChart data={weeklyTrend} height={220} lineColor="#7A6E5D" />
            </ChartPanel>

            <SurfaceCard title="待办事项">
                <List
                    bordered={false}
                    dataSource={tasks}
                    renderItem={(item) => (
                        <List.Item extra={<StatusTag tone={item.status}>{item.label}</StatusTag>}>
                            {item.title}
                        </List.Item>
                    )}
                />
            </SurfaceCard>
        </PageScaffold>
    );
};

export default StudentDashboardPage;
