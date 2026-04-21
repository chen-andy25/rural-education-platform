import { NavLink, Outlet } from 'react-router-dom';
import { AppButton } from '../components/common';
import styles from './PublicLayout.module.css';

const PublicLayout = () => {
    return (
        <div className={styles.layout}>
            <nav className={styles.nav} aria-label="公共导航">
                <div className={styles.brand}>
                    <span className={styles.brandIcon}>🌾</span>
                    乡村助学平台
                </div>
                <div className={styles.links}>
                    <NavLink
                        to="/"
                        end
                        className={({ isActive }) => [styles.link, isActive && styles.linkActive].filter(Boolean).join(' ')}
                    >
                        首页
                    </NavLink>
                    <NavLink
                        to="/about"
                        className={({ isActive }) => [styles.link, isActive && styles.linkActive].filter(Boolean).join(' ')}
                    >
                        关于平台
                    </NavLink>
                </div>
                <div className={styles.actions}>
                    <NavLink to="/login">
                        <AppButton variant="ghost">登录</AppButton>
                    </NavLink>
                    <NavLink to="/register">
                        <AppButton>注册</AppButton>
                    </NavLink>
                </div>
            </nav>
            <main className={styles.main} id="main-content">
                <Outlet />
            </main>
        </div>
    );
};

export default PublicLayout;
