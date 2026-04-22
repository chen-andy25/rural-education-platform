import { Button, Form, Input, InputNumber, Modal, Popconfirm, Space } from '../../components/common/primitives';
import { useCallback, useEffect, useState } from 'react';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import {
    DataTableShell,
    FilterToolbar,
    PageScaffold,
    StatusTag
} from '../../components/common';

const getStudentRow = (row) => row?.student || row || {};

const ParentChildrenPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);
    const [keyword, setKeyword] = useState('');
    const [pagination, setPagination] = useState({
        current: 1,
        pageSize: 10,
        total: 0
    });

    const [bindOpen, setBindOpen] = useState(false);
    const [editOpen, setEditOpen] = useState(false);
    const [editingRow, setEditingRow] = useState(null);
    const [submitting, setSubmitting] = useState(false);

    const [bindForm] = Form.useForm();
    const [editForm] = Form.useForm();

    const fetchRows = useCallback(
        async ({ page = 1, pageSize = 10 } = {}) => {
            setLoading(true);
            try {
                const response = await api.get('/parent/children', {
                    params: {
                        keyword: keyword || undefined,
                        page,
                        pageSize
                    }
                });

                const payload = response?.data?.data;
                const list = payload?.list || [];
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
        [keyword]
    );

    useEffect(() => {
        fetchRows({ page: 1 });
    }, [fetchRows]);

    const refreshCurrentPage = useCallback(async () => {
        await fetchRows({ page: pagination.current, pageSize: pagination.pageSize });
    }, [fetchRows, pagination]);

    useDashboardRealtime({
        onRefresh: refreshCurrentPage,
        scopes: ['children', 'matches']
    });

    const handleBind = useCallback(async (values) => {
        setSubmitting(true);
        try {
            await api.post('/parent/children/bind', values);
            setBindOpen(false);
            bindForm.resetFields();
            await fetchRows({ page: 1 });
        } finally {
            setSubmitting(false);
        }
    }, [bindForm, fetchRows]);

    const handleEditOpen = useCallback((row) => {
        setEditingRow(row);
        editForm.setFieldsValue({
            age: row.age,
            grade: row.grade,
            school: row.school,
            learning_needs: row.learning_needs,
            psychological_status: row.psychological_status
        });
        setEditOpen(true);
    }, [editForm]);

    const handleEdit = useCallback(async (values) => {
        if (!editingRow) return;
        setSubmitting(true);
        try {
            await api.put(`/parent/children/${editingRow.id}`, values);
            setEditOpen(false);
            setEditingRow(null);
            await refreshCurrentPage();
        } finally {
            setSubmitting(false);
        }
    }, [editingRow, refreshCurrentPage]);

    const handleUnbind = useCallback(async (id) => {
        await api.delete(`/parent/children/${id}`);
        await refreshCurrentPage();
    }, [refreshCurrentPage]);

    return (
        <PageScaffold title="孩子管理" subtitle="查看已绑定孩子信息，并维护学习与心理档案。">
            <DataTableShell
                toolbar={(
                    <FilterToolbar
                        filters={(
                            <Input
                                placeholder="按姓名/用户名/学校搜索"
                                style={{ width: 260 }}
                                value={keyword}
                                onChange={(e) => setKeyword(e.target.value)}
                                onPressEnter={() => fetchRows({ page: 1 })}
                            />
                        )}
                        actions={(
                            <>
                                <Button type="primary" onClick={() => fetchRows({ page: 1 })}>查询</Button>
                                <Button onClick={() => setBindOpen(true)}>绑定孩子</Button>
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
                        { title: '学生用户名', render: (_, row) => getStudentRow(row).user?.username || row.username || '-' },
                        { title: '姓名', render: (_, row) => getStudentRow(row).user?.name || row.name || '-' },
                        { title: '年级', render: (_, row) => getStudentRow(row).grade || row.grade || '-' },
                        { title: '学校', render: (_, row) => getStudentRow(row).school || row.school || '-' },
                        {
                            title: '心理状态',
                            render: (_, row) => {
                                const value = getStudentRow(row).psychological_status || getStudentRow(row).psychologicalStatus || row.psychological_status;
                                return <StatusTag tone={value === '良好' ? 'success' : 'warning'}>{value || '未设置'}</StatusTag>;
                            }
                        },
                        {
                            title: '操作',
                            render: (_, row) => (
                                <Space>
                                    <Button size="small" onClick={() => handleEditOpen(row)}>编辑</Button>
                                    <Popconfirm title="确认解绑该孩子？" onConfirm={() => handleUnbind(row.id)}>
                                        <Button size="small" danger>解绑</Button>
                                    </Popconfirm>
                                </Space>
                            )
                        }
                    ]
                }}
            />

            <Modal title="绑定孩子账号" open={bindOpen} onCancel={() => setBindOpen(false)} onOk={() => bindForm.submit()} confirmLoading={submitting} okText="确认绑定">
                <Form form={bindForm} layout="vertical" onFinish={handleBind}>
                    <Form.Item name="username" label="学生用户名" rules={[{ required: true, message: '请输入学生用户名' }]}>
                        <Input />
                    </Form.Item>
                    <Form.Item name="name" label="学生姓名" rules={[{ required: true, message: '请输入学生姓名' }]}>
                        <Input />
                    </Form.Item>
                </Form>
            </Modal>

            <Modal
                title="编辑孩子档案"
                open={editOpen}
                onCancel={() => {
                    setEditOpen(false);
                    setEditingRow(null);
                }}
                onOk={() => editForm.submit()}
                confirmLoading={submitting}
                okText="保存"
            >
                <Form form={editForm} layout="vertical" onFinish={handleEdit}>
                    <Form.Item name="age" label="年龄">
                        <InputNumber min={1} max={30} style={{ width: '100%' }} />
                    </Form.Item>
                    <Form.Item name="grade" label="年级">
                        <Input />
                    </Form.Item>
                    <Form.Item name="school" label="学校">
                        <Input />
                    </Form.Item>
                    <Form.Item name="learning_needs" label="学习需求">
                        <Input.TextArea rows={3} />
                    </Form.Item>
                    <Form.Item name="psychological_status" label="心理状态">
                        <Input />
                    </Form.Item>
                </Form>
            </Modal>
        </PageScaffold>
    );
};

export default ParentChildrenPage;
