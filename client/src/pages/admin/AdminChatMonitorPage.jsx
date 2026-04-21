import { Button, Input, Select } from '../../components/common/primitives';
import { useCallback, useMemo, useState } from 'react';
import { buildRoleOptions } from '../../config/roleUi';
import ChatWorkspacePage from '../shared/ChatWorkspacePage';
import { FilterToolbar, PageScaffold, SurfaceCard } from '../../components/common';

const ROLE_OPTIONS = buildRoleOptions(['teacher', 'student', 'parent', 'admin'], { includeAll: true });

const AdminChatMonitorPage = () => {
    const [role, setRole] = useState('');
    const [keyword, setKeyword] = useState('');
    const [searchKeyword, setSearchKeyword] = useState('');
    const applyKeywordSearch = useCallback(() => {
        setSearchKeyword(keyword.trim());
    }, [keyword]);

    const listPath = useMemo(() => {
        const params = new URLSearchParams();
        if (role) {
            params.set('role', role);
        }
        if (searchKeyword) {
            params.set('keyword', searchKeyword);
        }
        const query = params.toString();
        return `/admin/chats${query ? `?${query}` : ''}`;
    }, [role, searchKeyword]);

    return (
        <PageScaffold title="聊天监控" subtitle="按角色和关键词筛选当前聊天主链路，并以只读方式查看会话动态。">
            <SurfaceCard>
                <FilterToolbar
                    filters={(
                        <>
                            <Select style={{ width: 160 }} value={role} options={ROLE_OPTIONS} onChange={setRole} />
                            <Input
                                placeholder="按姓名/用户名搜索"
                                style={{ width: 260 }}
                                value={keyword}
                                onChange={(e) => setKeyword(e.target.value)}
                                onPressEnter={applyKeywordSearch}
                            />
                        </>
                    )}
                    actions={<Button type="primary" onClick={applyKeywordSearch}>查询</Button>}
                />
            </SurfaceCard>

            <ChatWorkspacePage
                title="管理员聊天监控"
                listPath={listPath}
                getMessagesPath={(targetId) => `/admin/chats/${targetId}/messages?scope=all`}
                readOnly
            />
        </PageScaffold>
    );
};

export default AdminChatMonitorPage;
