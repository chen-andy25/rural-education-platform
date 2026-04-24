import { message } from '../../components/common/primitives';
import { useCallback, useState } from 'react';
import api from '../../api';
import { parsePositiveInteger } from './helpers';

const useContactPicker = ({ contactRoles, targetsPath, setActive, setManualTarget, setMessages }) => {
    const [contactModalOpen, setContactModalOpen] = useState(false);
    const [contactLoading, setContactLoading] = useState(false);
    const [contactKeyword, setContactKeyword] = useState('');
    const [contactOptions, setContactOptions] = useState([]);
    const [selectedContactId, setSelectedContactId] = useState(null);

    const loadContactOptions = useCallback(async (keyword = '') => {
        setContactLoading(true);
        try {
            const params = {
                roles: contactRoles.length > 0 ? contactRoles.join(',') : undefined,
                keyword: keyword || undefined,
                limit: 100
            };
            const response = await api.get(targetsPath, { params });
            setContactOptions(response?.data?.data || []);
        } catch (error) {
            message.error(error?.response?.data?.message || '加载沟通对象失败');
        } finally {
            setContactLoading(false);
        }
    }, [contactRoles, targetsPath]);

    const openContactModal = useCallback(async () => {
        setContactKeyword('');
        setSelectedContactId(null);
        setContactModalOpen(true);
        await loadContactOptions('');
    }, [loadContactOptions]);

    const handleSearchContacts = useCallback(async () => {
        await loadContactOptions(contactKeyword.trim());
    }, [contactKeyword, loadContactOptions]);

    const handleAddContact = useCallback(() => {
        if (!selectedContactId) return;

        const picked = contactOptions.find((item) => String(item.id ?? item.user_id) === String(selectedContactId));
        if (!picked) return;

        const pickedUserId = parsePositiveInteger(picked.id ?? picked.user_id);
        if (!pickedUserId) return;

        const conversation = {
            user_id: pickedUserId,
            id: pickedUserId,
            username: picked.username,
            name: picked.name,
            role: picked.role,
            avatar: picked.avatar,
            last_message: '',
            unread_count: 0
        };

        setManualTarget(conversation);
        setActive(pickedUserId);
        setMessages([]);
        setContactModalOpen(false);
    }, [contactOptions, selectedContactId, setActive, setManualTarget, setMessages]);

    return {
        contactKeyword,
        contactLoading,
        contactModalOpen,
        contactOptions,
        handleAddContact,
        handleCloseContactModal: () => setContactModalOpen(false),
        handleSearchContacts,
        openContactModal,
        selectedContactId,
        setContactKeyword,
        setSelectedContactId
    };
};

export default useContactPicker;

