import { Button, Input } from '../../components/common/primitives';
import { useCallback, useEffect, useState } from 'react';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import { DataTableShell, FilterToolbar, PageScaffold, StatusTag } from '../../components/common';

const MATCH_STATUS_META = {
    pending: { label: '待学生确认', tone: 'warning' },
    pending_parent: { label: '待家长确认', tone: 'info' },
    matched: { label: '已建立辅导', tone: 'success' }
};

const getStudentRow = (row) => row?.student || row || {};

const TeacherStudentsPage = () => {
    const [loading, setLoading] = useState(false);
    const [keyword, setKeyword] = useState('');
    const [rows, setRows] = useState([]);

    const fetchRows = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/teacher/students', { params: { keyword } });
            setRows(response?.data?.data || []);
        } finally {
            setLoading(false);
        }
    }, [keyword]);

    useEffect(() => {
        fetchRows();
    }, [fetchRows]);

    useDashboardRealtime({
        onRefresh: fetchRows,
        scopes: ['matches', 'children', 'dashboard']
    });

    return (
        <PageScaffold title="学生管理" subtitle="查看你当前服务中的学生，并按姓名或学校快速筛选。">
            <DataTableShell
                toolbar={(
                    <FilterToolbar
                        filters={(
                            <Input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="按姓名/学校搜索" />
                        )}
                        actions={<Button type="primary" onClick={fetchRows}>查询</Button>}
                    />
                )}
                tableProps={{
                    loading,
                    rowKey: 'id',
                    dataSource: rows,
                    pagination: { pageSize: 10 },
                    columns: [
                        { title: '姓名', render: (_, row) => getStudentRow(row).user?.name || row.name || '-' },
                        { title: '用户名', render: (_, row) => getStudentRow(row).user?.username || row.username || '-' },
                        { title: '年级', render: (_, row) => getStudentRow(row).grade || row.grade || '-' },
                        { title: '学校', render: (_, row) => getStudentRow(row).school || row.school || '-' },
                        {
                            title: '关系状态',
                            dataIndex: 'match_status',
                            render: (value) => {
                                const meta = MATCH_STATUS_META[value] || { label: value || '未知状态', tone: 'neutral' };
                                return <StatusTag tone={meta.tone}>{meta.label}</StatusTag>;
                            }
                        },
                        { title: '心理状态', render: (_, row) => getStudentRow(row).psychological_status || getStudentRow(row).psychologicalStatus || row.psychological_status || '-' }
                    ]
                }}
            />
        </PageScaffold>
    );
};

export default TeacherStudentsPage;
