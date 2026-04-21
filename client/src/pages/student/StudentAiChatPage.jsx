import { App, Avatar, Input, List, Space } from '../../components/common/primitives';
import { RobotOutlined, SendOutlined, UserOutlined } from '@ant-design/icons';
import { useMemo, useState } from 'react';
import api from '../../api';
import { useUserStore } from '../../store/userStore';
import { AppButton, EmptyState, SurfaceCard, WorkbenchPanel } from '../../components/common';
import styles from './StudentAiChatPage.module.css';

const { TextArea } = Input;

const AI_RESPONSES = {
    math: '这道题的关键在于先梳理已知条件与未知条件，再选择合适公式逐步求解。',
    english: '建议从词汇、语法和场景表达三个维度拆开学习，效果会更稳定。',
    chinese: '先看题目再读文章，带着问题找重点，阅读理解会更高效。',
    study: '把长期目标拆成可执行的小目标，再配合番茄钟节奏会更容易坚持。',
    default: '这是一个很好的问题，我们可以先把问题拆开，再一步步找到适合你的学习方法。'
};

function getSimulatedResponse(userMessage) {
    const msg = userMessage.toLowerCase();
    let category = 'default';

    if (msg.includes('数学') || msg.includes('分数') || msg.includes('方程') || msg.includes('几何')) {
        category = 'math';
    } else if (msg.includes('英语') || msg.includes('单词') || msg.includes('词汇') || msg.includes('语法')) {
        category = 'english';
    } else if (msg.includes('语文') || msg.includes('作文') || msg.includes('阅读') || msg.includes('古诗')) {
        category = 'chinese';
    } else if (msg.includes('计划') || msg.includes('方法') || msg.includes('效率') || msg.includes('学习')) {
        category = 'study';
    }

    return `${AI_RESPONSES[category]}\n\n提示：当前为模拟响应模式，配置 AI 服务后可以获得更精准的回答。`;
}

const StudentAiChatPage = () => {
    const { message } = App.useApp();
    const [messages, setMessages] = useState([]);
    const [input, setInput] = useState('');
    const [loading, setLoading] = useState(false);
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
                content: data?.reply || data?.content || getSimulatedResponse(userMsg.content),
                timestamp: new Date().toLocaleTimeString(),
                isSimulated: !data?.reply && !data?.content
            };
            setMessages((prev) => [...prev, aiMsg]);
        } catch {
            setMessages((prev) => [
                ...prev,
                {
                    role: 'assistant',
                    content: getSimulatedResponse(userMsg.content),
                    timestamp: new Date().toLocaleTimeString(),
                    isSimulated: true
                }
            ]);
            message.warning('AI 服务暂不可用，已切换到模拟回复模式。');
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
                当 AI 服务不可用时，页面会自动回退到模拟回复模式，保证交互不断档。
            </div>
        </div>
    ), []);

    const main = (
        <div className={styles.chatMain}>
            <div className={styles.chatViewport}>
                {messages.length === 0 ? (
                    <EmptyState title="向 AI 学习助手提问" description="支持数学、英语、语文和学习方法等问题。" icon={<RobotOutlined />} />
                ) : (
                    <List
                        dataSource={messages}
                        renderItem={(item) => {
                            const isMine = item.role === 'user';
                            const assistantAvatarClass = item.isSimulated
                                ? [styles.assistantAvatar, styles.assistantAvatarSimulated].join(' ')
                                : styles.assistantAvatar;

                            return (
                                <div className={[styles.chatRow, isMine && styles.chatRowMine].filter(Boolean).join(' ')}>
                                    <div className={styles.chatStack}>
                                        {!isMine ? <Avatar icon={<RobotOutlined />} className={assistantAvatarClass} /> : null}
                                        <SurfaceCard
                                            variant={isMine ? 'accent' : item.isSimulated ? 'muted' : 'default'}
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
