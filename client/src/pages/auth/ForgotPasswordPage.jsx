import { Form, Input, message } from '../../components/common/primitives';
import { MailOutlined } from '@ant-design/icons';
import { Link } from 'react-router-dom';
import { AppButton, AuthPanel, OrganicBadge } from '../../components/common';
import styles from './ForgotPasswordPage.module.css';

const ForgotPasswordPage = () => {
    const [form] = Form.useForm();

    const handleSubmit = async () => {
        message.info('密码重置功能将在后续版本开放，请联系管理员协助处理。');
        form.resetFields();
    };

    return (
        <AuthPanel
            badge={<OrganicBadge>账号找回</OrganicBadge>}
            title="忘记密码"
            subtitle="输入注册邮箱，我们会在后续版本开放重置流程。当前可先联系管理员协助修改密码。"
            footer={(
                <div className={styles.footer}>
                    <Link to="/login">
                        <AppButton variant="ghost">返回登录</AppButton>
                    </Link>
                    <Link to="/">
                        <AppButton variant="ghost">返回首页</AppButton>
                    </Link>
                </div>
            )}
        >
            <Form form={form} layout="vertical" onFinish={handleSubmit}>
                <Form.Item
                    name="email"
                    label="邮箱"
                    rules={[
                        { required: true, message: '请输入邮箱' },
                        { type: 'email', message: '请输入有效邮箱地址' }
                    ]}
                >
                    <Input prefix={<MailOutlined />} placeholder="请输入注册邮箱" />
                </Form.Item>
                <AppButton htmlType="submit" block>提交</AppButton>
            </Form>
        </AuthPanel>
    );
};

export default ForgotPasswordPage;
