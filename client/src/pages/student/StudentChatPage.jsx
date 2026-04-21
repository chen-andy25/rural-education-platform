import ChatWorkspacePage from '../shared/ChatWorkspacePage';

const StudentChatPage = () => {
    return (
        <ChatWorkspacePage
            title="学生聊天沟通"
            listPath="/student/chat/list"
            getMessagesPath={(targetId) => `/student/chat/messages/${targetId}`}
            sendPath="/student/chat/send"
            targetsPath="/student/chat/targets"
            contactRoles={['teacher', 'parent']}
        />
    );
};

export default StudentChatPage;
