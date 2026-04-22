import { Navigate } from 'react-router-dom';
import { AppRootLayout, AuthLayout, PublicLayout, RoleLayout } from '../layouts';
import RoleRedirect from './RoleRedirect';

const loadPage = (importPage) => async () => {
    const module = await importPage();
    return { Component: module.default };
};

const roleChildren = {
    student: [
        { index: true, lazy: loadPage(() => import('../pages/student/StudentDashboardPage')) },
        { path: 'teacher-selection', lazy: loadPage(() => import('../pages/student/StudentTeacherSelectionPage')) },
        { path: 'chat', lazy: loadPage(() => import('../pages/student/StudentChatPage')) },
        { path: 'resources', lazy: loadPage(() => import('../pages/student/StudentResourcesPage')) },
        { path: 'learning-progress', lazy: loadPage(() => import('../pages/student/StudentLearningProgressPage')) },
        { path: 'psychological', lazy: loadPage(() => import('../pages/student/StudentPsychologicalPage')) },
        { path: 'ai-recommendation', lazy: loadPage(() => import('../pages/student/StudentAiRecommendationPage')) },
        { path: 'ai-chat', lazy: loadPage(() => import('../pages/student/StudentAiChatPage')) },
        { path: 'vibe-code', element: <Navigate to="/student/ai-chat" replace /> },
        { path: 'matches', lazy: loadPage(() => import('../pages/student/StudentMatchesPage')) }
    ],
    teacher: [
        { index: true, lazy: loadPage(() => import('../pages/teacher/TeacherDashboardPage')) },
        { path: 'students', lazy: loadPage(() => import('../pages/teacher/TeacherStudentsPage')) },
        { path: 'chat', lazy: loadPage(() => import('../pages/teacher/TeacherChatPage')) },
        { path: 'resources', lazy: loadPage(() => import('../pages/teacher/TeacherResourcesPage')) },
        { path: 'learning-progress', lazy: loadPage(() => import('../pages/teacher/TeacherLearningProgressPage')) },
        { path: 'psychology', lazy: loadPage(() => import('../pages/teacher/TeacherPsychologyPage')) },
        { path: 'ai-match', lazy: loadPage(() => import('../pages/teacher/TeacherAiMatchPage')) },
        { path: 'matches', lazy: loadPage(() => import('../pages/teacher/TeacherMatchesPage')) }
    ],
    parent: [
        { index: true, lazy: loadPage(() => import('../pages/parent/ParentDashboardPage')) },
        { path: 'children', lazy: loadPage(() => import('../pages/parent/ParentChildrenPage')) },
        { path: 'chat', lazy: loadPage(() => import('../pages/parent/ParentChatPage')) },
        { path: 'reports', lazy: loadPage(() => import('../pages/parent/ParentReportsPage')) },
        { path: 'psychology', lazy: loadPage(() => import('../pages/parent/ParentPsychologyPage')) },
        { path: 'matches', lazy: loadPage(() => import('../pages/parent/ParentMatchesPage')) }
    ],
    admin: [
        { index: true, lazy: loadPage(() => import('../pages/admin/AdminDashboardPage')) },
        { path: 'users', lazy: loadPage(() => import('../pages/admin/AdminUsersPage')) },
        { path: 'chats', lazy: loadPage(() => import('../pages/admin/AdminChatMonitorPage')) },
        { path: 'content', lazy: loadPage(() => import('../pages/admin/AdminContentPage')) },
        { path: 'ai-config', lazy: loadPage(() => import('../pages/admin/AdminAIConfigPage')) },
        { path: 'settings', lazy: loadPage(() => import('../pages/admin/AdminSettingsPage')) }
    ]
};

export const routes = [
    {
        path: '/',
        element: <AppRootLayout />,
        children: [
            {
                element: <PublicLayout />,
                children: [
                    { index: true, lazy: loadPage(() => import('../pages/public/HomePage')) },
                    { path: 'about', lazy: loadPage(() => import('../pages/public/AboutPage')) }
                ]
            },
            {
                element: <AuthLayout />,
                children: [
                    { path: 'login', lazy: loadPage(() => import('../pages/auth/LoginPage')) },
                    { path: 'register', lazy: loadPage(() => import('../pages/auth/RegisterPage')) },
                    { path: 'forgot-password', lazy: loadPage(() => import('../pages/auth/ForgotPasswordPage')) }
                ]
            },
            {
                path: 'app',
                element: <RoleRedirect />
            },
            {
                path: 'student',
                element: <RoleLayout role="student" />,
                children: roleChildren.student
            },
            {
                path: 'teacher',
                element: <RoleLayout role="teacher" />,
                children: roleChildren.teacher
            },
            {
                path: 'parent',
                element: <RoleLayout role="parent" />,
                children: roleChildren.parent
            },
            {
                path: 'admin',
                element: <RoleLayout role="admin" />,
                children: roleChildren.admin
            },
            {
                path: '*',
                lazy: loadPage(() => import('../pages/shared/NotFoundPage'))
            }
        ]
    }
];
