import { Col, Row, Space, Typography } from '../../components/common/primitives';
import { Link } from 'react-router-dom';
import {
    AppButton,
    CardTitle,
    HeroSection,
    OrganicBadge,
    PageScaffold,
    SurfaceCard
} from '../../components/common';
import styles from './AboutPage.module.css';

const { Text } = Typography;

const values = [
    {
        title: '多角色协同',
        description: '学生、教师、家长、管理员共享同一业务闭环，让支持链路更完整。'
    },
    {
        title: '数据驱动',
        description: '用学习进度、评估记录和匹配过程来支撑持续追踪与决策。'
    },
    {
        title: '实时沟通',
        description: '跨角色聊天与动态刷新保证信息同步，不让重要反馈在路上丢失。'
    }
];

const AboutPage = () => {
    return (
        <div className={styles.page}>
            <HeroSection
                badge={<OrganicBadge>关于平台</OrganicBadge>}
                title="一套面向乡村教育支持的协作平台"
                description="乡村助学平台面向学生、教师、家长和管理员四类角色，聚焦师生匹配、教学资源共享、心理支持和家校协同沟通，目标是让偏远地区学生获得持续、可追踪的教育支持。"
                actions={(
                    <Space size={16} wrap>
                        <Link to="/login">
                            <AppButton>前往登录</AppButton>
                        </Link>
                        <Link to="/">
                            <AppButton variant="outline">返回首页</AppButton>
                        </Link>
                    </Space>
                )}
            />

            <PageScaffold title="平台价值" subtitle="我们把教学资源、沟通协同与支持追踪放进一条可持续的教育闭环里。">
                <Row gutter={[16, 16]}>
                    {values.map((item) => (
                        <Col xs={24} md={8} key={item.title}>
                            <SurfaceCard hoverable className={styles.valueCard}>
                                <CardTitle size="lg">{item.title}</CardTitle>
                                <Text className={styles.valueText}>{item.description}</Text>
                            </SurfaceCard>
                        </Col>
                    ))}
                </Row>
            </PageScaffold>

            <SurfaceCard className={styles.contactCard}>
                <CardTitle size="xl">联系我们</CardTitle>
                <div className={styles.contactList}>
                    <div className={styles.contactItem}>
                        <span className={styles.contactLabel}>项目单位</span>
                        <span>华南农业大学</span>
                    </div>
                    <div className={styles.contactItem}>
                        <span className={styles.contactLabel}>邮箱</span>
                        <span>support@example.com</span>
                    </div>
                    <div className={styles.contactItem}>
                        <span className={styles.contactLabel}>服务时间</span>
                        <span>工作日 09:00 - 18:00</span>
                    </div>
                </div>
            </SurfaceCard>
        </div>
    );
};

export default AboutPage;
