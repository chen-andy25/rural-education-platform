import { Segmented } from '../../components/common/primitives';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { DataTableShell, PageScaffold } from '../../components/common';

const ParentReportsPage = () => {
    const [view, setView] = useState('progress');
    const [progressLoading, setProgressLoading] = useState(false);
    const [psychologyLoading, setPsychologyLoading] = useState(false);
    const [progressRows, setProgressRows] = useState([]);
    const [psychologyRows, setPsychologyRows] = useState([]);

    const fetchProgressRows = useCallback(async () => {
        setProgressLoading(true);
        try {
            const response = await api.get('/parent/reports');
            setProgressRows(response?.data?.data || []);
        } finally {
            setProgressLoading(false);
        }
    }, []);

    const fetchPsychologyRows = useCallback(async () => {
        setPsychologyLoading(true);
        try {
            const response = await api.get('/parent/psychology');
            setPsychologyRows(response?.data?.data || []);
        } finally {
            setPsychologyLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchProgressRows();
        fetchPsychologyRows();
    }, [fetchProgressRows, fetchPsychologyRows]);

    const columns = useMemo(() => {
        if (view === 'psychology') {
            return [
                { title: '学生', dataIndex: 'student_name' },
                { title: '评分', dataIndex: 'score' },
                { title: '评估者', dataIndex: 'assessor_name' },
                { title: '建议', dataIndex: 'recommendations' },
                {
                    title: '评估日期',
                    dataIndex: 'assessment_date',
                    render: (value) => value || '-'
                }
            ];
        }

        return [
            { title: '学生', dataIndex: 'student_name' },
            { title: '科目数', dataIndex: 'subjects_count' },
            {
                title: '平均进度',
                dataIndex: 'average_progress',
                render: (value) => value == null ? '-' : `${Number(value).toFixed(1)}%`
            },
            {
                title: '最近科目',
                dataIndex: 'latest_subject',
                render: (value) => value || '-'
            },
            {
                title: '最近更新',
                dataIndex: 'latest_updated',
                render: (value) => value || '-'
            },
            {
                title: '最近备注',
                dataIndex: 'latest_notes',
                render: (value) => value || '暂无'
            }
        ];
    }, [view]);

    const rows = view === 'progress' ? progressRows : psychologyRows;
    const loading = view === 'progress' ? progressLoading : psychologyLoading;
    const rowKey = view === 'progress' ? 'student_id' : 'id';

    return (
        <PageScaffold title="学习报告" subtitle="同一页查看孩子的学习进度摘要与心理评估摘要，两类数据各走正确来源。">
            <Segmented
                style={{ marginBottom: 16 }}
                value={view}
                onChange={setView}
                options={[
                    { label: '学习进度摘要', value: 'progress' },
                    { label: '心理评估摘要', value: 'psychology' }
                ]}
            />
            <DataTableShell
                tableProps={{
                    loading,
                    rowKey,
                    dataSource: rows,
                    columns,
                    locale: {
                        emptyText: view === 'progress' ? '暂无学习进度摘要' : '暂无心理评估摘要'
                    }
                }}
            />
        </PageScaffold>
    );
};

export default ParentReportsPage;
