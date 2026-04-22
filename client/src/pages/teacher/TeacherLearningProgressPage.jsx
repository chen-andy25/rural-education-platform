import { Button, Form, Input, InputNumber, Modal, Select, Space } from '../../components/common/primitives';
import { EditOutlined, PlusOutlined } from '@ant-design/icons';
import { useCallback, useMemo, useState } from 'react';
import api from '../../api';
import { useFetch } from '../../hooks';
import {
    DataTableShell,
    EmptyState,
    PageScaffold,
    StatusTag
} from '../../components/common';

const { TextArea } = Input;

const SUBJECTS = ['语文', '数学', '英语', '物理', '化学', '生物', '历史', '地理', '政治'];
const MATCH_STATUS_LABELS = {
    pending: '待学生确认',
    pending_parent: '待家长确认',
    matched: '已建立辅导'
};

const getStudentRow = (row) => row?.student || row || {};

const getProgressTone = (progress) => {
    if (progress >= 80) return 'success';
    if (progress >= 60) return 'info';
    if (progress >= 40) return 'warning';
    return 'error';
};

const TeacherLearningProgressPage = () => {
    const [selectedStudent, setSelectedStudent] = useState(null);
    const [modalOpen, setModalOpen] = useState(false);
    const [editingRecord, setEditingRecord] = useState(null);
    const [submitting, setSubmitting] = useState(false);
    const [form] = Form.useForm();

    const { data: students, loading: studentsLoading } = useFetch('/teacher/students', {
        initialData: [],
        transform: (res) => res || []
    });

    const { data: progress, loading: progressLoading, refresh: refreshProgress } = useFetch(
        selectedStudent ? `/teacher/learning-progress/${selectedStudent}` : null,
        { initialData: [] }
    );

    const handleAdd = useCallback(() => {
        setEditingRecord(null);
        form.resetFields();
        setModalOpen(true);
    }, [form]);

    const handleEdit = useCallback((record) => {
        setEditingRecord(record);
        form.setFieldsValue({
            subject: record.subject,
            progress: Number(record.progress),
            target_score: record.target_score ? Number(record.target_score) : undefined,
            notes: record.notes
        });
        setModalOpen(true);
    }, [form]);

    const handleSubmit = useCallback(async (values) => {
        if (!selectedStudent) return;

        setSubmitting(true);
        try {
            await api.post(`/teacher/learning-progress/${selectedStudent}`, {
                subject: values.subject,
                progress: values.progress,
                target_score: values.target_score,
                notes: values.notes
            });
            setModalOpen(false);
            await refreshProgress();
        } finally {
            setSubmitting(false);
        }
    }, [selectedStudent, refreshProgress]);

    const columns = useMemo(() => [
        { title: '科目', dataIndex: 'subject', width: 100 },
        {
            title: '进度',
            dataIndex: 'progress',
            width: 120,
            render: (value) => <StatusTag tone={getProgressTone(Number(value))}>{Number(value).toFixed(1)}%</StatusTag>
        },
        {
            title: '目标分数',
            dataIndex: 'target_score',
            width: 100,
            render: (value) => value ? `${value}分` : '-'
        },
        { title: '备注', dataIndex: 'notes', ellipsis: true },
        { title: '更新时间', dataIndex: 'last_updated', width: 180 },
        {
            title: '操作',
            width: 80,
            render: (_, record) => (
                <Button type="link" size="small" icon={<EditOutlined />} onClick={() => handleEdit(record)}>
                    编辑
                </Button>
            )
        }
    ], [handleEdit]);

    const studentOptions = useMemo(() =>
        students.map((s) => ({
            value: s.student_id || s.id,
            label: `${s.student_name || getStudentRow(s).user?.name || s.name || '未命名学生'} (${getStudentRow(s).grade || s.grade || '未知年级'}) · ${MATCH_STATUS_LABELS[s.match_status] || '有效关系'}`
        })),
        [students]
    );

    return (
        <PageScaffold
            title="学习进度管理"
            subtitle="按学生维护各科进度、目标和学习备注。"
            actions={(
                <Space wrap>
                    <Select
                        placeholder="选择学生"
                        style={{ width: 220 }}
                        options={studentOptions}
                        loading={studentsLoading}
                        onChange={setSelectedStudent}
                        showSearch
                        optionFilterProp="label"
                    />
                    <Button type="primary" icon={<PlusOutlined />} onClick={handleAdd} disabled={!selectedStudent}>
                        添加进度
                    </Button>
                </Space>
            )}
        >
            {selectedStudent ? (
                <DataTableShell
                    title="进度记录"
                    tableProps={{
                        loading: progressLoading,
                        rowKey: 'id',
                        dataSource: progress,
                        columns,
                        pagination: false
                    }}
                />
            ) : (
                <EmptyState title="请选择一个学生" description="选择学生后即可查看或维护其学习进度。" />
            )}

            <Modal title={editingRecord ? '编辑学习进度' : '添加学习进度'} open={modalOpen} onCancel={() => setModalOpen(false)} footer={null} destroyOnClose>
                <Form form={form} layout="vertical" onFinish={handleSubmit}>
                    <Form.Item name="subject" label="科目" rules={[{ required: true, message: '请选择科目' }]}>
                        <Select placeholder="选择科目" options={SUBJECTS.map((s) => ({ value: s, label: s }))} disabled={!!editingRecord} />
                    </Form.Item>
                    <Form.Item name="progress" label="进度 (%)" rules={[{ required: true, message: '请输入进度' }]}>
                        <InputNumber min={0} max={100} precision={1} style={{ width: '100%' }} />
                    </Form.Item>
                    <Form.Item name="target_score" label="目标分数">
                        <InputNumber min={0} max={100} precision={1} style={{ width: '100%' }} />
                    </Form.Item>
                    <Form.Item name="notes" label="备注">
                        <TextArea rows={3} placeholder="学习情况备注..." />
                    </Form.Item>
                    <Form.Item style={{ marginBottom: 0, textAlign: 'right' }}>
                        <Space>
                            <Button onClick={() => setModalOpen(false)}>取消</Button>
                            <Button type="primary" htmlType="submit" loading={submitting}>{editingRecord ? '更新' : '添加'}</Button>
                        </Space>
                    </Form.Item>
                </Form>
            </Modal>
        </PageScaffold>
    );
};

export default TeacherLearningProgressPage;
