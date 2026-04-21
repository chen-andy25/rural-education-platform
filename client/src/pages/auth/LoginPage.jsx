import { useState } from 'react';
import { Form, Input, Radio, Space, message } from '../../components/common/primitives';
import { LockOutlined, UserOutlined } from '@ant-design/icons';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import api from '../../api';
import { AUTH_ROLE_OPTIONS, getRoleLabel } from '../../config/roleUi';
import { AppButton, AuthPanel, InfoNotice, OrganicBadge, SectionDivider } from '../../components/common';
import { useUserStore } from '../../store/userStore';
import styles from './AuthForm.module.css';

const LoginPage = () => {
    const [form] = Form.useForm();
    const navigate = useNavigate();
    const location = useLocation();
    const setAuth = useUserStore((state) => state.setAuth);
    const [loading, setLoading] = useState(false);
    const [loginError, setLoginError] = useState(null);

    const handleSubmit = async (values) => {
        setLoading(true);
        setLoginError(null);
        form.setFieldsValue({ password: '' });

        try {
            const response = await api.post('/auth/login', {
                username: values.username,
                password: values.password
            });

            const payload = response?.data?.data;
            if (!payload) {
                message.error('服务器响应异常，请稍后重试');
                setLoading(false);
                return;
            }

            if (!payload.user) {
                message.error('登录信息不完整，请联系管理员');
                setLoading(false);
                return;
            }

            const actualRole = payload.user.role;
            const selectedRole = values.role;

            if (selectedRole && actualRole !== selectedRole) {
                message.error(
                    `角色验证失败！您选择的是"${getRoleLabel(selectedRole)}"，但该账号是"${getRoleLabel(actualRole)}"账号。\n请重新选择正确的角色后登录。`
                );
                setLoginError(`账号角色不匹配：该账号是${getRoleLabel(actualRole)}，请选择${getRoleLabel(actualRole)}角色`);
                setLoading(false);
                return;
            }

            setAuth({
                user: payload.user,
                accessToken: payload.access_token
            });

            const redirect = location.state?.from || `/${payload.user.role}`;
            navigate(redirect, { replace: true });
            message.success(`欢迎回来，${payload.user.name || payload.user.username}！`);
        } catch (error) {
            handleLoginError(error);
        } finally {
            setLoading(false);
        }
    };

    const handleLoginError = (error) => {
        setLoginError(null);

        if (!error) {
            message.error('网络异常，请检查网络连接');
            return;
        }

        if (!error.response) {
            if (error.message === 'Network Error' || error.code === 'ERR_NETWORK') {
                message.error('无法连接到服务器，请确认后端服务是否启动');
            } else if (error.code === 'ECONNABORTED') {
                message.error('请求超时，请稍后重试');
            } else {
                message.error(`网络错误：${error.message || '未知错误'}`);
            }
            return;
        }

        const status = error.response.status;
        const data = error.response.data;

        switch (status) {
            case 401:
                if (data?.error === 'AUTH_INVALID_CREDENTIALS') {
                    message.error('用户名或密码错误，请重新输入');
                    setLoginError('用户名或密码错误');
                } else if (data?.error === 'AUTH_ACCOUNT_DISABLED') {
                    message.error('该账号已被禁用，请联系管理员');
                    setLoginError('账号已被禁用');
                } else {
                    message.error(data?.message || '认证失败，请检查用户名和密码');
                    setLoginError(data?.message || '认证失败');
                }
                break;
            case 403:
                message.error('没有权限访问，请联系管理员');
                setLoginError('没有权限');
                break;
            case 404:
                message.error('登录接口不存在，请检查服务器配置');
                break;
            case 429:
                message.error('操作太频繁，请稍后再试');
                break;
            case 500:
            case 502:
            case 503:
                message.error('服务器内部错误，请稍后重试');
                break;
            default:
                message.error(data?.message || `登录失败 (${status})`);
        }
    };

    const handleValuesChange = () => {
        if (loginError) {
            setLoginError(null);
        }
    };

    return (
        <AuthPanel
            badge={<OrganicBadge>乡村助学平台</OrganicBadge>}
            title="欢迎回来"
            subtitle="选择角色并登录你的账号"
            notice={loginError ? <InfoNotice tone="error" title="登录未完成" description={loginError} /> : null}
            footer={(
                <>
                    <SectionDivider className={styles.divider}>还没有账号？</SectionDivider>
                    <div className={styles.linkActions}>
                        <Link to="/register">
                            <AppButton variant="ghost" disabled={loading}>注册新账号</AppButton>
                        </Link>
                        <Link to="/forgot-password">
                            <AppButton variant="ghost" disabled={loading}>忘记密码</AppButton>
                        </Link>
                        <Link to="/">
                            <AppButton variant="ghost" disabled={loading}>返回首页</AppButton>
                        </Link>
                    </div>
                </>
            )}
        >
            <div className={styles.helperText}>选择角色并登录你的账号</div>
            <Form
                form={form}
                layout="vertical"
                onFinish={handleSubmit}
                onValuesChange={handleValuesChange}
                size="large"
                initialValues={{ role: undefined, username: '', password: '' }}
            >
                <Form.Item name="username" rules={[{ required: true, message: '请输入用户名' }]}>
                    <Input
                        prefix={<UserOutlined />}
                        placeholder="用户名"
                        disabled={loading}
                        autoComplete="username"
                    />
                </Form.Item>

                <Form.Item name="password" rules={[{ required: true, message: '请输入密码' }]}>
                    <Input.Password
                        prefix={<LockOutlined />}
                        placeholder="密码"
                        disabled={loading}
                        autoComplete="current-password"
                    />
                </Form.Item>

                <Form.Item name="role" rules={[{ required: true, message: '请选择角色' }]}>
                    <Radio.Group
                        optionType="button"
                        buttonStyle="solid"
                        className={styles.roleGroup}
                        disabled={loading}
                    >
                        <Space wrap className={styles.roleOptions}>
                            {AUTH_ROLE_OPTIONS.map((option) => (
                                <Radio.Button key={option.value} value={option.value}>
                                    {option.label}
                                </Radio.Button>
                            ))}
                        </Space>
                    </Radio.Group>
                </Form.Item>

                <AppButton
                    htmlType="submit"
                    block
                    loading={loading}
                    className={styles.submitButton}
                >
                    {loading ? '正在登录...' : '登 录'}
                </AppButton>
            </Form>
        </AuthPanel>
    );
};

export default LoginPage;
