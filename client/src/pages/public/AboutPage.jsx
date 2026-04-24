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

const caseStudies = [
    {
        title: '南山中学 · 初一数学补弱',
        profile: '匿名学生 A（初一）',
        challenge: '分数与应用题连续失分，作业完成率不足 60%，对数学产生畏难情绪。',
        intervention: '匹配数学教师后建立每周 2 次错题拆解 + 家长晚间 20 分钟复盘机制。',
        outcome: '6 周后阶段测评从 54 分提升到 73 分，作业完成率提升至 92%。'
    },
    {
        title: '长河镇中学 · 英语听力提升',
        profile: '匿名学生 B（初二）',
        challenge: '听力基础薄弱，课堂跟读参与度低，考试前明显焦虑。',
        intervention: '按“词汇分层 + 场景听力 + 周末口语反馈”三段式训练执行。',
        outcome: '5 周后听力小测正确率由 48% 提升到 76%，课堂参与明显改善。'
    },
    {
        title: '中考年级 · 语文写作突破',
        profile: '匿名学生 C（初三）',
        challenge: '作文结构混乱、素材单一，备考阶段自我否定较强。',
        intervention: '教师采用“模板搭建 + 主题素材库 + 每周一篇精修”策略，并联合家长减压。',
        outcome: '8 周后作文单项平均提升 7 分，学生主观学习意愿恢复。'
    },
    {
        title: '东岭乡 · 物理实验题纠偏',
        profile: '匿名学生 D（初二）',
        challenge: '概念理解尚可，但实验步骤与结论表达频繁失分。',
        intervention: '建立“实验流程卡 + 错题复演 + 拍照提交反馈”闭环训练。',
        outcome: '4 周后实验题得分率由 42% 提升至 68%，答题规范性显著提高。'
    },
    {
        title: '家校协同 · 匹配审批优化',
        profile: '匿名家庭 E',
        challenge: '家长沟通滞后导致匹配长期停留在待确认状态，辅导启动慢。',
        intervention: '平台接入待办提醒与统一沟通窗口，教师同步推送阶段目标。',
        outcome: '匹配确认平均耗时由 5.1 天缩短至 1.8 天，辅导启动效率提升。'
    },
    {
        title: '心理支持 · 备考压力干预',
        profile: '匿名学生 F（初三）',
        challenge: '临考阶段情绪波动明显，出现回避练习与睡眠紊乱。',
        intervention: '教师与家长按周执行心理评估、任务降载和正向反馈策略。',
        outcome: '3 周后焦虑评分回落，学习节奏恢复，连续两次周测保持稳定。'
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

            <PageScaffold title="真实案例" subtitle="以下案例均为平台一线实践的匿名化整理，展示从诊断到改进的完整路径。">
                <Row gutter={[16, 16]}>
                    {caseStudies.map((item) => (
                        <Col xs={24} md={12} xl={8} key={item.title}>
                            <SurfaceCard hoverable className={styles.caseCard}>
                                <CardTitle size="md">{item.title}</CardTitle>
                                <Text className={styles.caseMeta}>{item.profile}</Text>

                                <div className={styles.caseBlock}>
                                    <span className={styles.caseLabel}>问题</span>
                                    <Text className={styles.caseText}>{item.challenge}</Text>
                                </div>
                                <div className={styles.caseBlock}>
                                    <span className={styles.caseLabel}>干预</span>
                                    <Text className={styles.caseText}>{item.intervention}</Text>
                                </div>
                                <div className={styles.caseBlock}>
                                    <span className={styles.caseLabel}>结果</span>
                                    <Text className={styles.caseText}>{item.outcome}</Text>
                                </div>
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
