import { App, Avatar, Input, List, Space } from '../../components/common/primitives';
import { RobotOutlined, SendOutlined, UserOutlined } from '@ant-design/icons';
import { useMemo, useState } from 'react';
import api from '../../api';
import { useUserStore } from '../../store/userStore';
import { AppButton, EmptyState, InfoNotice, SurfaceCard, WorkbenchPanel } from '../../components/common';
import styles from './StudentAiChatPage.module.css';

const { TextArea } = Input;

const StudentAiChatPage = () => {
    const { message } = App.useApp();
    const [messages, setMessages] = useState([]);
    const [input, setInput] = useState('');
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState('');
    const user = useUserStore((state) => state.user);

    const sendMessage = async () => {
        if (!input.trim()) return;

        const userMsg = { role: 'user', content: input.trim(), timestamp: new Date().toLocaleTimeString() };
        setMessages((prev) => [...prev, userMsg]);
        setInput('');
        setLoading(true);

        try {
            const response = await api.post('/ai/chat', { message: userMsg.content, role: user?.role || 'student' });
            const data = response?.data?.data;
            const aiMsg = {
                role: 'assistant',
                content: data?.reply || data?.content || '',
                timestamp: new Date().toLocaleTimeString()
            };
            if (!aiMsg.content) {
                throw new Error('empty reply');
            }
            setMessages((prev) => [...prev, aiMsg]);
            setError('');
        } catch (requestError) {
            const errorText = requestError?.response?.data?.message || 'AI 服务暂不可用，请检查本地配置后重试。';
            setError(errorText);
            message.warning(errorText);
        } finally {
            setLoading(false);
        }
    };

    const aside = useMemo(() => (
        <div className={styles.aside}>
            <div className={styles.asideTitle}>可提问方向</div>
            <ul className={styles.asideList}>
                <li>数学解题思路</li>
                <li>英语词汇与语法</li>
                <li>语文阅读与写作</li>
                <li>学习计划与效率提升</li>
            </ul>
            <div className={styles.asideHint}>
                AI 助手会直接调用后端真实模型接口，不再使用本地模拟回复。
            </div>
        </div>
    ), []);

    const main = (
        <div className={styles.chatMain}>
            {error ? <InfoNotice tone="warning" title="AI 助手暂不可用" description={error} /> : null}
            <div className={styles.chatViewport}>
                {messages.length === 0 ? (
                    <EmptyState title="向 AI 学习助手提问" description="支持数学、英语、语文和学习方法等问题。" icon={<RobotOutlined />} />
                ) : (
                    <List
                        dataSource={messages}
                        renderItem={(item) => {
                            const isMine = item.role === 'user';

                            return (
                                <div className={[styles.chatRow, isMine && styles.chatRowMine].filter(Boolean).join(' ')}>
                                    <div className={styles.chatStack}>
                                        {!isMine ? <Avatar icon={<RobotOutlined />} className={styles.assistantAvatar} /> : null}
                                        <SurfaceCard
                                            variant={isMine ? 'accent' : 'default'}
                                            padded
                                            className={styles.messageCard}
                                        >
                                            <p className={styles.messageBody}>{item.content}</p>
                                            <small className={styles.messageTime}>{item.timestamp}</small>
                                        </SurfaceCard>
                                        {isMine ? <Avatar icon={<UserOutlined />} className={styles.userAvatar} /> : null}
                                    </div>
                                </div>
                            );
                        }}
                    />
                )}
            </div>
            <Space.Compact className={styles.composer}>
                <TextArea
                    value={input}
                    onChange={(e) => setInput(e.target.value)}
                    placeholder="输入你的问题..."
                    autoSize={{ minRows: 1, maxRows: 3 }}
                    onPressEnter={(e) => {
                        if (!e.shiftKey && !loading) {
                            e.preventDefault();
                            sendMessage();
                        }
                    }}
                    disabled={loading}
                />
                <AppButton icon={<SendOutlined />} onClick={sendMessage} loading={loading} disabled={!input.trim()}>
                    发送
                </AppButton>
            </Space.Compact>
        </div>
    );

    return (
        <WorkbenchPanel
            title="AI 学习助手"
            subtitle="提出学习问题，获取建议、解释和启发。"
            mainTitle="对话区"
            asideTitle="提问灵感"
            main={main}
            aside={aside}
        />
    );
};

export default StudentAiChatPage;
