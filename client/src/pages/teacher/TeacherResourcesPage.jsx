import { Button, Form, Input, Modal, Select, Space, Upload, message } from '../../components/common/primitives';
import { ShareAltOutlined, UploadOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { downloadFile } from '../../utils/download';
import {
    DataTableShell,
    FormSection,
    PageScaffold,
    StatusTag
} from '../../components/common';

const MATCH_STATUS_LABELS = {
    pending: '待学生确认',
    pending_parent: '待家长确认',
    matched: '已建立辅导'
};

const getStudentRow = (row) => row?.student || row || {};

const TeacherResourcesPage = () => {
    const [loading, setLoading] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [rows, setRows] = useState([]);
    const [fileList, setFileList] = useState([]);
    const [shareModalOpen, setShareModalOpen] = useState(false);
    const [sharingResource, setSharingResource] = useState(null);
    const [students, setStudents] = useState([]);
    const [selectedStudents, setSelectedStudents] = useState([]);
    const [sharing, setSharing] = useState(false);
    const [form] = Form.useForm();

    const fetchRows = useCallback(async () => {
        setLoading(true);
        try {
            const response = await api.get('/teacher/resources');
            setRows(response?.data?.data || []);
        } finally {
            setLoading(false);
        }
    }, []);

    const fetchStudents = useCallback(async () => {
        try {
            const response = await api.get('/teacher/students');
            setStudents(response?.data?.data || []);
        } catch {
            setStudents([]);
        }
    }, []);

    const onSubmit = useCallback(async (values) => {
        if (fileList.length === 0) return;

        const formData = new FormData();
        formData.append('title', values.title);
        formData.append('type', values.type);
        formData.append('category', values.category || '');
        formData.append('file', fileList[0].originFileObj);

        setSubmitting(true);
        try {
            await api.post('/teacher/resources', formData, {
                headers: { 'Content-Type': 'multipart/form-data' }
            });
            form.resetFields();
            setFileList([]);
            await fetchRows();
        } finally {
            setSubmitting(false);
        }
    }, [fetchRows, fileList, form]);

    const onDelete = useCallback(async (id) => {
        await api.delete(`/teacher/resources/${id}`);
        await fetchRows();
    }, [fetchRows]);

    const handleDownload = useCallback(async (resource) => {
        if (!resource?.id) return;
        try {
            await downloadFile(`/teacher/resources/${resource.id}/download`, resource.title || 'teaching-resource');
        } catch (error) {
            message.error(error?.response?.data?.message || '资源下载失败');
        }
    }, []);

    const handleOpenShare = useCallback((resource) => {
        setSharingResource(resource);
        setSelectedStudents([]);
        setShareModalOpen(true);
    }, []);

    const handleShare = useCallback(async () => {
        if (!sharingResource) return;

        setSharing(true);
        try {
            await api.post(`/resource-shares/resource/${sharingResource.id}`, {
                student_ids: selectedStudents
            });
            setShareModalOpen(false);
        } finally {
            setSharing(false);
        }
    }, [sharingResource, selectedStudents]);

    const handleShareToAll = useCallback(async () => {
        if (!sharingResource) return;

        setSharing(true);
        try {
            await api.post(`/resource-shares/resource/${sharingResource.id}/to-matched`);
            setShareModalOpen(false);
        } finally {
            setSharing(false);
        }
    }, [sharingResource]);

    const studentOptions = useMemo(() =>
        students.map((s) => ({
            value: s.student_id || s.id,
            label: `${s.student_name || getStudentRow(s).user?.name || s.name || '未命名学生'} (${getStudentRow(s).grade || s.grade || '未知年级'}) · ${MATCH_STATUS_LABELS[s.match_status] || '有效关系'}`
        })),
        [students]
    );

    useEffect(() => {
        fetchRows();
        fetchStudents();
    }, [fetchRows, fetchStudents]);

    return (
        <PageScaffold title="教学资源" subtitle="统一上传、管理并分享你的教学资源。">
            <FormSection title="上传资源" subtitle="资源上传成功后即可在列表中管理或分享给学生。">
                <Form form={form} layout="inline" onFinish={onSubmit}>
                    <Form.Item name="title" rules={[{ required: true, message: '请输入标题' }]}>
                        <Input placeholder="标题" />
                    </Form.Item>
                    <Form.Item name="type" rules={[{ required: true, message: '请选择类型' }]}>
                        <Select
                            placeholder="类型"
                            style={{ width: 120 }}
                            options={[
                                { label: '课件', value: '课件' },
                                { label: '教案', value: '教案' },
                                { label: '习题', value: '习题' },
                                { label: '视频', value: '视频' }
                            ]}
                        />
                    </Form.Item>
                    <Form.Item name="category">
                        <Input placeholder="分类(可选)" />
                    </Form.Item>
                    <Upload beforeUpload={() => false} fileList={fileList} onChange={({ fileList: next }) => setFileList(next.slice(-1))} maxCount={1}>
                        <Button icon={<UploadOutlined />}>选择文件</Button>
                    </Upload>
                    <Button type="primary" htmlType="submit" loading={submitting}>上传</Button>
                </Form>
            </FormSection>

            <DataTableShell
                title="资源列表"
                tableProps={{
                    loading,
                    rowKey: 'id',
                    dataSource: rows,
                    columns: [
                        { title: '标题', dataIndex: 'title' },
                        { title: '类型', dataIndex: 'type', render: (v) => <StatusTag tone="info">{v}</StatusTag> },
                        { title: '分类', dataIndex: 'category' },
                        {
                            title: '操作',
                            render: (_, row) => (
                                <Space>
                                    <Button size="small" icon={<ShareAltOutlined />} onClick={() => handleOpenShare(row)}>分享</Button>
                                    <Button size="small" onClick={() => void handleDownload(row)}>下载</Button>
                                    <Button size="small" danger onClick={() => onDelete(row.id)}>删除</Button>
                                </Space>
                            )
                        }
                    ]
                }}
            />

            <Modal title={`分享资源: ${sharingResource?.title}`} open={shareModalOpen} onCancel={() => setShareModalOpen(false)} footer={null} destroyOnClose>
                <div style={{ marginBottom: 16 }}>
                    <Select
                        mode="multiple"
                        placeholder="选择要分享的学生"
                        style={{ width: '100%' }}
                        options={studentOptions}
                        value={selectedStudents}
                        onChange={setSelectedStudents}
                        optionFilterProp="label"
                    />
                </div>
                <Space style={{ width: '100%', justifyContent: 'flex-end' }}>
                    <Button onClick={handleShareToAll} loading={sharing}>分享给所有有效学生</Button>
                    <Button type="primary" onClick={handleShare} loading={sharing} disabled={selectedStudents.length === 0}>分享给选中学生</Button>
                </Space>
            </Modal>
        </PageScaffold>
    );
};

export default TeacherResourcesPage;
