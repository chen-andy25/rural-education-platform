import { Navigate, useLocation } from 'react-router-dom';
import { useUserStore } from '../store/userStore';

export const RequireAuth = ({ children }) => {
    const location = useLocation();
    const authResolved = useUserStore((state) => state.authResolved);
    const accessToken = useUserStore((state) => state.accessToken);
    const user = useUserStore((state) => state.user);

    if (!authResolved) {
        return null;
    }

    if (!accessToken) {
        return <Navigate to="/login" replace state={{ from: location.pathname }} />;
    }

    if (!user) {
        return <Navigate to="/login" replace state={{ from: location.pathname }} />;
    }

    return children;
};

export const RoleGuard = ({ roles, children }) => {
    const authResolved = useUserStore((state) => state.authResolved);
    const user = useUserStore((state) => state.user);

    if (!authResolved || !user) {
        return <Navigate to="/login" replace />;
    }

    if (!roles.includes(user.role)) {
        return <Navigate to={`/${user.role}`} replace />;
    }

    return children;
};
