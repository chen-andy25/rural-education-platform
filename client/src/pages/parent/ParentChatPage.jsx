import ChatWorkspacePage from '../shared/ChatWorkspacePage';

const ParentChatPage = () => {
    return (
        <ChatWorkspacePage
            title="家长教师沟通"
            listPath="/parent/chats?role=teacher"
            getMessagesPath={(targetId) => `/parent/chats/${targetId}/messages`}
            sendPath="/parent/chats"
            targetsPath="/parent/chats/targets"
            contactRoles={['teacher']}
        />
    );
};

export default ParentChatPage;
