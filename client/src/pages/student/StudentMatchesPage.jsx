import { Button, Input, Modal, Row, Col, Space } from '../../components/common/primitives';
import { CheckOutlined, CloseOutlined, MessageOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useMemo, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import { useUserStore } from '../../store/userStore';
import {
    AppButton,
    CardTitle,
    EmptyState,
    MetricGrid,
    PageScaffold,
    StatusTag,
    SurfaceCard
} from '../../components/common';
import styles from './StudentMatchesPage.module.css';

const { TextArea } = Input;

const StudentMatchesPage = () => {
    const navigate = useNavigate();
    const user = useUserStore((state) => state.user);
    const [rows, setRows] = useState([]);
    const [loading, setLoading] = useState(true);
    const [actionLoading, setActionLoading] = useState(null);
    const [messageModalVisible, setMessageModalVisible] = useState(false);
    const [selectedMatch, setSelectedMatch] = useState(null);
    const [rejectReason, setRejectReason] = useState('');

    const fetchMatches = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/student/matches/list');
            const data = response?.data?.data || [];

            const formatted = data.map((item) => ({
                id: item.id,
                teacherId: item.teacherId || item.teacher_id || item.teacher?.id,
                teacherName: item.teacherName || item.teacher?.user?.name || '未知教师',
                teacherSubject: item.teacherSubject || item.teacher?.subject || '未知科目',
                status: item.status,
                requestMessage: item.requestMessage || item.request_message || '',
                createdAt: item.createdAt || item.created_at,
                studentConfirm: item.studentConfirm ?? item.student_confirm,
                teacherConfirm: item.teacherConfirm ?? item.teacher_confirm,
                canStudentConfirm: item.canStudentConfirm ?? item.can_student_confirm,
                canMessage: item.canMessage ?? item.can_message
            }));

            setRows(formatted);
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        fetchMatches();
    }, []);

    useDashboardRealtime({
        onRefresh: fetchMatches,
        scopes: ['matches']
    });

    const handleConfirm = async (matchId) => {
        setActionLoading(matchId);
        try {
            await api.put(`/student/matches/${matchId}/status`, { approved: true });
            await fetchMatches();
        } finally {
            setActionLoading(null);
        }
    };

    const handleReject = async () => {
        if (!selectedMatch) return;
        setActionLoading(selectedMatch.id);
        try {
            await api.put(`/student/matches/${selectedMatch.id}/status`, { approved: false, reason: rejectReason });
            setMessageModalVisible(false);
            setRejectReason('');
            setSelectedMatch(null);
            await fetchMatches();
        } finally {
            setActionLoading(null);
        }
    };

    const statusConfig = useMemo(() => ({
        pending: { tone: 'warning', label: '待确认' },
        pending_parent: { tone: 'info', label: '待家长确认' },
        matched: { tone: 'success', label: '已匹配' },
        rejected: { tone: 'error', label: '已拒绝' },
        cancelled: { tone: 'neutral', label: '已取消' }
    }), []);

    const matchedCount = rows.filter((item) => item.status === 'matched').length;
    const pendingCount = rows.filter((item) => item.status === 'pending').length;

    return (
        <PageScaffold title="我的匹配" subtitle="查看和管理你的教师匹配状态，确认后即可开始学习辅导。">
            <MetricGrid
                loading={loading}
                columns={3}
                items={[
                    { title: '已匹配', value: matchedCount, hint: '可以直接开始沟通', accent: '#52c41a' },
                    { title: '待确认', value: pendingCount, hint: '请尽快处理邀请', accent: '#C18C5D' },
                    { title: '总计', value: rows.length, hint: '当前匹配记录总数' }
                ]}
            />

            {rows.length === 0 && !loading ? (
                <EmptyState title="暂无匹配记录" description="可以先去教师选择或 AI 推荐页面发起新的匹配请求。" />
            ) : null}

            <Row gutter={[16, 16]}>
                {rows.map((record) => {
                    const config = statusConfig[record.status] || { tone: 'neutral', label: record.status };
                    const isMatched = Boolean(record.canMessage) || record.status === 'matched';
                    const isPending = Boolean(record.canStudentConfirm);

                    return (
                        <Col xs={24} md={12} key={record.id}>
                            <SurfaceCard hoverable className={styles.card}>
                                <div className={styles.cardBody}>
                                    <div className={styles.cardHeader}>
                                        <div>
                                            <CardTitle size="sm">{record.teacherName}</CardTitle>
                                            <div className={styles.subject}>{record.teacherSubject}</div>
                                        </div>
                                        <StatusTag tone={config.tone}>{config.label}</StatusTag>
                                    </div>
                                    {record.requestMessage ? (
                                        <div className={styles.message}>请求消息：{record.requestMessage}</div>
                                    ) : null}
                                    <div className={styles.time}>
                                        申请时间：{record.createdAt ? new Date(record.createdAt).toLocaleString() : '-'}
                                    </div>
                                    <div className={styles.actions}>
                                        {isMatched ? (
                                            <AppButton icon={<MessageOutlined />} onClick={() => navigate('/student/chat')}>
                                                发消息
                                            </AppButton>
                                        ) : null}
                                        {isPending ? (
                                            <Space size={8} wrap>
                                                <AppButton
                                                    icon={<CheckOutlined />}
                                                    loading={actionLoading === record.id}
                                                    disabled={user?.role !== 'student'}
                                                    onClick={() => handleConfirm(record.id)}
                                                >
                                                    确认
                                                </AppButton>
                                                <Button
                                                    danger
                                                    icon={<CloseOutlined />}
                                                    loading={actionLoading === record.id}
                                                    onClick={() => {
                                                        setSelectedMatch(record);
                                                        setMessageModalVisible(true);
                                                    }}
                                                >
                                                    拒绝
                                                </Button>
                                            </Space>
                                        ) : null}
                                    </div>
                                </div>
                            </SurfaceCard>
                        </Col>
                    );
                })}
            </Row>

            <Modal
                title="拒绝匹配请求"
                open={messageModalVisible}
                onCancel={() => {
                    setMessageModalVisible(false);
                    setRejectReason('');
                    setSelectedMatch(null);
                }}
                onOk={handleReject}
                okText="确认拒绝"
                okButtonProps={{ danger: true, loading: actionLoading !== null }}
            >
                <TextArea rows={3} placeholder="请输入拒绝理由（可选）" value={rejectReason} onChange={(e) => setRejectReason(e.target.value)} />
            </Modal>
        </PageScaffold>
    );
};

export default StudentMatchesPage;
