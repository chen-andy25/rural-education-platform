import { useEffect, useState } from 'react';
import api from '../../api';
import { DataTableShell, PageScaffold } from '../../components/common';

const ParentReportsPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);

    const fetchRows = async () => {
        setLoading(true);
        try {
            const response = await api.get('/parent/reports');
            setRows(response?.data?.data || []);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchRows();
    }, []);

    return (
        <PageScaffold title="学习报告" subtitle="查看孩子最近的学习评分、评估日期与反馈评语。">
            <DataTableShell
                tableProps={{
                    loading,
                    rowKey: 'student_id',
                    dataSource: rows,
                    columns: [
                        { title: '学生', dataIndex: 'student_name' },
                        { title: '最近评分', dataIndex: 'score' },
                        { title: '评估日期', dataIndex: 'assessment_date' },
                        { title: '评语', dataIndex: 'comments' }
                    ]
                }}
            />
        </PageScaffold>
    );
};

export default ParentReportsPage;
