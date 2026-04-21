import { Col, Row } from '../../components/common/primitives';
import { useEffect, useState } from 'react';
import api from '../../api';
import { EmptyState, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';
import styles from './TeacherAiMatchPage.module.css';

const TeacherAiMatchPage = () => {
    const [rows, setRows] = useState([]);

    useEffect(() => {
        let disposed = false;

        api.get('/teacher/matches/ai')
            .then((response) => {
                if (disposed) return;
                setRows((response?.data?.data || []).map((item) => ({
                    id: item.id,
                    studentName: item.student_name || item.student?.user?.name || '未知学生',
                    studentUsername: item.student_username || item.student?.user?.username || '-',
                    matchScore: item.match_score || item.matchScore || 0,
                    reason: item.reason || '暂无推荐理由'
                })));
            })
            .catch(() => {
                if (disposed) return;
            });

        return () => {
            disposed = true;
        };
    }, []);

    return (
        <PageScaffold title="AI 匹配推荐" subtitle="查看系统推荐的潜在匹配学生，理解推荐分与推荐原因。">
            {rows.length === 0 ? <EmptyState title="暂无推荐" description="当 AI 生成新推荐后，会在这里集中展示。" /> : null}
            <Row gutter={[16, 16]}>
                {rows.map((item) => (
                    <Col xs={24} md={12} key={item.id}>
                        <SurfaceCard hoverable>
                            <div className={styles.cardBody}>
                                <div className={styles.cardHeader}>
                                    <span className={styles.studentName}>{item.studentName}</span>
                                    <StatusTag tone="info">{item.studentUsername}</StatusTag>
                                </div>
                                <div>推荐分：{item.matchScore}</div>
                                <div className={styles.reason}>{item.reason}</div>
                            </div>
                        </SurfaceCard>
                    </Col>
                ))}
            </Row>
        </PageScaffold>
    );
};

export default TeacherAiMatchPage;
