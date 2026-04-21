import { Button, Input } from '../../components/common/primitives';
import { useCallback, useEffect, useState } from 'react';
import api from '../../api';
import { DataTableShell, FilterToolbar, PageScaffold } from '../../components/common';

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
                        { title: '姓名', dataIndex: 'name' },
                        { title: '用户名', dataIndex: 'username' },
                        { title: '年级', dataIndex: 'grade' },
                        { title: '学校', dataIndex: 'school' },
                        { title: '心理状态', dataIndex: 'psychological_status' }
                    ]
                }}
            />
        </PageScaffold>
    );
};

export default TeacherStudentsPage;
