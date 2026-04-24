import { Col, Row, Space, Typography } from '../../components/common/primitives';
import { Link } from 'react-router-dom';
import {
    TeamOutlined,
    ReadOutlined,
    HeartOutlined,
    RobotOutlined,
    SafetyOutlined,
    GlobalOutlined
} from '@ant-design/icons';
import {
    AppButton,
    CardTitle,
    HeroSection,
    OrganicBadge,
    PageScaffold,
    SurfaceCard
} from '../../components/common';
import { roleThemeMap } from '../../config/roleTheme';
import styles from './HomePage.module.css';

const { Text } = Typography;

const features = [
    {
        Icon: TeamOutlined,
        tone: 'Moss',
        title: '师生智能匹配',
        desc: '基于多维度数据的AI算法，精准连接学生与最适合的教师资源。'
    },
    {
        Icon: ReadOutlined,
        tone: 'Forest',
        title: '丰富学习资源',
        desc: '课件、教案、习题、视频多种类型资源，支持在线查看与下载。'
    },
    {
        Icon: HeartOutlined,
        tone: 'Terracotta',
        title: '心理健康支持',
        desc: '定期心理评估与追踪，教师、家长多方协同关注学生心理状态。'
    },
    {
        Icon: RobotOutlined,
        tone: 'Amber',
        title: 'AI 智能推荐',
        desc: '智能分析学生需求，自动推荐最匹配的教师、资源与学习路径。'
    },
    {
        Icon: SafetyOutlined,
        tone: 'Stone',
        title: '多角色协同',
        desc: '学生、教师、家长、管理员四大角色各司其职，信息透明可追溯。'
    },
    {
        Icon: GlobalOutlined,
        tone: 'Leaf',
        title: '实时消息通讯',
        desc: '内置聊天系统支持师生、家校即时沟通，不遗漏任何重要信息。'
    }
];

const roleDescriptions = {
    student: '浏览教师、发起匹配、获取学习资源与心理支持',
    teacher: '管理学生、上传资源、心理辅导与AI辅助匹配',
    parent: '查看孩子学习报告、心理状态，确认匹配请求',
    admin: '总览平台数据、管理用户与内容、配置AI参数'
};

const HomePage = () => {
    const roles = Object.entries(roleThemeMap);

    return (
        <div className={styles.page}>
            <HeroSection
                badge={<OrganicBadge>🌾 乡村教育数字化助学平台</OrganicBadge>}
                title={<span className={styles.heroTitleInline}>让每一个乡村孩子都能获得优质教育</span>}
                description={(
                    <span className={styles.heroDescriptionInline}>
                        连接学生、教师、家长与管理员，通过 AI 智能匹配与多方协同，提供学业辅导、资源共享与心理支持的一体化平台。
                    </span>
                )}
                actions={(
                    <Space size={16} wrap className={styles.heroActions}>
                        <Link to="/login">
                            <AppButton size="large">立即登录</AppButton>
                        </Link>
                        <Link to="/register">
                            <AppButton size="large" variant="outline">注册账号</AppButton>
                        </Link>
                    </Space>
                )}
                centered
            />

            <div className={styles.section}>
                <PageScaffold title="平台核心功能" centered>
                    <Row gutter={[20, 20]}>
                        {features.map((feature) => (
                            <Col xs={24} sm={12} lg={8} key={feature.title}>
                                <SurfaceCard hoverable loose className={[styles.hoverCard, styles.featureCard].join(' ')}>
                                    <span className={[styles.featureIcon, styles[`featureIcon${feature.tone}`]].join(' ')}>
                                        <feature.Icon />
                                    </span>
                                    <CardTitle size="md">{feature.title}</CardTitle>
                                    <Text className={styles.cardDesc}>{feature.desc}</Text>
                                </SurfaceCard>
                            </Col>
                        ))}
                    </Row>
                </PageScaffold>
            </div>

            <div className={styles.sectionBottom}>
                <PageScaffold title="四大角色入口" subtitle="统一自然有机风格下，为不同角色保留清晰的任务焦点与工作入口。" centered>
                    <Row gutter={[20, 20]}>
                        {roles.map(([key, role]) => (
                            <Col xs={24} sm={12} lg={6} key={key}>
                                <SurfaceCard
                                    hoverable
                                    accent={role.accent || role.primary}
                                    className={[styles.hoverCard, styles.roleCard].join(' ')}
                                >
                                    <span className={styles.roleIcon}>{role.icon}</span>
                                    <CardTitle size="lg" style={{ color: role.accent || role.primary }}>
                                        {role.name}
                                    </CardTitle>
                                    <Text className={styles.cardDesc}>
                                        {roleDescriptions[key]}
                                    </Text>
                                </SurfaceCard>
                            </Col>
                        ))}
                    </Row>
                </PageScaffold>
            </div>

            <div className={styles.footer}>
                <div className={styles.footerLinks}>
                    <Link to="/about">关于我们</Link>
                </div>
                © 2026 乡村助学平台 · 华南农业大学
            </div>
        </div>
    );
};

export default HomePage;
