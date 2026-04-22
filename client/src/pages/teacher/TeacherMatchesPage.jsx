import { Button, Input, Select, Space } from '../../components/common/primitives';
import { UserOutlined, CheckOutlined, CloseOutlined, MessageOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import { DataTableShell, FormSection, PageScaffold, StatusTag } from '../../components/common';

const TeacherMatchesPage = () => {
    const navigate = useNavigate();
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);
    const [candidates, setCandidates] = useState([]);
    const [studentId, setStudentId] = useState(null);
    const [messageText, setMessageText] = useState('希望与你建立辅导关系，共同进步！');

    const fetchRows = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/teacher/matches');
            const data = response?.data?.data || [];

            const formatted = data.map((item) => ({
                id: item.id,
                studentName: item.studentName || item.student?.user?.name || '未知学生',
                studentGrade: item.studentGrade || item.student?.grade || '未知年级',
                studentSchool: item.studentSchool || item.student?.school || '',
                studentLearningNeeds: item.studentLearningNeeds || item.student?.learningNeeds || item.student?.learning_needs || '',
                status: item.status,
                requestMessage: item.requestMessage || item.request_message || '',
                createdAt: item.createdAt || item.created_at,
                teacherConfirm: item.teacherConfirm ?? item.teacher_confirm,
                studentConfirm: item.studentConfirm ?? item.student_confirm,
                canTeacherConfirm: item.canTeacherConfirm ?? item.can_teacher_confirm,
                canMessage: item.canMessage ?? item.can_message
            }));

            setRows(formatted);
        } finally {
            setLoading(false);
        }
    }, []);

    const fetchCandidates = useCallback(async () => {
        const response = await api.get('/teacher/matches/candidates');
        const data = response?.data?.data || [];
        setCandidates(data.map((item) => ({
            id: item.id || item.user_id,
            name: item.user?.name || item.name || item.username || '未知',
            grade: item.grade || item.student?.grade || '未知年级'
        })));
    }, []);

    const createMatch = async () => {
        if (!studentId) return;
        await api.post('/teacher/matches', {
            student_id: studentId,
            request_message: messageText
        });
        setStudentId(null);
        setMessageText('希望与你建立辅导关系，共同进步！');
        await fetchRows();
    };

    const decide = useCallback(async (matchId, approved) => {
        await api.put(`/teacher/matches/${matchId}`, { approved });
        await fetchRows();
    }, [fetchRows]);

    useEffect(() => {
        fetchRows();
        fetchCandidates();
    }, [fetchRows, fetchCandidates]);

    useDashboardRealtime({
        onRefresh: () => Promise.all([fetchRows(), fetchCandidates()]),
        scopes: ['matches']
    });

    const columns = useMemo(() => ([
        {
            title: '学生',
            key: 'student',
            render: (_, record) => (
                <div>
                    <strong>{record.studentName}</strong>
                    <div style={{ fontSize: 12, color: 'var(--text-muted)' }}>
                        {[record.studentGrade, record.studentSchool].filter(Boolean).join(' · ') || '暂无学生信息'}
                    </div>
                </div>
            )
        },
        {
            title: '学习需求',
            dataIndex: 'studentLearningNeeds',
            key: 'school',
            render: (text) => text || '暂无'
        },
        {
            title: '状态',
            key: 'status',
            render: (_, record) => {
                if (record.status === 'matched') {
                    return <StatusTag tone="success">已匹配</StatusTag>;
                }
                if (record.status === 'pending_parent') {
                    return <StatusTag tone="info">待家长确认</StatusTag>;
                }
                if (record.status === 'rejected') {
                    return <StatusTag tone="error">已拒绝</StatusTag>;
                }
                return <StatusTag tone="warning">待处理</StatusTag>;
            }
        },
        { title: '请求消息', dataIndex: 'requestMessage', key: 'message', ellipsis: true },
        {
            title: '申请时间',
            dataIndex: 'createdAt',
            key: 'createdAt',
            render: (text) => text ? new Date(text).toLocaleDateString() : '-'
        },
        {
            title: '操作',
            key: 'action',
            width: 150,
            render: (_, record) => {
                const isRejected = record.status === 'rejected';
                if (record.canMessage) {
                    return (
                        <Button size="small" icon={<MessageOutlined />} onClick={() => navigate('/teacher/chat')}>
                            去沟通
                        </Button>
                    );
                }
                if (record.status === 'matched') return <StatusTag tone="success">已匹配</StatusTag>;
                if (isRejected) return <StatusTag tone="error">已拒绝</StatusTag>;
                if (!record.canTeacherConfirm) return <StatusTag tone="info">等待对方</StatusTag>;
                return (
                    <Space>
                        <Button size="small" type="primary" icon={<CheckOutlined />} onClick={() => decide(record.id, true)}>同意</Button>
                        <Button size="small" danger icon={<CloseOutlined />} onClick={() => decide(record.id, false)}>拒绝</Button>
                    </Space>
                );
            }
        }
    ]), [decide, navigate]);

    return (
        <PageScaffold title="匹配管理" subtitle="既可以主动发起新匹配，也能处理学生侧提交的匹配请求。" eyebrow={<StatusTag tone="info"><UserOutlined /> 教师匹配台</StatusTag>}>
            <FormSection title="发起新的匹配请求">
                <Space wrap style={{ width: '100%' }}>
                    <Select
                        style={{ minWidth: 200 }}
                        placeholder="选择学生"
                        value={studentId}
                        onChange={setStudentId}
                        allowClear
                        options={candidates.map((item) => ({ value: item.id, label: `${item.name} - ${item.grade}` }))}
                    />
                    <Input style={{ minWidth: 300 }} value={messageText} onChange={(e) => setMessageText(e.target.value)} placeholder="输入请求消息" />
                    <Button type="primary" onClick={createMatch} disabled={!studentId}>发起匹配</Button>
                </Space>
            </FormSection>

            <DataTableShell
                tableProps={{
                    loading,
                    rowKey: 'id',
                    dataSource: rows,
                    columns,
                    locale: { emptyText: '暂无匹配记录' },
                    pagination: { pageSize: 10 }
                }}
            />
        </PageScaffold>
    );
};

export default TeacherMatchesPage;
