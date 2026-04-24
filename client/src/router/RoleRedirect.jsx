import { Navigate } from 'react-router-dom';
import { useUserStore } from '../store/userStore';

const RoleRedirect = () => {
    const authResolved = useUserStore((state) => state.authResolved);
    const accessToken = useUserStore((state) => state.accessToken);
    const user = useUserStore((state) => state.user);
    if (!authResolved) {
        return null;
    }
    if (!accessToken || !user?.role) {
        return <Navigate to="/login" replace />;
    }
    return <Navigate to={`/${user.role}`} replace />;
};

export default RoleRedirect;
