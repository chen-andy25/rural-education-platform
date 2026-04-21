import { Navigate } from 'react-router-dom';
import { useUserStore } from '../store/userStore';

const RoleRedirect = () => {
    const user = useUserStore((state) => state.user);
    return <Navigate to={user ? `/${user.role}` : '/login'} replace />;
};

export default RoleRedirect;
