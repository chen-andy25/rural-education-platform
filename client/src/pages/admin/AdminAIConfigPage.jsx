import { Button, Form, Input, Select, Space, message } from '../../components/common/primitives';
import { useCallback, useEffect, useMemo, useState } from 'react';
import api from '../../api';
import { useDashboardRealtime } from '../../hooks';
import {
    DataTableShell,
    FormSection,
    InfoNotice,
    MetricGrid,
    PageScaffold
} from '../../components/common';

const ENABLE_OPTIONS = [
    { label: '启用', value: true },
    { label: '停用', value: false }
];

const AdminAIConfigPage = () => {
    const [form] = Form.useForm();
    const [rows, setRows] = useState([]);
    const [config, setConfig] = useState(null);
    const [apiKeyInput, setApiKeyInput] = useState('');
    const [tableLoading, setTableLoading] = useState(false);
    const [configLoading, setConfigLoading] = useState(false);
    const [submitting, setSubmitting] = useState(false);
    const [recommendationError, setRecommendationError] = useState('');

    const fetchConfig = useCallback(async () => {
        setConfigLoading(true);
        try {
            const response = await api.get('/admin/ai/config');
            const nextConfig = response?.data?.data || {};
            setConfig(nextConfig);
            form.setFieldsValue({
                enabled: Boolean(nextConfig.enabled),
                api_url: nextConfig.api_url || '',
                model: nextConfig.model || ''
            });
        } catch (error) {
            message.error(error?.response?.data?.message || 'AI 配置加载失败');
        } finally {
            setConfigLoading(false);
        }
    }, [form]);

    const fetchRecommendations = useCallback(async () => {
        setTableLoading(true);
        try {
            const response = await api.get('/admin/ai/recommendations');
            setRows((response?.data?.data || []).map((item) => ({
                id: item.id,
                student_name: item.student_name || item.student?.user?.name || '未知学生',
                teacher_name: item.teacher_name || item.teacher?.user?.name || '未知教师',
                match_score: Number(item.match_score || item.matchScore || 0),
                reason: item.reason || '暂无推荐原因'
            })));
            setRecommendationError('');
        } catch (error) {
            setRows([]);
            setRecommendationError(error?.response?.data?.message || 'AI 推荐加载失败');
        } finally {
            setTableLoading(false);
        }
    }, []);

    const refreshPage = useCallback(
        () => Promise.all([fetchConfig(), fetchRecommendations()]),
        [fetchConfig, fetchRecommendations]
    );

    useEffect(() => {
        refreshPage();
    }, [refreshPage]);

    useDashboardRealtime({
        onRefresh: refreshPage,
        scopes: ['ai']
    });

    const onSubmit = useCallback(async (values) => {
        const trimmedApiKey = apiKeyInput.trim();
        if (values.enabled && !config?.has_api_key && !trimmedApiKey) {
            message.error('启用 AI 前请先输入有效 API Key');
            return;
        }

        const payload = {
            ...values,
            api_key: trimmedApiKey
        };
        setSubmitting(true);
        try {
            await api.put('/admin/ai/config', payload);
            message.success('AI 配置已更新');
            setApiKeyInput('');
            await fetchConfig();
        } catch (error) {
            message.error(error?.response?.data?.message || 'AI 配置更新失败');
        } finally {
            setSubmitting(false);
        }
    }, [apiKeyInput, config?.has_api_key, fetchConfig]);

    const averageScore = useMemo(
        () => rows.length ? rows.reduce((sum, item) => sum + Number(item.match_score || 0), 0) / rows.length : 0,
        [rows]
    );

    return (
        <PageScaffold title="AI 配置与推荐" subtitle="上半区维护运行配置，下半区监控推荐结果与匹配分布。">
            <MetricGrid
                columns={3}
                items={[
                    { title: 'AI 状态', value: config?.enabled ? '已启用' : '已停用', hint: config?.model || '未设置模型' },
                    { title: '推荐记录数', value: rows.length, hint: '当前已生成的匹配推荐' },
                    { title: '平均匹配分', value: averageScore.toFixed(2), hint: '基于现有推荐结果计算' }
                ]}
            />

            {config?.enabled && !config?.has_api_key ? (
                <InfoNotice tone="warning" title="AI 已启用但还未配置密钥" description="保存新的 API Key 后，网页配置会立即覆盖本地回退值。" />
            ) : null}
            {recommendationError ? <InfoNotice tone="warning" title="推荐监控暂不可用" description={recommendationError} /> : null}

            <FormSection
                title="运行配置"
                subtitle={config?.has_api_key ? `当前已配置密钥：${config.api_key_masked}` : '当前尚未配置 API Key'}
            >
                <Form form={form} layout="vertical" onFinish={onSubmit}>
                    <Form.Item name="enabled" label="AI 开关" rules={[{ required: true, message: '请选择 AI 开关状态' }]}>
                        <Select options={ENABLE_OPTIONS} loading={configLoading} />
                    </Form.Item>
                    <Form.Item name="api_url" label="API 地址" rules={[{ required: true, message: '请输入 API 地址' }]}>
                        <Input placeholder="https://dashscope.aliyuncs.com/compatible-mode/v1" />
                    </Form.Item>
                    <Form.Item name="model" label="模型名称" rules={[{ required: true, message: '请输入模型名称' }]}>
                        <Input placeholder="例如：qwen-plus" />
                    </Form.Item>
                    <Form.Item
                        label="API Key"
                        extra={config?.has_api_key ? '留空则保留当前密钥' : '首次配置时请输入可用密钥'}
                    >
                        <Input.Password
                            value={apiKeyInput}
                            onChange={(event) => setApiKeyInput(event.target.value)}
                            placeholder={config?.has_api_key ? '留空则保留现有密钥' : '输入新的 API Key'}
                        />
                    </Form.Item>
                    <Space>
                        <Button type="primary" htmlType="submit" loading={submitting}>保存配置</Button>
                        <Button onClick={refreshPage} loading={configLoading || tableLoading}>刷新页面</Button>
                    </Space>
                </Form>
            </FormSection>

            <DataTableShell
                tableProps={{
                    rowKey: 'id',
                    loading: tableLoading,
                    dataSource: rows,
                    columns: [
                        { title: '学生', dataIndex: 'student_name' },
                        { title: '教师', dataIndex: 'teacher_name' },
                        { title: '匹配分', dataIndex: 'match_score' },
                        { title: '推荐原因', dataIndex: 'reason' }
                    ],
                    locale: { emptyText: '暂无 AI 推荐监控数据' }
                }}
            />
        </PageScaffold>
    );
};

export default AdminAIConfigPage;
