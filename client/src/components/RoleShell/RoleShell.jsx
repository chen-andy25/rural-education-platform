import { createElement, useCallback, useState } from 'react';
import { Avatar, Button, Dropdown, Layout, Menu, Space, Typography } from 'antd';
import { LogoutOutlined, MenuFoldOutlined, MenuUnfoldOutlined, UserOutlined } from '@ant-design/icons';
import { Outlet, useLocation, useNavigate } from 'react-router-dom';
import api, { authApi } from '../../api';
import AppThemeProvider from '../theme/AppThemeProvider';
import { roleNavigationMap } from '../../config/roleNavigation';
import { roleThemeMap } from '../../config/roleTheme';
import { useUserStore } from '../../store/userStore';
import styles from './RoleShell.module.css';

const { Header, Sider, Content } = Layout;
const { Text } = Typography;

const RoleShell = ({ role }) => {
    const location = useLocation();
    const navigate = useNavigate();
    const [collapsed, setCollapsed] = useState(false);
    const [isMobile, setIsMobile] = useState(false);
    const user = useUserStore((state) => state.user);
    const clearAuth = useUserStore((state) => state.clearAuth);

    const navigation = roleNavigationMap[role] || [];
    const theme = roleThemeMap[role];
    const shellVars = {
        '--app-accent': theme?.accent || theme?.primary,
        '--app-accent-soft': theme?.accentSoft || theme?.light,
        '--app-accent-contrast': theme?.accentContrast || '#FFFFFF'
    };
    const selected = [...navigation]
        .sort((a, b) => b.path.length - a.path.length)
        .find((item) => location.pathname === item.path || location.pathname.startsWith(`${item.path}/`))
        || navigation[0];

    const handleMenuClick = useCallback(({ key }) => {
        navigate(key);

        if (isMobile) {
            setCollapsed(true);
        }
    }, [isMobile, navigate]);

    const handleLogout = useCallback(async () => {
        try {
            await authApi.post('/auth/logout');
        } catch {
            // Ignore network errors; always clear local session.
        } finally {
            clearAuth();
            navigate('/login');
        }
    }, [clearAuth, navigate]);

    const handleToggleCollapse = useCallback(() => {
        setCollapsed((prev) => !prev);
    }, []);

    const handleBreakpoint = useCallback((broken) => {
        setIsMobile(broken);
        setCollapsed(broken);
    }, []);

    const userMenuItems = [
        {
            key: 'logout',
            icon: <LogoutOutlined />,
            label: '退出登录',
            danger: true,
            onClick: handleLogout
        }
    ];

    return (
        <AppThemeProvider
            accent={theme?.accent || theme?.primary}
            accentSoft={theme?.accentSoft || theme?.light}
            accentContrast={theme?.accentContrast || '#FFFFFF'}
        >
            <>
                {isMobile && !collapsed ? (
                    <button
                        type="button"
                        className={styles.backdrop}
                        aria-label="关闭侧边导航"
                        onClick={handleToggleCollapse}
                    />
                ) : null}
                <Layout className={styles.shell} style={shellVars}>
                    <Sider
                        width={240}
                        collapsedWidth={isMobile ? 0 : 72}
                        collapsed={collapsed}
                        trigger={null}
                        breakpoint="lg"
                        onBreakpoint={handleBreakpoint}
                        className={styles.sider}
                        style={{
                            background: theme?.accent || theme?.primary,
                            '--role-primary': theme?.accent || theme?.primary
                        }}
                    >
                        <div className={styles.brand}>
                            {!collapsed && (
                                <>
                                    <span className={styles.brandIcon}>{theme?.icon}</span>
                                    <span className={styles.brandTitle}>{theme?.name}</span>
                                </>
                            )}
                            {collapsed && <span className={styles.brandIcon}>{theme?.icon}</span>}
                        </div>

                        <Menu
                            mode="inline"
                            selectedKeys={[selected?.path || navigation[0]?.path]}
                            className={styles.menu}
                            items={navigation.map((item) => ({
                                key: item.path,
                                label: item.label,
                                icon: item.icon ? createElement(item.icon) : null
                            }))}
                            onClick={handleMenuClick}
                        />

                        {!isMobile && (
                            <div className={styles.siderFooter}>
                                <Button
                                    type="text"
                                    className={styles.collapseBtn}
                                    icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
                                    onClick={handleToggleCollapse}
                                    aria-label={collapsed ? '展开导航' : '收起导航'}
                                />
                            </div>
                        )}
                    </Sider>

                    <Layout className={styles.mainLayout}>
                        <Header className={styles.header}>
                            <div className={styles.headerStart}>
                                <Button
                                    type="text"
                                    className={styles.menuTrigger}
                                    icon={collapsed ? <MenuUnfoldOutlined /> : <MenuFoldOutlined />}
                                    onClick={handleToggleCollapse}
                                    aria-label={collapsed ? '展开导航' : '收起导航'}
                                />
                                <Text className={styles.headerTitle}>乡村助学平台</Text>
                            </div>
                            <Space size={12} align="center">
                                <Text className={styles.userName}>
                                    {user?.name || user?.username || '用户'}
                                </Text>
                                <Dropdown menu={{ items: userMenuItems }} placement="bottomRight" trigger={['click']}>
                                    <Avatar
                                        className={styles.avatar}
                                        style={{ background: theme?.accent || theme?.primary }}
                                        icon={<UserOutlined />}
                                    >
                                        {(user?.name || '用').slice(0, 1)}
                                    </Avatar>
                                </Dropdown>
                            </Space>
                        </Header>

                        <Content className={styles.content} id="main-content">
                            <Outlet />
                        </Content>
                    </Layout>
                </Layout>
            </>
        </AppThemeProvider>
    );
};

export default RoleShell;
