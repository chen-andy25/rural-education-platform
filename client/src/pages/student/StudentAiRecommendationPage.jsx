import { Col, Row, message } from '../../components/common/primitives';
import { StarOutlined, CheckCircleOutlined, AimOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useState } from 'react';
import { matchApi } from '../../api/matchApi';
import { useDashboardRealtime } from '../../hooks';
import { AppButton, CardTitle, EmptyState, InfoNotice, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';
import styles from './StudentAiRecommendationPage.module.css';

const StudentAiRecommendationPage = () => {
    const [rows, setRows] = useState([]);
    const [loading, setLoading] = useState(true);
    const [requestingId, setRequestingId] = useState(null);
    const [error, setError] = useState('');

    const fetchRecommendations = useCallback(async () => {
        setLoading(true);
        try {
            const data = await matchApi.getStudentRecommendations();
            const recommendationList = Array.isArray(data)
                ? data
                : (Array.isArray(data?.recommendations) ? data.recommendations : []);
            setRows(recommendationList.map((item) => ({
                id: item.id,
                teacherId: item.teacherId || item.teacher_id || item.recommended_teacher_id || item.teacher?.id,
                name: item.teacherName || item.name || item.teacher?.user?.name || '未知教师',
                subject: item.subject || item.teacher?.subject,
                experience: item.experience || item.teacher?.experience,
                rating: Number(item.rating || item.matchScore || item.match_score || item.teacher?.rating || 0),
                specialties: item.specialties || item.teacher?.specialties || '',
                matchReason: item.reason || item.matchReason || 'AI智能推荐',
                matchStatus: item.match_status || item.matchStatus,
                canCreateMatch: item.can_create_match ?? item.canCreateMatch
            })));
            setError('');
        } catch (requestError) {
            setRows([]);
            setError(requestError?.response?.data?.message || 'AI 推荐加载失败');
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchRecommendations();
    }, [fetchRecommendations]);

    useDashboardRealtime({
        onRefresh: fetchRecommendations,
        scopes: ['ai', 'matches']
    });

    const handleRequest = async (teacherId) => {
        setRequestingId(teacherId);
        try {
            await matchApi.createStudentMatch({
                teacher_id: teacherId,
                request_message: '来自AI推荐页面的匹配请求'
            });
            message.success('匹配申请已发起');
            await fetchRecommendations();
        } catch (requestError) {
            message.error(requestError?.response?.data?.message || '发起匹配失败');
        } finally {
            setRequestingId(null);
        }
    };

    return (
        <PageScaffold title="AI 推荐教师" subtitle="基于你的学习情况，智能推荐更适合你的教师。" eyebrow={<StatusTag tone="info"><AimOutlined /> AI 推荐</StatusTag>}>
            {error ? <InfoNotice tone="warning" title="AI 推荐暂不可用" description={error} /> : null}

            {rows.length === 0 && !loading ? <EmptyState title="暂无可用推荐教师" description="稍后再来看看，或先手动浏览教师列表。" /> : null}

            <Row gutter={[16, 16]}>
                {rows.map((item) => (
                    <Col xs={24} md={12} xl={8} key={item.id || item.teacherId}>
                        <SurfaceCard hoverable className={styles.card}>
                            <div className={styles.cardBody}>
                                <div className={styles.cardHeader}>
                                    <CardTitle as="span" size="sm">{item.name}</CardTitle>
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
                                {item.matchStatus ? <StatusTag tone={item.matchStatus === 'matched' ? 'success' : 'info'}>{item.matchStatus}</StatusTag> : null}
                                <AppButton
                                    icon={<CheckCircleOutlined />}
                                    block
                                    disabled={!item.canCreateMatch}
                                    loading={requestingId === item.teacherId}
                                    onClick={() => handleRequest(item.teacherId)}
                                >
                                    {item.canCreateMatch ? '立即匹配' : '已存在有效匹配'}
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
