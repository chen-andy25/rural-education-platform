import { Input, Segmented, message } from '../../components/common/primitives';
import { DownloadOutlined, FileTextOutlined, PlayCircleOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { downloadFile } from '../../utils/download';
import {
    AppButton,
    DataTableShell,
    FilterToolbar,
    PageScaffold,
    StatusTag
} from '../../components/common';
import styles from './StudentResourcesPage.module.css';

const StudentResourcesPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);
    const [viewMode, setViewMode] = useState('shared');

    const fetchResources = useCallback(async () => {
        setLoading(true);
        try {
            const url = viewMode === 'shared' ? '/resource-shares/my' : '/resources';
            const response = await api.get(url);
            const data = response?.data?.data || [];

            const formatted = data.map((item) => ({
                id: item.id || item.resource?.id || item.resource_id,
                resourceId: item.resource?.id || item.resource_id || item.id,
                title: item.resource_title || item.title || item.resource?.title || '未命名资源',
                category: item.resource_category || item.category || item.resource?.category || '综合',
                type: item.resource_type || item.type || item.resource?.type || '文档',
                teacherName: item.shared_by_name || item.teacher_name || item.resource?.teacher?.user?.name || item.teacher?.user?.name || item.sharedByUser?.name || '未知教师',
                sharedAt: item.shared_at || item.created_at
            }));

            setRows(formatted);
        } finally {
            setLoading(false);
        }
    }, [viewMode]);

    useEffect(() => {
        fetchResources();
    }, [fetchResources]);

    const download = useCallback(async (record) => {
        if (!record.resourceId) return;
        try {
            await downloadFile(`/resources/${record.resourceId}/download`, record.title || 'learning-resource');
        } catch (error) {
            message.error(error?.response?.data?.message || '资源下载失败');
        }
    }, []);

    const getTypeIcon = useCallback((type) => {
        const value = type?.toLowerCase() || '';
        if (value.includes('视频') || value.includes('video') || value.includes('mp4')) {
            return <PlayCircleOutlined className={styles.videoIcon} />;
        }
        return <FileTextOutlined className={styles.docIcon} />;
    }, []);

    const columns = useMemo(() => ([
        {
            title: '标题',
            dataIndex: 'title',
            key: 'title',
            render: (text, record) => (
                <div className={styles.titleCell}>
                    {getTypeIcon(record.type)}
                    <span className={styles.titleText}>{text}</span>
                </div>
            )
        },
        {
            title: '分类',
            dataIndex: 'category',
            key: 'category',
            render: (value) => <StatusTag tone="info">{value || '综合'}</StatusTag>
        },
        {
            title: '类型',
            dataIndex: 'type',
            key: 'type',
            render: (value) => {
                const tone = value === '视频' ? 'error' : value === '习题' ? 'warning' : value === '文档' ? 'success' : 'info';
                return <StatusTag tone={tone}>{value || '文档'}</StatusTag>;
            }
        },
        {
            title: '分享教师',
            dataIndex: 'teacherName',
            key: 'teacherName'
        },
        {
            title: '分享时间',
            dataIndex: 'sharedAt',
            key: 'sharedAt',
            render: (text) => text ? new Date(text).toLocaleDateString() : '-'
        },
        {
            title: '操作',
            key: 'action',
            width: 100,
            render: (_, record) => (
                <AppButton icon={<DownloadOutlined />} onClick={() => void download(record)}>
                    下载
                </AppButton>
            )
        }
    ]), [download, getTypeIcon]);

    return (
        <PageScaffold
            title="学习资源"
            subtitle="统一查看教师分享给你的资源，或切换到全平台资源视图。"
            actions={(
                <Segmented
                    value={viewMode}
                    onChange={setViewMode}
                    options={[
                        { label: '分享给我的', value: 'shared' },
                        { label: '全部资源', value: 'all' }
                    ]}
                />
            )}
        >
            <DataTableShell
                toolbar={<FilterToolbar filters={<Input disabled value={viewMode === 'shared' ? '当前展示分享给我的资源' : '当前展示全部资源'} />} compact />}
                tableProps={{
                    loading,
                    rowKey: 'id',
                    dataSource: rows,
                    columns,
                    locale: { emptyText: viewMode === 'shared' ? '暂无分享给你的资源' : '暂无资源' }
                }}
            />
        </PageScaffold>
    );
};

export default StudentResourcesPage;
