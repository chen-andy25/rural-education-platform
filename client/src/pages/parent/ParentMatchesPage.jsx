import { Button, Space } from '../../components/common/primitives';
import { MessageOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import { DataTableShell, PageScaffold, StatusTag } from '../../components/common';

const ParentMatchesPage = () => {
    const navigate = useNavigate();
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);

    const fetchRows = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/parent/matches');
            setRows((response?.data?.data || []).map((item) => ({
                ...item,
                student_name: item.student_name || item.student?.user?.name || '未知学生',
                teacher_name: item.teacher_name || item.teacher?.user?.name || '未知教师',
                can_parent_confirm: item.can_parent_confirm ?? item.canParentConfirm,
                can_message: item.can_message ?? item.canMessage
            })));
        } finally {
            setLoading(false);
        }
    }, []);

    const handleDecision = async (id, approved) => {
        await api.patch(`/parent/matches/${id}`, { approved });
        await fetchRows();
    };

    useEffect(() => {
        fetchRows();
    }, []);

    useDashboardRealtime({
        onRefresh: fetchRows,
        scopes: ['matches', 'children']
    });

    return (
        <PageScaffold title="匹配确认" subtitle="家长可以在这里确认或拒绝孩子与教师之间的匹配关系。">
            <DataTableShell
                tableProps={{
                    rowKey: 'id',
                    loading,
                    dataSource: rows,
                    columns: [
                        { title: '学生', dataIndex: 'student_name' },
                        { title: '教师', dataIndex: 'teacher_name' },
                        {
                            title: '状态',
                            dataIndex: 'status',
                            render: (value) => (
                                <StatusTag tone={value === 'matched' ? 'success' : value === 'rejected' ? 'error' : value === 'pending_parent' ? 'info' : 'warning'}>
                                    {value === 'matched' ? '已匹配' : value === 'rejected' ? '已拒绝' : value === 'pending_parent' ? '待家长确认' : '待处理'}
                                </StatusTag>
                            )
                        },
                        {
                            title: '操作',
                            render: (_, row) => {
                                const canAct = Boolean(row.can_parent_confirm);
                                if (canAct) {
                                    return (
                                        <Space>
                                            <Button type="primary" size="small" onClick={() => handleDecision(row.id, true)}>同意</Button>
                                            <Button danger size="small" onClick={() => handleDecision(row.id, false)}>拒绝</Button>
                                        </Space>
                                    );
                                }
                                if (row.can_message) {
                                    return (
                                        <Button size="small" icon={<MessageOutlined />} onClick={() => navigate('/parent/chat')}>
                                            去沟通
                                        </Button>
                                    );
                                }
                                if (row.status === 'matched') {
                                    return <StatusTag tone="success">已匹配</StatusTag>;
                                }
                                return (
                                    '-'
                                );
                            }
                        }
                    ]
                }}
            />
        </PageScaffold>
    );
};

export default ParentMatchesPage;
