import RoleShell from '../components/RoleShell/RoleShell';
import { RequireAuth, RoleGuard } from '../router/guards';

const RoleLayout = ({ role }) => (
    <RequireAuth>
        <RoleGuard roles={[role]}>
            <RoleShell role={role} />
        </RoleGuard>
    </RequireAuth>
);

export default RoleLayout;
