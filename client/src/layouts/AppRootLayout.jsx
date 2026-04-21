import { Outlet } from 'react-router-dom';
import styles from './AppRootLayout.module.css';

const AppRootLayout = () => {
    return (
        <div className={styles.root}>
            <a href="#main-content" className={styles.skipLink}>
                跳到主要内容
            </a>
            <Outlet />
        </div>
    );
};

export default AppRootLayout;
