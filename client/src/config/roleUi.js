export const ROLE_LABELS = {
    admin: '管理员',
    teacher: '教师',
    student: '学生',
    parent: '家长'
};

export const ROLE_TONES = {
    admin: 'neutral',
    teacher: 'info',
    student: 'success',
    parent: 'warning'
};

export const getRoleLabel = (role) => ROLE_LABELS[role] || role || '未知';

export const getRoleTone = (role) => ROLE_TONES[role] || 'neutral';

export const buildRoleOptions = (roles, { includeAll = false, allLabel = '全部角色' } = {}) => {
    const options = roles.map((role) => ({
        value: role,
        label: getRoleLabel(role)
    }));

    return includeAll
        ? [{ value: '', label: allLabel }, ...options]
        : options;
};

export const AUTH_ROLE_OPTIONS = buildRoleOptions(['student', 'teacher', 'parent', 'admin']);
