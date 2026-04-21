import { Col, Empty, Progress, Row } from '../../components/common/primitives';
import { useMemo } from 'react';
import { useFetch } from '../../hooks';
import { MetricGrid, PageScaffold, SurfaceCard } from '../../components/common';
import styles from './StudentLearningProgressPage.module.css';

const getProgressColor = (progress) => {
    if (progress >= 80) return '#52c41a';
    if (progress >= 60) return '#1890ff';
    if (progress >= 40) return '#faad14';
    return '#f5222d';
};

const StudentLearningProgressPage = () => {
    const { data, loading } = useFetch('/student/learning-progress', {
        initialData: { subjects: [], summary: {} },
        transform: (rows = []) => {
            const subjects = rows || [];
            const totalSubjects = subjects.length;
            const progressValues = subjects.map((item) => Number(item.progress || 0));
            const averageProgress = totalSubjects > 0
                ? (progressValues.reduce((sum, value) => sum + value, 0) / totalSubjects).toFixed(1)
                : 0;
            const maxProgress = totalSubjects > 0 ? Math.max(...progressValues) : 0;

            return {
                subjects,
                summary: {
                    total_subjects: totalSubjects,
                    average_progress: averageProgress,
                    max_progress: maxProgress
                }
            };
        }
    });

    const subjects = useMemo(() => data?.subjects || [], [data]);
    const summary = useMemo(() => data?.summary || {}, [data]);

    return (
        <PageScaffold title="学习进度" subtitle="查看各科目学习进度与整体摘要。">
            <MetricGrid
                loading={loading}
                columns={3}
                items={[
                    { title: '学习科目', value: summary.total_subjects || 0, hint: '当前已跟踪科目数' },
                    { title: '平均进度', value: `${summary.average_progress || 0}%`, hint: '基于已记录的学习进度', accent: getProgressColor(Number(summary.average_progress)) },
                    { title: '最高进度', value: `${summary.max_progress || 0}%`, hint: '本阶段最优表现', accent: '#52c41a' }
                ]}
            />

            <SurfaceCard title="各科目进度" loose>
                {subjects.length === 0 && !loading ? (
                    <Empty description="暂无学习进度记录" />
                ) : (
                    <Row gutter={[16, 16]}>
                        {subjects.map((item) => (
                            <Col xs={24} sm={12} md={8} key={item.id}>
                                <SurfaceCard variant="muted" hoverable>
                                    <div className={styles.subjectHeader}>
                                        <strong className={styles.subjectTitle}>{item.subject}</strong>
                                        {item.target_score && (
                                            <span className={styles.subjectTarget}>
                                                目标: {item.target_score}分
                                            </span>
                                        )}
                                    </div>
                                    <Progress
                                        percent={Number(item.progress)}
                                        strokeColor={getProgressColor(Number(item.progress))}
                                        status={Number(item.progress) >= (item.target_score || 100) ? 'success' : 'active'}
                                    />
                                    {item.notes ? (
                                        <div className={styles.subjectNotes}>
                                            {item.notes}
                                        </div>
                                    ) : null}
                                    <div className={styles.subjectUpdated}>
                                        更新于: {item.last_updated}
                                    </div>
                                </SurfaceCard>
                            </Col>
                        ))}
                    </Row>
                )}
            </SurfaceCard>
        </PageScaffold>
    );
};

export default StudentLearningProgressPage;
