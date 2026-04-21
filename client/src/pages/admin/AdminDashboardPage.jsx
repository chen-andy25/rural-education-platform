import { useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { DataTableShell, MetricGrid, PageScaffold, StatusTag } from '../../components/common';

const AdminDashboardPage = () => {
    const [dashboard, setDashboard] = useState(null);
    const [users, setUsers] = useState([]);

    useEffect(() => {
        let disposed = false;

        Promise.all([api.get('/admin/dashboard'), api.get('/admin/users')])
            .then(([dashboardResp, usersResp]) => {
                if (disposed) return;
                setDashboard(dashboardResp?.data?.data || null);
                const userRows = usersResp?.data?.data?.list || usersResp?.data?.data || [];
                setUsers(userRows.slice(0, 8));
            })
            .catch(() => {
                if (disposed) return;
            });

        return () => {
            disposed = true;
        };
    }, []);

    const columns = useMemo(() => ([
        { title: '用户名', dataIndex: 'username', key: 'username' },
        { title: '姓名', dataIndex: 'name', key: 'name' },
        {
            title: '角色',
            dataIndex: 'role',
            key: 'role',
            render: (value) => (
                <StatusTag tone={value === 'admin' ? 'neutral' : value === 'teacher' ? 'info' : value === 'student' ? 'success' : 'warning'}>
                    {value}
                </StatusTag>
            )
        }
    ]), []);

    return (
        <PageScaffold title="管理仪表盘" subtitle="按角色查看平台规模，并快速预览最近的用户分布。">
            <MetricGrid
                columns={4}
                items={[
                    { title: '教师数', value: dashboard?.users?.teacher || 0, hint: '系统注册教师总数' },
                    { title: '学生数', value: dashboard?.users?.student || 0, hint: '系统注册学生总数', accent: '#6B7F5E' },
                    { title: '家长数', value: dashboard?.users?.parent || 0, hint: '系统注册家长总数', accent: '#C18C5D' },
                    { title: '匹配数据', value: dashboard?.matches?.matched || 0, hint: `待处理 ${dashboard?.matches?.pending || 0}` }
                ]}
            />

            <DataTableShell
                title="最新用户预览"
                subtitle="帮助管理员快速感知当前平台角色构成。"
                tableProps={{
                    columns,
                    dataSource: users,
                    pagination: false,
                    rowKey: 'id'
                }}
            />
        </PageScaffold>
    );
};

export default AdminDashboardPage;
