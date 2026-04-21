import { useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { DataTableShell, MetricGrid, PageScaffold } from '../../components/common';

const AdminAIConfigPage = () => {
    const [rows, setRows] = useState([]);

    useEffect(() => {
        let disposed = false;

        api.get('/admin/ai/recommendations')
            .then((response) => {
                if (disposed) return;
                setRows((response?.data?.data || []).map((item) => ({
                    id: item.id,
                    student_name: item.student_name || item.student?.user?.name || '未知学生',
                    teacher_name: item.teacher_name || item.teacher?.user?.name || '未知教师',
                    match_score: Number(item.match_score || item.matchScore || 0),
                    reason: item.reason || '暂无推荐原因'
                })));
            })
            .catch(() => {
                if (disposed) return;
            });

        return () => {
            disposed = true;
        };
    }, []);

    const averageScore = useMemo(
        () => rows.length ? rows.reduce((sum, item) => sum + Number(item.match_score || 0), 0) / rows.length : 0,
        [rows]
    );

    return (
        <PageScaffold title="AI 配置与推荐" subtitle="查看平台当前推荐记录和匹配分布，作为后续 AI 策略调优的基础视图。">
            <MetricGrid
                columns={2}
                items={[
                    { title: '推荐记录数', value: rows.length, hint: '当前已生成的匹配推荐' },
                    { title: '平均匹配分', value: averageScore.toFixed(2), hint: '基于现有推荐结果计算' }
                ]}
            />
            <DataTableShell
                tableProps={{
                    rowKey: 'id',
                    dataSource: rows,
                    columns: [
                        { title: '学生', dataIndex: 'student_name' },
                        { title: '教师', dataIndex: 'teacher_name' },
                        { title: '匹配分', dataIndex: 'match_score' },
                        { title: '推荐原因', dataIndex: 'reason' }
                    ]
                }}
            />
        </PageScaffold>
    );
};

export default AdminAIConfigPage;
