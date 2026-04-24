import { Button, Form, Input, InputNumber, Progress } from '../../components/common/primitives';
import { useEffect, useMemo, useState } from 'react';
import { wellbeingApi } from '../../api/wellbeingApi';
import {
    DataTableShell,
    FormSection,
    MetricGrid,
    PageScaffold,
    StatusTag,
    SurfaceCard
} from '../../components/common';

const StudentPsychologicalPage = () => {
    const [summary, setSummary] = useState(null);
    const [assessments, setAssessments] = useState([]);
    const [submitting, setSubmitting] = useState(false);
    const [loading, setLoading] = useState(false);
    const [form] = Form.useForm();

    const fetchData = async () => {
        setLoading(true);
        try {
            const [summaryData, assessmentsData] = await Promise.all([
                wellbeingApi.getSummary(),
                wellbeingApi.getAssessments()
            ]);
            setSummary(summaryData);
            setAssessments(assessmentsData);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchData();
    }, []);

    const onSubmit = async (values) => {
        setSubmitting(true);
        try {
            await wellbeingApi.createAssessment({
                score: values.score,
                comments: values.comments,
                recommendations: values.recommendations
            });
            form.resetFields();
            await fetchData();
        } finally {
            setSubmitting(false);
        }
    };

    const recentAssessments = summary?.recent_assessments || summary?.recentAssessments || [];
    const totalAssessments = summary?.total_assessments ?? summary?.totalAssessments ?? assessments.length ?? 0;
    const averageScore = summary?.average_score ?? summary?.averageScore;
    const hasLatestAssessment = recentAssessments.length > 0;
    const latestScore = Number(recentAssessments[0]?.score ?? 0);

    const columns = useMemo(() => ([
        {
            title: '评分',
            dataIndex: 'score',
            key: 'score',
            width: 100,
            render: (score) => <StatusTag tone={score >= 80 ? 'success' : score >= 60 ? 'warning' : 'error'}>{score}分</StatusTag>
        },
        {
            title: '状态',
            key: 'status',
            width: 100,
            render: (_, record) => scoreLabel(record.score)
        },
        { title: '评语', dataIndex: 'comments', key: 'comments', ellipsis: true },
        {
            title: '评估时间',
            dataIndex: 'assessment_date',
            key: 'assessment_date',
            render: (text) => text ? new Date(text).toLocaleDateString() : '-'
        }
    ]), []);

    return (
        <PageScaffold title="心理支持" subtitle="查看你的心理评估趋势，并定期提交自评反馈。">
            <MetricGrid
                loading={loading}
                columns={3}
                items={[
                    { title: '评估次数', value: totalAssessments, hint: '累计评估记录' },
                    {
                        title: '平均分',
                        value: averageScore != null ? Number(averageScore).toFixed(1) : '-',
                        hint: '最近阶段整体状态',
                        accent: latestScore >= 80 ? '#52c41a' : latestScore >= 60 ? '#C18C5D' : '#A85448'
                    },
                    { title: '最近评分', value: hasLatestAssessment ? `${latestScore.toFixed(0)}分` : '-', hint: '基于最近一次评估' }
                ]}
            />

            {hasLatestAssessment ? (
                <SurfaceCard title="最近状态趋势">
                    <Progress
                        percent={latestScore}
                        strokeColor={latestScore >= 80 ? '#52c41a' : latestScore >= 60 ? '#C18C5D' : '#A85448'}
                        format={() => scoreLabel(latestScore)}
                    />
                </SurfaceCard>
            ) : null}

            <FormSection title="提交心理自评" subtitle="请根据最近一周的整体感受如实填写，帮助老师和家长理解你的状态。">
                <Form form={form} layout="vertical" onFinish={onSubmit}>
                    <Form.Item name="score" label="心理状态评分 (0-100)" rules={[{ required: true, message: '请输入评分' }]}>
                        <InputNumber min={0} max={100} style={{ width: '100%' }} placeholder="请输入 0-100 的分数" />
                    </Form.Item>
                    <Form.Item name="comments" label="当前状态描述" rules={[{ required: true, message: '请描述你的状态' }]}>
                        <Input.TextArea rows={3} placeholder="例如：本周学习压力适中，睡眠质量良好……" />
                    </Form.Item>
                    <Form.Item name="recommendations" label="希望获得的支持">
                        <Input.TextArea rows={2} placeholder="例如：希望老师多关注我的数学学习……" />
                    </Form.Item>
                    <Button type="primary" htmlType="submit" loading={submitting}>提交自评</Button>
                </Form>
            </FormSection>

            <DataTableShell
                title="历史评估记录"
                tableProps={{
                    loading,
                    rowKey: 'id',
                    dataSource: assessments,
                    columns,
                    locale: { emptyText: '暂无评估记录' },
                    pagination: { pageSize: 5 }
                }}
            />
        </PageScaffold>
    );
};

const scoreLabel = (score) => {
    if (score >= 80) return '优秀';
    if (score >= 60) return '良好';
    return '需关注';
};

export default StudentPsychologicalPage;
