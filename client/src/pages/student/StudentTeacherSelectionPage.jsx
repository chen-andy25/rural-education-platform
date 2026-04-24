import { Col, Input, Row, message } from '../../components/common/primitives';
import { useCallback, useEffect, useState } from 'react';
import { matchApi } from '../../api/matchApi';
import { AppButton, CardTitle, EmptyState, FilterToolbar, PageScaffold, StatusTag, SurfaceCard } from '../../components/common';
import styles from './StudentTeacherSelectionPage.module.css';

const StudentTeacherSelectionPage = () => {
    const [loading, setLoading] = useState(false);
    const [keyword, setKeyword] = useState('');
    const [teachers, setTeachers] = useState([]);
    const [requestingId, setRequestingId] = useState(null);

    const fetchTeachers = useCallback(async () => {
        setLoading(true);
        try {
            const rows = await matchApi.getMatchCandidates(keyword);
            setTeachers(rows.map((item) => ({
                id: item.id,
                name: item.user?.name || item.name || '未知教师',
                subject: item.subject,
                experience: item.experience,
                rating: item.rating
            })));
        } catch (requestError) {
            message.error(requestError?.response?.data?.message || '教师列表加载失败');
        } finally {
            setLoading(false);
        }
    }, [keyword]);

    const requestMatch = async (teacherId) => {
        setRequestingId(teacherId);
        try {
            await matchApi.createStudentMatch({
                teacher_id: teacherId,
                request_message: '希望获得该教师的学习辅导支持'
            });
            message.success('匹配申请已发起');
            await fetchTeachers();
        } catch (requestError) {
            message.error(requestError?.response?.data?.message || '发起匹配失败');
        } finally {
            setRequestingId(null);
        }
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
                                    <AppButton loading={requestingId === teacher.id} onClick={() => requestMatch(teacher.id)}>
                                        发起匹配
                                    </AppButton>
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
