import { Col, Input, Row } from '../../components/common/primitives';
import { useCallback, useEffect, useState } from 'react';
import api from '../../api';
import { AppButton, CardTitle, EmptyState, FilterToolbar, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';
import styles from './StudentTeacherSelectionPage.module.css';

const StudentTeacherSelectionPage = () => {
    const [loading, setLoading] = useState(false);
    const [keyword, setKeyword] = useState('');
    const [teachers, setTeachers] = useState([]);

    const fetchTeachers = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/student/matches/candidates', { params: { keyword } });
            setTeachers((response?.data?.data || []).map((item) => ({
                id: item.id,
                name: item.user?.name || item.name || '未知教师',
                subject: item.subject,
                experience: item.experience,
                rating: item.rating
            })));
        } finally {
            setLoading(false);
        }
    }, [keyword]);

    const requestMatch = async (teacherId) => {
        await api.post('/student/matches/create', {
            teacher_id: teacherId,
            request_message: '希望获得该教师的学习辅导支持'
        });
    };

    useEffect(() => {
        fetchTeachers();
    }, [fetchTeachers]);

    return (
        <PageScaffold title="教师选择" subtitle="浏览可匹配教师，按姓名或学科筛选后发起匹配。">
            <FilterToolbar
                filters={<Input value={keyword} onChange={(e) => setKeyword(e.target.value)} placeholder="按姓名/学科搜索" className={styles.toolbarInput} />}
                actions={<AppButton onClick={fetchTeachers} loading={loading}>搜索</AppButton>}
            />

            {teachers.length === 0 && !loading ? <EmptyState title="暂无教师" description="当前没有可用于匹配的教师记录。" /> : null}

            <Row gutter={[16, 16]}>
                {teachers.map((teacher) => (
                    <Col xs={24} md={12} xl={8} key={teacher.id}>
                        <SurfaceCard hoverable className={styles.card}>
                            <div className={styles.cardBody}>
                                <div className={styles.cardHeader}>
                                    <CardTitle as="span" size="sm">{teacher.name}</CardTitle>
                                    <StatusTag tone="info">{teacher.subject || '综合'}</StatusTag>
                                </div>
                                <div>教学经验：{teacher.experience || '待补充'}</div>
                                <div>评分：<StatusTag tone="success">{teacher.rating || '暂无'}</StatusTag></div>
                                <div>
                                    <AppButton onClick={() => requestMatch(teacher.id)}>发起匹配</AppButton>
                                </div>
                            </div>
                        </SurfaceCard>
                    </Col>
                ))}
            </Row>
        </PageScaffold>
    );
};

export default StudentTeacherSelectionPage;
