import { Button, Space } from '../../components/common/primitives';
import { useEffect, useState } from 'react';
import api from '../../api';
import { DataTableShell, PageScaffold, StatusTag } from '../../components/common';

const ParentMatchesPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);

    const fetchRows = async () => {
        setLoading(true);
        try {
            const response = await api.get('/parent/matches');
            setRows((response?.data?.data || []).map((item) => ({
                ...item,
                student_name: item.student_name || item.student?.user?.name || '未知学生',
                teacher_name: item.teacher_name || item.teacher?.user?.name || '未知教师'
            })));
        } finally {
            setLoading(false);
        }
    };

    const handleDecision = async (id, approved) => {
        await api.patch(`/parent/matches/${id}`, { approved });
        await fetchRows();
    };

    useEffect(() => {
        fetchRows();
    }, []);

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
                                <StatusTag tone={value === 'matched' ? 'success' : value === 'rejected' ? 'error' : 'warning'}>
                                    {value}
                                </StatusTag>
                            )
                        },
                        {
                            title: '操作',
                            render: (_, row) => {
                                const canAct = !row.parent_confirm && row.status !== 'matched' && row.status !== 'rejected';
                                if (!canAct) return '-';
                                return (
                                    <Space>
                                        <Button type="primary" size="small" onClick={() => handleDecision(row.id, true)}>同意</Button>
                                        <Button danger size="small" onClick={() => handleDecision(row.id, false)}>拒绝</Button>
                                    </Space>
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
