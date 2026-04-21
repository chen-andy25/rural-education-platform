import { useEffect, useState } from 'react';
import api from '../../api';
import { DataTableShell, PageScaffold, StatusTag } from '../../components/common';

const ParentPsychologyPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);

    const fetchRows = async () => {
        setLoading(true);
        try {
            const response = await api.get('/parent/psychology');
            setRows(response?.data?.data || []);
        } finally {
            setLoading(false);
        }
    };

    useEffect(() => {
        fetchRows();
    }, []);

    return (
        <PageScaffold title="心理状态" subtitle="查看不同评估者给出的心理评估记录与建议。">
            <DataTableShell
                tableProps={{
                    rowKey: 'id',
                    loading,
                    dataSource: rows,
                    columns: [
                        { title: '学生', dataIndex: 'student_name' },
                        { title: '评分', dataIndex: 'score' },
                        {
                            title: '评估者',
                            render: (_, row) => (
                                <StatusTag tone={row.assessor_role === 'teacher' ? 'info' : 'neutral'}>
                                    {row.assessor_name}
                                </StatusTag>
                            )
                        },
                        { title: '建议', dataIndex: 'recommendations' },
                        { title: '日期', dataIndex: 'assessment_date' }
                    ]
                }}
            />
        </PageScaffold>
    );
};

export default ParentPsychologyPage;
