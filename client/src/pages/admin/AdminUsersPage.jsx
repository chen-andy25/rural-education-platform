import { Button, Form, Input, Modal, Select, Space } from '../../components/common/primitives';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { buildRoleOptions, getRoleTone } from '../../config/roleUi';
import {
    DataTableShell,
    FilterToolbar,
    PageScaffold,
    StatusTag
} from '../../components/common';

const FILTER_ROLE_OPTIONS = buildRoleOptions(['admin', 'teacher', 'student', 'parent'], { includeAll: true });
const FORM_ROLE_OPTIONS = buildRoleOptions(['admin', 'teacher', 'student', 'parent']);

const STATUS_OPTIONS = [
    { value: '', label: '全部状态' },
    { value: '1', label: '启用' },
    { value: '0', label: '禁用' }
];

const AdminUsersPage = () => {
    const [loading, setLoading] = useState(false);
    const [rows, setRows] = useState([]);
    const [keyword, setKeyword] = useState('');
    const [searchKeyword, setSearchKeyword] = useState('');
    const [role, setRole] = useState('');
    const [status, setStatus] = useState('');
    const [pagination, setPagination] = useState({
        current: 1,
        pageSize: 10,
        total: 0
    });

    const [modalOpen, setModalOpen] = useState(false);
    const [editingRow, setEditingRow] = useState(null);
    const [submitting, setSubmitting] = useState(false);
    const [form] = Form.useForm();

    const modalTitle = useMemo(() => (editingRow ? '编辑用户' : '新增用户'), [editingRow]);
    const applyKeywordSearch = useCallback(() => {
        setSearchKeyword(keyword.trim());
    }, [keyword]);

    const fetchRows = useCallback(
        async ({ page = 1, pageSize = 10 } = {}) => {
            setLoading(true);
            try {
                const response = await api.get('/admin/users', {
                    params: {
                        role: role || undefined,
                        status: status || undefined,
                        keyword: searchKeyword || undefined,
                        page,
                        pageSize
                    }
                });
                const payload = response?.data?.data || {};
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
        [role, searchKeyword, status]
    );

    useEffect(() => {
        fetchRows({ page: 1 });
    }, [fetchRows]);

    const refreshCurrentPage = useCallback(async () => {
        await fetchRows({ page: pagination.current, pageSize: pagination.pageSize });
    }, [fetchRows, pagination]);

    const openCreate = useCallback(() => {
        setEditingRow(null);
        form.resetFields();
        form.setFieldsValue({ role: 'student', is_enabled: 1 });
        setModalOpen(true);
    }, [form]);

    const openEdit = useCallback((row) => {
        setEditingRow(row);
        form.setFieldsValue({
            username: row.username,
            role: row.role,
            name: row.name,
            phone: row.phone,
            email: row.email,
            is_enabled: Number(row.is_enabled) ? 1 : 0
        });
        setModalOpen(true);
    }, [form]);

    const handleSubmit = useCallback(async (values) => {
        setSubmitting(true);
        try {
            if (editingRow) {
                await api.put(`/admin/users/${editingRow.id}`, values);
            } else {
                await api.post('/admin/users', values);
            }
            setModalOpen(false);
            await refreshCurrentPage();
        } finally {
            setSubmitting(false);
        }
    }, [editingRow, refreshCurrentPage]);

    const toggleStatus = useCallback(async (row) => {
        const nextEnabled = Number(row.is_enabled) ? 0 : 1;
        await api.patch(`/admin/users/${row.id}/status`, { is_enabled: nextEnabled });
        await refreshCurrentPage();
    }, [refreshCurrentPage]);

    return (
        <PageScaffold title="用户管理" subtitle="统一管理四类门户账号、基础资料和启停状态。">
            <DataTableShell
                toolbar={(
                    <FilterToolbar
                        filters={(
                            <>
                                <Select style={{ width: 150 }} value={role} onChange={setRole} options={FILTER_ROLE_OPTIONS} />
                                <Select style={{ width: 150 }} value={status} onChange={setStatus} options={STATUS_OPTIONS} />
                                <Input
                                    placeholder="关键词"
                                    style={{ width: 220 }}
                                    value={keyword}
                                    onChange={(e) => setKeyword(e.target.value)}
                                    onPressEnter={applyKeywordSearch}
                                />
                            </>
                        )}
                        actions={(
                            <>
                                <Button type="primary" onClick={applyKeywordSearch}>查询</Button>
                                <Button onClick={openCreate}>新增用户</Button>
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
                        { title: '用户名', dataIndex: 'username' },
                        { title: '姓名', dataIndex: 'name' },
                        {
                            title: '角色',
                            dataIndex: 'role',
                            render: (value) => <StatusTag tone={getRoleTone(value)}>{value}</StatusTag>
                        },
                        { title: '手机号', dataIndex: 'phone' },
                        { title: '邮箱', dataIndex: 'email' },
                        {
                            title: '状态',
                            dataIndex: 'is_enabled',
                            render: (value) => (
                                <StatusTag tone={Number(value) ? 'success' : 'error'}>
                                    {Number(value) ? '启用' : '禁用'}
                                </StatusTag>
                            )
                        },
                        {
                            title: '操作',
                            render: (_, row) => (
                                <Space>
                                    <Button size="small" onClick={() => openEdit(row)}>编辑</Button>
                                    <Button size="small" danger={Number(row.is_enabled)} onClick={() => toggleStatus(row)}>
                                        {Number(row.is_enabled) ? '禁用' : '启用'}
                                    </Button>
                                </Space>
                            )
                        }
                    ]
                }}
            />

            <Modal
                title={modalTitle}
                open={modalOpen}
                onCancel={() => setModalOpen(false)}
                onOk={() => form.submit()}
                confirmLoading={submitting}
                okText="保存"
            >
                <Form form={form} layout="vertical" onFinish={handleSubmit}>
                    <Form.Item name="username" label="用户名" rules={[{ required: true, message: '请输入用户名' }]}>
                        <Input disabled={Boolean(editingRow)} />
                    </Form.Item>
                    {!editingRow && (
                        <Form.Item name="password" label="初始密码">
                            <Input placeholder="默认 123456" />
                        </Form.Item>
                    )}
                    <Form.Item name="role" label="角色" rules={[{ required: true, message: '请选择角色' }]}>
                        <Select options={FORM_ROLE_OPTIONS} />
                    </Form.Item>
                    <Form.Item name="name" label="姓名" rules={[{ required: true, message: '请输入姓名' }]}>
                        <Input />
                    </Form.Item>
                    <Form.Item name="phone" label="手机号">
                        <Input />
                    </Form.Item>
                    <Form.Item name="email" label="邮箱">
                        <Input />
                    </Form.Item>
                    <Form.Item name="is_enabled" label="状态" rules={[{ required: true, message: '请选择状态' }]}>
                        <Select options={[{ label: '启用', value: 1 }, { label: '禁用', value: 0 }]} />
                    </Form.Item>
                </Form>
            </Modal>
        </PageScaffold>
    );
};

export default AdminUsersPage;
