import { Button, Form, Input, InputNumber, Select, Space } from '../../components/common/primitives';
import { useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { DataTableShell, FormSection, PageScaffold, StatusTag } from '../../components/common';

const MATCH_STATUS_LABELS = {
    pending: '待学生确认',
    pending_parent: '待家长确认',
    matched: '已建立辅导'
};

const getStudentRow = (row) => row?.student || row || {};

const TeacherPsychologyPage = () => {
    const [rows, setRows] = useState([]);
    const [students, setStudents] = useState([]);
    const [loading, setLoading] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [form] = Form.useForm();

    const fetchAssessments = async () => {
        setLoading(true);
        try {
            const response = await api.get('/teacher/psychology/assessments');
            const data = response?.data?.data || [];
            setRows(data.map((item) => ({
                id: item.id,
                studentName: item.studentName || item.student_name || item.student?.user?.name || '未知学生',
                studentGrade: item.studentGrade || item.student_grade || item.student?.grade || '',
                score: Number(item.score),
                comments: item.comments || '',
                recommendations: item.recommendations || '',
                assessmentDate: item.assessmentDate || item.assessment_date || item.created_at
            })));
        } finally {
            setLoading(false);
        }
    };

    const fetchStudents = async () => {
        try {
            const response = await api.get('/teacher/students');
            const data = response?.data?.data || [];
            setStudents(data.map((s) => ({
                id: s.student_id || getStudentRow(s).id || s.id || s.user_id,
                name: getStudentRow(s).user?.name || s.name || s.username || '未知',
                grade: getStudentRow(s).grade || s.grade || '未知年级',
                matchStatus: s.match_status
            })));
        } catch {
            setStudents([]);
        }
    };

    const onSubmit = async (values) => {
        setSubmitting(true);
        try {
            await api.post('/teacher/psychology/assessments', {
                student_id: values.studentId,
                score: values.score,
                comments: values.comments,
                recommendations: values.recommendations
            });
            form.resetFields();
            await fetchAssessments();
        } finally {
            setSubmitting(false);
        }
    };

    useEffect(() => {
        fetchAssessments();
        fetchStudents();
    }, []);

    const columns = useMemo(() => ([
        {
            title: '学生',
            key: 'student',
            render: (_, record) => (
                <div>
                    <strong>{record.studentName}</strong>
                    {record.studentGrade ? <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>{record.studentGrade}</div> : null}
                </div>
            )
        },
        {
            title: '评分',
            dataIndex: 'score',
            key: 'score',
            width: 100,
            render: (score) => <StatusTag tone={score >= 80 ? 'success' : score >= 60 ? 'warning' : 'error'}>{score}分</StatusTag>
        },
        { title: '评语', dataIndex: 'comments', key: 'comments', ellipsis: true },
        { title: '建议', dataIndex: 'recommendations', key: 'recommendations', ellipsis: true },
        {
            title: '评估时间',
            dataIndex: 'assessmentDate',
            key: 'assessmentDate',
            width: 120,
            render: (text) => text ? new Date(text).toLocaleDateString() : '-'
        }
    ]), []);

    return (
        <PageScaffold title="心理辅导" subtitle="创建学生心理评估，并持续跟踪历史记录。">
            <FormSection title="为学生创建心理评估">
                <Form form={form} layout="inline" onFinish={onSubmit}>
                    <Form.Item name="studentId" rules={[{ required: true, message: '请选择学生' }]}>
                        <Select
                            placeholder="选择学生"
                            style={{ width: 220 }}
                            showSearch
                            optionFilterProp="label"
                            options={students.map((s) => ({
                                value: s.id,
                                label: `${s.name} - ${s.grade} · ${MATCH_STATUS_LABELS[s.matchStatus] || '有效关系'}`
                            }))}
                        />
                    </Form.Item>
                    <Form.Item name="score" rules={[{ required: true, message: '请输入评分' }]}>
                        <InputNumber min={0} max={100} placeholder="评分(0-100)" style={{ width: 140 }} />
                    </Form.Item>
                    <Form.Item name="comments" rules={[{ required: true, message: '请输入评语' }]}>
                        <Input placeholder="评语" style={{ width: 200 }} />
                    </Form.Item>
                    <Form.Item name="recommendations">
                        <Input placeholder="建议" style={{ width: 200 }} />
                    </Form.Item>
                    <Button htmlType="submit" type="primary" loading={submitting}>提交评估</Button>
                </Form>
            </FormSection>

            <DataTableShell
                title="历史评估记录"
                tableProps={{
                    loading,
                    rowKey: 'id',
                    dataSource: rows,
                    columns,
                    locale: { emptyText: '暂无评估记录' },
                    pagination: { pageSize: 10 }
                }}
            />
        </PageScaffold>
    );
};

export default TeacherPsychologyPage;
