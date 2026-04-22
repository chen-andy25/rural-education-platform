import { Col, Row, message } from '../../components/common/primitives';
import { CheckCircleOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useState } from 'react';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import { AppButton, CardTitle, EmptyState, InfoNotice, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';
import styles from './TeacherAiMatchPage.module.css';

const TeacherAiMatchPage = () => {
    const [rows, setRows] = useState([]);
    const [loading, setLoading] = useState(true);
    const [submittingId, setSubmittingId] = useState(null);
    const [error, setError] = useState('');

    const fetchRows = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/teacher/matches/ai');
            setRows((response?.data?.data || []).map((item) => ({
                id: item.id,
                studentId: item.student_id || item.student?.id,
                studentName: item.student_name || item.student?.user?.name || '未知学生',
                studentUsername: item.student_username || item.student?.user?.username || '-',
                matchScore: Number(item.match_score || item.matchScore || 0),
                reason: item.reason || '暂无推荐理由',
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
        fetchRows();
    }, [fetchRows]);

    useDashboardRealtime({
        onRefresh: fetchRows,
        scopes: ['ai', 'matches']
    });

    const handleCreateMatch = useCallback(async (row) => {
        if (!row?.studentId) return;
        setSubmittingId(row.id);
        try {
            await api.post('/teacher/matches', {
                student_id: row.studentId,
                request_message: '来自 AI 匹配推荐页面的邀请'
            });
            await fetchRows();
        } catch (requestError) {
            message.error(requestError?.response?.data?.message || '发起匹配失败');
        } finally {
            setSubmittingId(null);
        }
    }, [fetchRows]);

    return (
        <PageScaffold title="AI 匹配推荐" subtitle="查看系统推荐的潜在匹配学生，理解推荐分与推荐原因。">
            {error ? <InfoNotice tone="warning" title="AI 推荐暂不可用" description={error} /> : null}
            {rows.length === 0 && !loading ? <EmptyState title="暂无推荐" description="当 AI 生成新推荐后，会在这里集中展示。" /> : null}
            <Row gutter={[16, 16]}>
                {rows.map((item) => (
                    <Col xs={24} md={12} key={item.id}>
                        <SurfaceCard hoverable>
                            <div className={styles.cardBody}>
                                <div className={styles.cardHeader}>
                                    <CardTitle as="span" size="sm">{item.studentName}</CardTitle>
                                    <StatusTag tone="info">{item.studentUsername}</StatusTag>
                                </div>
                                <div>推荐分：{item.matchScore}</div>
                                <div className={styles.reason}>{item.reason}</div>
                                <div className={styles.statusRow}>
                                    {item.matchStatus ? <StatusTag tone={item.matchStatus === 'matched' ? 'success' : 'info'}>{item.matchStatus}</StatusTag> : null}
                                </div>
                                <AppButton
                                    className={styles.actionButton}
                                    icon={<CheckCircleOutlined />}
                                    block
                                    disabled={!item.canCreateMatch}
                                    loading={submittingId === item.id}
                                    onClick={() => handleCreateMatch(item)}
                                >
                                    {item.canCreateMatch ? '发起匹配' : '已存在有效匹配'}
                                </AppButton>
                            </div>
                        </SurfaceCard>
                    </Col>
                ))}
            </Row>
        </PageScaffold>
    );
};

export default TeacherAiMatchPage;
