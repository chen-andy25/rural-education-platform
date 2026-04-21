import {
    DashboardOutlined,
    TeamOutlined,
    MessageOutlined,
    ReadOutlined,
    HeartOutlined,
    RobotOutlined,
    LinkOutlined,
    UserOutlined,
    FileTextOutlined,
    SettingOutlined,
    SolutionOutlined,
    BarChartOutlined,
    LineChartOutlined,
    CodeOutlined,
    CommentOutlined
} from '@ant-design/icons';

export const roleNavigationMap = {
    student: [
        { key: 'dashboard', label: '仪表盘', path: '/student', icon: DashboardOutlined },
        { key: 'teacher-selection', label: '选择教师', path: '/student/teacher-selection', icon: TeamOutlined },
        { key: 'chat', label: '消息沟通', path: '/student/chat', icon: MessageOutlined },
        { key: 'resources', label: '学习资源', path: '/student/resources', icon: ReadOutlined },
        { key: 'learning-progress', label: '学习进度', path: '/student/learning-progress', icon: LineChartOutlined },
        { key: 'psychological', label: '心理支持', path: '/student/psychological', icon: HeartOutlined },
        { key: 'ai', label: 'AI 推荐', path: '/student/ai-recommendation', icon: RobotOutlined },
        { key: 'ai-chat', label: 'AI 助手', path: '/student/ai-chat', icon: CommentOutlined },
        { key: 'vibe-code', label: 'Vibe Coding', path: '/student/vibe-code', icon: CodeOutlined },
        { key: 'matches', label: '匹配管理', path: '/student/matches', icon: LinkOutlined }
    ],
    teacher: [
        { key: 'dashboard', label: '仪表盘', path: '/teacher', icon: DashboardOutlined },
        { key: 'students', label: '学生管理', path: '/teacher/students', icon: TeamOutlined },
        { key: 'chat', label: '消息沟通', path: '/teacher/chat', icon: MessageOutlined },
        { key: 'resources', label: '教学资源', path: '/teacher/resources', icon: ReadOutlined },
        { key: 'learning-progress', label: '学习进度', path: '/teacher/learning-progress', icon: LineChartOutlined },
        { key: 'psychology', label: '心理辅导', path: '/teacher/psychology', icon: HeartOutlined },
        { key: 'ai-match', label: 'AI 匹配', path: '/teacher/ai-match', icon: RobotOutlined },
        { key: 'matches', label: '匹配管理', path: '/teacher/matches', icon: LinkOutlined }
    ],
    parent: [
        { key: 'dashboard', label: '仪表盘', path: '/parent', icon: DashboardOutlined },
        { key: 'children', label: '孩子管理', path: '/parent/children', icon: SolutionOutlined },
        { key: 'chat', label: '教师沟通', path: '/parent/chat', icon: MessageOutlined },
        { key: 'reports', label: '学习报告', path: '/parent/reports', icon: BarChartOutlined },
        { key: 'psychology', label: '心理状态', path: '/parent/psychology', icon: HeartOutlined },
        { key: 'matches', label: '匹配确认', path: '/parent/matches', icon: LinkOutlined }
    ],
    admin: [
        { key: 'dashboard', label: '仪表盘', path: '/admin', icon: DashboardOutlined },
        { key: 'users', label: '用户管理', path: '/admin/users', icon: UserOutlined },
        { key: 'chat-monitor', label: '聊天监控', path: '/admin/chats', icon: MessageOutlined },
        { key: 'content', label: '内容管理', path: '/admin/content', icon: FileTextOutlined },
        { key: 'ai', label: 'AI 配置', path: '/admin/ai-config', icon: RobotOutlined },
        { key: 'settings', label: '系统设置', path: '/admin/settings', icon: SettingOutlined }
    ]
};
