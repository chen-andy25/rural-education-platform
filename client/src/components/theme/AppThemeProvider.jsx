import { ConfigProvider } from 'antd';
import { useMemo } from 'react';
import { createAppTheme } from '../../styles/themeBridge';

const AppThemeProvider = ({
    children,
    accent,
    accentSoft,
    accentContrast,
    surface,
    surfaceElevated,
    locale
}) => {
    const theme = useMemo(
        () => createAppTheme({ accent, accentSoft, accentContrast, surface, surfaceElevated }),
        [accent, accentSoft, accentContrast, surface, surfaceElevated]
    );

    return (
        <ConfigProvider locale={locale} theme={theme}>
            {children}
        </ConfigProvider>
    );
};

export default AppThemeProvider;
