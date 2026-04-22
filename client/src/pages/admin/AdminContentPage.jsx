import { Button, Form, Input, Modal, Popconfirm, Select, Space, Upload, message } from '../../components/common/primitives';
import { UploadOutlined } from '@ant-design/icons';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { downloadFile } from '../../utils/download';
import {
    DataTableShell,
    FilterToolbar,
    PageScaffold,
    StatusTag
} from '../../components/common';

const TYPE_OPTIONS = [
    { label: '全部类型', value: '' },
    { label: '课件', value: '课件' },
    { label: '教案', value: '教案' },
    { label: '习题', value: '习题' },
    { label: '视频', value: '视频' },
    { label: '文档', value: '文档' }
];

const AdminContentPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);
    const [teachers, setTeachers] = useState([]);
    const [keyword, setKeyword] = useState('');
    const [searchKeyword, setSearchKeyword] = useState('');
    const [type, setType] = useState('');
    const [pagination, setPagination] = useState({
        current: 1,
        pageSize: 10,
        total: 0
    });

    const [uploadOpen, setUploadOpen] = useState(false);
    const [editOpen, setEditOpen] = useState(false);
    const [editingRow, setEditingRow] = useState(null);
    const [fileList, setFileList] = useState([]);
    const [submitting, setSubmitting] = useState(false);

    const [uploadForm] = Form.useForm();
    const [editForm] = Form.useForm();

    const teacherOptions = useMemo(
        () => teachers.map((item) => ({ value: item.id, label: `${item.name} (${item.username})` })),
        [teachers]
    );

    const fetchTeachers = useCallback(async () => {
        const response = await api.get('/admin/users', {
            params: { role: 'teacher', status: 1, page: 1, pageSize: 200 }
        });
        setTeachers(response?.data?.data?.list || []);
    }, []);

    const fetchRows = useCallback(
        async ({ page = 1, pageSize = 10 } = {}) => {
            setLoading(true);
            try {
                const response = await api.get('/admin/content/resources', {
                    params: {
                        type: type || undefined,
                        keyword: searchKeyword || undefined,
                        page,
                        pageSize
                    }
                });
                const payload = response?.data?.data || {};
                const list = (payload?.list || []).map((item) => ({
                    ...item,
                    teacher_name: item.teacher_name || item.teacher?.user?.name || '未知教师'
                }));
                const pager = payload?.pagination || { page, pageSize, total: list.length };

                setRows(list);
                setPagination({
                    current: Number(pager.page || page),
                    pageSize: Number(pager.pageSize || pageSize),
                    total: Number(pager.total || 0)
                });
            } finally {
                setLoading(false);
            }
        },
        [searchKeyword, type]
    );

    useEffect(() => {
        fetchTeachers();
    }, [fetchTeachers]);

    useEffect(() => {
        fetchRows({ page: 1 });
    }, [fetchRows]);

    const refreshCurrentPage = useCallback(async () => {
        await fetchRows({ page: pagination.current, pageSize: pagination.pageSize });
    }, [fetchRows, pagination]);

    const remove = useCallback(async (id) => {
        await api.delete(`/admin/content/resources/${id}`);
        await refreshCurrentPage();
    }, [refreshCurrentPage]);

    const submitUpload = useCallback(async (values) => {
        if (!fileList.length || !fileList[0]?.originFileObj) {
            return;
        }

        setSubmitting(true);
        try {
            const formData = new FormData();
            formData.append('teacherId', values.teacherId);
            formData.append('title', values.title);
            formData.append('type', values.type);
            if (values.category) {
                formData.append('category', values.category);
            }
            formData.append('file', fileList[0].originFileObj);

            await api.post('/admin/content/resources', formData, {
                headers: { 'Content-Type': 'multipart/form-data' }
            });
            setUploadOpen(false);
            setFileList([]);
            uploadForm.resetFields();
            await fetchRows({ page: 1 });
        } finally {
            setSubmitting(false);
        }
    }, [fetchRows, fileList, uploadForm]);

    const openEdit = useCallback((row) => {
        setEditingRow(row);
        editForm.setFieldsValue({
            title: row.title,
            type: row.type,
            category: row.category
        });
        setEditOpen(true);
    }, [editForm]);

    const submitEdit = useCallback(async (values) => {
        if (!editingRow) return;
        setSubmitting(true);
        try {
            await api.put(`/admin/content/resources/${editingRow.id}`, values);
            setEditOpen(false);
            setEditingRow(null);
            await refreshCurrentPage();
        } finally {
            setSubmitting(false);
        }
    }, [editingRow, refreshCurrentPage]);

    const download = useCallback(async (row) => {
        try {
            await downloadFile(`/admin/content/resources/${row.id}/download`, row.title || `resource-${row.id}`);
        } catch (error) {
            message.error(error?.response?.data?.message || '资源下载失败');
        }
    }, []);

    return (
        <PageScaffold title="内容管理" subtitle="管理全平台资源，统一上传、编辑、删除和归属教师。">
            <DataTableShell
                toolbar={(
                    <FilterToolbar
                        filters={(
                            <>
                                <Select style={{ width: 150 }} value={type} options={TYPE_OPTIONS} onChange={setType} />
                                <Input
                                    placeholder="按标题/分类搜索"
                                    style={{ width: 240 }}
                                    value={keyword}
                                    onChange={(e) => setKeyword(e.target.value)}
                                    onPressEnter={() => setSearchKeyword(keyword.trim())}
                                />
                            </>
                        )}
                        actions={(
                            <>
                                <Button type="primary" onClick={() => setSearchKeyword(keyword.trim())}>查询</Button>
                                <Button onClick={() => setUploadOpen(true)}>上传资源</Button>
                            </>
                        )}
                    />
                )}
                tableProps={{
                    rowKey: 'id',
                    loading,
                    dataSource: rows,
                    pagination: {
                        current: pagination.current,
                        pageSize: pagination.pageSize,
                        total: pagination.total,
                        showSizeChanger: true
                    },
                    onChange: (pager) => {
                        fetchRows({ page: pager.current, pageSize: pager.pageSize });
                    },
                    columns: [
                        { title: '标题', dataIndex: 'title' },
                        {
                            title: '类型',
                            dataIndex: 'type',
                            render: (value) => <StatusTag tone="info">{value}</StatusTag>
                        },
                        { title: '分类', dataIndex: 'category' },
                        { title: '归属教师', dataIndex: 'teacher_name' },
                        {
                            title: '操作',
                            render: (_, row) => (
                                <Space>
                                    <Button size="small" onClick={() => download(row)}>下载</Button>
                                    <Button size="small" onClick={() => openEdit(row)}>编辑</Button>
                                    <Popconfirm title="确认删除该资源？" onConfirm={() => remove(row.id)}>
                                        <Button size="small" danger>删除</Button>
                                    </Popconfirm>
                                </Space>
                            )
                        }
                    ]
                }}
            />

            <Modal
                title="上传资源"
                open={uploadOpen}
                onCancel={() => setUploadOpen(false)}
                onOk={() => uploadForm.submit()}
                confirmLoading={submitting}
                okText="上传"
            >
                <Form form={uploadForm} layout="vertical" onFinish={submitUpload}>
                    <Form.Item name="teacherId" label="归属教师" rules={[{ required: true, message: '请选择归属教师' }]}>
                        <Select showSearch options={teacherOptions} />
                    </Form.Item>
                    <Form.Item name="title" label="标题" rules={[{ required: true, message: '请输入标题' }]}>
                        <Input />
                    </Form.Item>
                    <Form.Item name="type" label="类型" rules={[{ required: true, message: '请输入类型' }]}>
                        <Input placeholder="例如：课件/教案/习题/视频" />
                    </Form.Item>
                    <Form.Item name="category" label="分类">
                        <Input />
                    </Form.Item>
                    <Form.Item label="文件">
                        <Upload beforeUpload={() => false} fileList={fileList} onChange={({ fileList: next }) => setFileList(next.slice(-1))}>
                            <Button icon={<UploadOutlined />}>选择文件</Button>
                        </Upload>
                    </Form.Item>
                </Form>
            </Modal>

            <Modal
                title="编辑资源信息"
                open={editOpen}
                onCancel={() => {
                    setEditOpen(false);
                    setEditingRow(null);
                }}
                onOk={() => editForm.submit()}
                confirmLoading={submitting}
                okText="保存"
            >
                <Form form={editForm} layout="vertical" onFinish={submitEdit}>
                    <Form.Item name="title" label="标题" rules={[{ required: true, message: '请输入标题' }]}>
                        <Input />
                    </Form.Item>
                    <Form.Item name="type" label="类型" rules={[{ required: true, message: '请输入类型' }]}>
                        <Input />
                    </Form.Item>
                    <Form.Item name="category" label="分类">
                        <Input />
                    </Form.Item>
                </Form>
            </Modal>
        </PageScaffold>
    );
};

export default AdminContentPage;
