import { useState } from 'react';
import { Form, Input, Radio, Space, message } from '../../components/common/primitives';
import { LockOutlined, MailOutlined, PhoneOutlined, UserOutlined } from '@ant-design/icons';
import { Link, useNavigate } from 'react-router-dom';
import api from '../../api';
import { AUTH_ROLE_OPTIONS } from '../../config/roleUi';
import { AppButton, AuthPanel, OrganicBadge, SectionDivider } from '../../components/common';
import styles from './AuthForm.module.css';

const RegisterPage = () => {
    const navigate = useNavigate();
    const [loading, setLoading] = useState(false);

    const handleSubmit = async (values) => {
        if (values.password !== values.confirmPassword) {
            message.error('两次密码输入不一致');
            return;
        }

        if (values.password && values.password.length < 6) {
            message.warning('密码长度至少为6位');
            return;
        }

        setLoading(true);
        try {
            const response = await api.post('/auth/register', {
                username: values.username,
                password: values.password,
                role: values.role,
                name: values.name,
                phone: values.phone || '',
                email: values.email || ''
            });

            if (response?.status === 201) {
                message.success('注册成功！即将跳转到登录页面...');
                setTimeout(() => navigate('/login'), 1500);
            } else {
                message.success('注册成功，请登录');
                navigate('/login');
            }
        } catch (error) {
            handleRegisterError(error);
        } finally {
            setLoading(false);
        }
    };

    const handleRegisterError = (error) => {
        if (!error?.response) {
            message.error('网络异常，请检查网络连接');
            return;
        }

        const status = error.response.status;
        const data = error.response.data;

        switch (status) {
            case 400:
                if (data?.error === 'VALIDATION_ERROR') {
                    const fields = Object.values(data?.message || {}).join('、');
                    message.error(`输入验证失败：${fields}`);
                } else {
                    message.error(data?.message || '请求参数有误，请检查输入');
                }
                break;
            case 409:
                message.error('该用户名已被注册，请更换用户名');
                break;
            case 500:
                message.error('服务器内部错误，请稍后重试');
                break;
            default:
                message.error(data?.message || `注册失败 (${status})`);
        }
    };

    return (
        <AuthPanel
            badge={<OrganicBadge>创建你的平台账号</OrganicBadge>}
            title="创建账号"
            subtitle="填写基础信息完成注册"
            footer={(
                <>
                    <SectionDivider className={styles.divider}>已有账号？</SectionDivider>
                    <div className={styles.linkActions}>
                        <Link to="/login">
                            <AppButton variant="ghost" disabled={loading}>去登录</AppButton>
                        </Link>
                    </div>
                </>
            )}
        >
            <div className={styles.helperText}>填写基础信息完成注册</div>
            <Form layout="vertical" onFinish={handleSubmit} size="large">
                <Form.Item name="name" rules={[{ required: true, message: '请输入姓名' }]}>
                    <Input prefix={<UserOutlined />} placeholder="姓名" disabled={loading} />
                </Form.Item>

                <Form.Item
                    name="username"
                    rules={[
                        { required: true, message: '请输入用户名' },
                        { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '用户名需为4-20位字母、数字或下划线' }
                    ]}
                >
                    <Input prefix={<UserOutlined />} placeholder="用户名（4-20位字母数字）" disabled={loading} />
                </Form.Item>

                <Form.Item name="role" rules={[{ required: true, message: '请选择角色' }]}>
                    <Radio.Group
                        disabled={loading}
                        className={styles.roleGroup}
                        optionType="button"
                        buttonStyle="solid"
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

                <Form.Item name="phone">
                    <Input prefix={<PhoneOutlined />} placeholder="手机号（可选）" disabled={loading} />
                </Form.Item>

                <Form.Item name="email">
                    <Input prefix={<MailOutlined />} placeholder="邮箱（可选）" disabled={loading} />
                </Form.Item>

                <Form.Item
                    name="password"
                    rules={[
                        { required: true, message: '请输入密码' },
                        { min: 6, message: '密码长度至少6位' }
                    ]}
                >
                    <Input.Password prefix={<LockOutlined />} placeholder="密码（至少6位）" disabled={loading} />
                </Form.Item>

                <Form.Item
                    name="confirmPassword"
                    rules={[
                        { required: true, message: '请再次输入密码' },
                        ({ getFieldValue }) => ({
                            validator(_, value) {
                                if (!value || getFieldValue('password') === value) {
                                    return Promise.resolve();
                                }
                                return Promise.reject(new Error('两次密码输入不一致'));
                            }
                        })
                    ]}
                >
                    <Input.Password prefix={<LockOutlined />} placeholder="确认密码" disabled={loading} />
                </Form.Item>

                <AppButton
                    htmlType="submit"
                    block
                    loading={loading}
                    className={styles.submitButton}
                >
                    {loading ? '正在注册...' : '注 册'}
                </AppButton>
            </Form>
        </AuthPanel>
    );
};

export default RegisterPage;
