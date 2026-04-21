import { Col, Row } from '../../components/common/primitives';
import { StarOutlined, CheckCircleOutlined, AimOutlined } from '@ant-design/icons';
import { useEffect, useState } from 'react';
import api from '../../api';
import { AppButton, EmptyState, InfoNotice, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';
import styles from './StudentAiRecommendationPage.module.css';

const MOCK_RECOMMENDATIONS = [
    { id: 101, teacherId: 1, name: '李老师', subject: '数学', experience: '6年', rating: 4.8, specialties: '初中数学、学习规划、应用题突破', matchReason: '你的数学基础需要加强，李老师擅长基础夯实与题型拆解' },
    { id: 102, teacherId: 2, name: '周老师', subject: '英语', experience: '8年', rating: 4.7, specialties: '词汇训练、口语提升、听力强化', matchReason: '英语学习需求强烈，周老师有丰富的乡村英语教学经验' },
    { id: 103, teacherId: 3, name: '陈老师', subject: '语文', experience: '5年', rating: 4.6, specialties: '阅读理解、写作指导、古诗文', matchReason: '语文提升空间大，陈老师的阅读方法训练体系非常适合' }
];

const StudentAiRecommendationPage = () => {
    const [rows, setRows] = useState([]);
    const [loading, setLoading] = useState(true);
    const [requestingId, setRequestingId] = useState(null);
    const [isMockData, setIsMockData] = useState(false);

    useEffect(() => {
        let disposed = false;

        const fetchRecommendations = async () => {
            setLoading(true);
            try {
                const response = await api.get('/student/matches/recommendations');
                const data = response?.data?.data || [];

                if (!disposed && data.length > 0) {
                    setRows(data.map((item) => ({
                        id: item.id,
                        teacherId: item.teacherId || item.teacher_id || item.teacher?.id,
                        name: item.teacherName || item.name || item.teacher?.user?.name || '未知教师',
                        subject: item.subject || item.teacher?.subject,
                        experience: item.experience || item.teacher?.experience,
                        rating: Number(item.rating || item.matchScore || item.match_score || item.teacher?.rating || 0),
                        specialties: item.specialties || item.teacher?.specialties || '',
                        matchReason: item.reason || item.matchReason || 'AI智能推荐'
                    })));
                    setIsMockData(false);
                } else if (!disposed) {
                    setRows(MOCK_RECOMMENDATIONS);
                    setIsMockData(true);
                }
            } catch {
                if (!disposed) {
                    setRows(MOCK_RECOMMENDATIONS);
                    setIsMockData(true);
                }
            } finally {
                if (!disposed) setLoading(false);
            }
        };

        fetchRecommendations();

        return () => {
            disposed = true;
        };
    }, []);

    const handleRequest = async (teacherId) => {
        setRequestingId(teacherId);
        try {
            await api.post('/student/matches/create', {
                teacher_id: teacherId,
                request_message: '来自AI推荐页面的匹配请求'
            });
            setRows((prev) => prev.filter((item) => item.teacherId !== teacherId));
        } finally {
            setRequestingId(null);
        }
    };

    return (
        <PageScaffold title="AI 推荐教师" subtitle="基于你的学习情况，智能推荐更适合你的教师。" eyebrow={<StatusTag tone="info"><AimOutlined /> AI 推荐</StatusTag>}>
            {isMockData ? (
                <InfoNotice tone="success" title="当前显示系统推荐教师列表" description="AI 智能推荐服务暂未启用，因此先使用内置推荐样例保持页面体验一致。" />
            ) : null}

            {rows.length === 0 && !loading ? <EmptyState title="暂无可用推荐教师" description="稍后再来看看，或先手动浏览教师列表。" /> : null}

            <Row gutter={[16, 16]}>
                {rows.map((item) => (
                    <Col xs={24} md={12} xl={8} key={item.id || item.teacherId}>
                        <SurfaceCard hoverable className={styles.card}>
                            <div className={styles.cardBody}>
                                <div className={styles.cardHeader}>
                                    <span className={styles.teacherName}>{item.name}</span>
                                    <StatusTag tone="info">{item.subject}</StatusTag>
                                </div>
                                <div className={styles.metaText}>教龄：{item.experience || '待补充'}</div>
                                <div className={styles.rating}>
                                    <StarOutlined /> {item.rating?.toFixed(1) || '暂无'}
                                </div>
                                <div className={styles.specialties}>专长：{item.specialties || '暂无介绍'}</div>
                                <SurfaceCard variant="muted" padded>
                                    <div className={styles.reasonText}>推荐理由：{item.matchReason}</div>
                                </SurfaceCard>
                                <AppButton
                                    icon={<CheckCircleOutlined />}
                                    block
                                    loading={requestingId === item.teacherId}
                                    onClick={() => handleRequest(item.teacherId)}
                                >
                                    立即匹配
                                </AppButton>
                            </div>
                        </SurfaceCard>
                    </Col>
                ))}
            </Row>
        </PageScaffold>
    );
};

export default StudentAiRecommendationPage;
