import ChatWorkspacePage from '../shared/ChatWorkspacePage';

const TeacherChatPage = () => {
    return (
        <ChatWorkspacePage
            title="教师聊天沟通"
            listPath="/teacher/chats"
            getMessagesPath={(targetId) => `/teacher/chats/${targetId}`}
            sendPath="/teacher/chats"
            targetsPath="/teacher/chats/targets"
            contactRoles={['student', 'parent']}
        />
    );
};

export default TeacherChatPage;
