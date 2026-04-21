import { Button, Form, Input, Space } from '../../components/common/primitives';
import { useCallback, useEffect } from 'react';
import api from '../../api';
import { FormSection, PageScaffold } from '../../components/common';

const AdminSettingsPage = () => {
    const [form] = Form.useForm();

    const fetchSettings = useCallback(async () => {
        const response = await api.get('/admin/settings');
        form.setFieldsValue(response?.data?.data || {});
    }, [form]);

    const onSubmit = useCallback(async (values) => {
        await api.put('/admin/settings', values);
        await fetchSettings();
    }, [fetchSettings]);

    useEffect(() => {
        fetchSettings();
    }, [fetchSettings]);

    return (
        <PageScaffold title="系统设置" subtitle="维护平台名称与基础 AI 参数，保持全站配置一致。">
            <FormSection title="基础配置" subtitle="修改后会立即刷新表单内容。">
                <Form form={form} layout="vertical" onFinish={onSubmit}>
                    <Form.Item name="platform_name" label="平台名称">
                        <Input />
                    </Form.Item>
                    <Form.Item name="ai_recommendation_threshold" label="AI 推荐阈值">
                        <Input />
                    </Form.Item>
                    <Space>
                        <Button type="primary" htmlType="submit">保存</Button>
                        <Button onClick={fetchSettings}>刷新</Button>
                    </Space>
                </Form>
            </FormSection>
        </PageScaffold>
    );
};

export default AdminSettingsPage;
