const FALLBACKS = {
    fontBody: "'Nunito', 'Noto Sans SC', 'PingFang SC', system-ui, sans-serif",
    colorBackground: '#FDFCF8',
    colorSurface: '#FEFEFA',
    colorSurfaceElevated: '#FFFFFF',
    colorText: '#2C2C24',
    colorTextSecondary: '#78786C',
    colorBorder: '#DED8CF',
    colorBorderSecondary: '#E6DCCD',
    colorPrimary: '#5D7052',
    colorPrimarySoft: '#EEF2EB',
    colorPrimaryContrast: '#F3F4F1',
    colorSecondary: '#C18C5D',
    colorError: '#A85448',
    radiusMd: 16,
    radiusLg: 24
};

const readCssVar = (name, fallback) => {
    if (typeof window === 'undefined' || typeof document === 'undefined') {
        return fallback;
    }

    const value = getComputedStyle(document.documentElement).getPropertyValue(name).trim();
    return value || fallback;
};

const readRadius = (name, fallback) => {
    const value = readCssVar(name, String(fallback));
    const numeric = Number.parseFloat(value.replace('px', ''));
    return Number.isFinite(numeric) ? numeric : fallback;
};

export const createAppTheme = ({
    accent,
    accentSoft,
    accentContrast,
    surface,
    surfaceElevated
} = {}) => {
    const colorPrimary = accent || readCssVar('--app-accent', readCssVar('--color-primary', FALLBACKS.colorPrimary));
    const colorPrimarySoft = accentSoft || readCssVar('--app-accent-soft', FALLBACKS.colorPrimarySoft);
    const colorPrimaryContrast = accentContrast || readCssVar('--app-accent-contrast', FALLBACKS.colorPrimaryContrast);

    return {
        token: {
            fontFamily: readCssVar('--font-body', FALLBACKS.fontBody),
            borderRadius: readRadius('--radius-md', FALLBACKS.radiusMd),
            borderRadiusLG: readRadius('--radius-lg', FALLBACKS.radiusLg),
            colorPrimary,
            colorInfo: colorPrimary,
            colorSuccess: colorPrimary,
            colorLink: colorPrimary,
            colorWarning: readCssVar('--color-secondary', FALLBACKS.colorSecondary),
            colorError: readCssVar('--color-destructive', FALLBACKS.colorError),
            colorBgLayout: readCssVar('--bg-page', FALLBACKS.colorBackground),
            colorBgContainer: surface || readCssVar('--surface', FALLBACKS.colorSurface),
            colorText: readCssVar('--text-primary', FALLBACKS.colorText),
            colorTextSecondary: readCssVar('--text-muted', FALLBACKS.colorTextSecondary),
            colorBorder: readCssVar('--color-border', FALLBACKS.colorBorder),
            colorBorderSecondary: readCssVar('--color-accent', FALLBACKS.colorBorderSecondary),
            controlHeight: 46,
            fontSize: 14
        },
        components: {
            Layout: {
                headerBg: 'transparent',
                bodyBg: readCssVar('--bg-page', FALLBACKS.colorBackground),
                siderBg: colorPrimary
            },
            Card: {
                borderRadiusLG: readRadius('--radius-lg', FALLBACKS.radiusLg),
                colorBgContainer: surfaceElevated || readCssVar('--surface-elevated', FALLBACKS.colorSurfaceElevated)
            },
            Button: {
                borderRadius: 999,
                controlHeight: 46,
                primaryShadow: '0 8px 24px -12px rgba(93, 112, 82, 0.38)',
                defaultShadow: 'none'
            },
            Input: {
                borderRadius: 999,
                controlHeight: 46,
                activeBorderColor: colorPrimary,
                hoverBorderColor: colorPrimary
            },
            InputNumber: {
                borderRadius: 999,
                controlHeight: 46,
                activeBorderColor: colorPrimary,
                hoverBorderColor: colorPrimary
            },
            Select: {
                borderRadius: 999,
                controlHeight: 46
            },
            Segmented: {
                itemSelectedBg: colorPrimarySoft,
                itemSelectedColor: colorPrimary,
                trackBg: readCssVar('--color-muted', '#F0EBE5')
            },
            Tabs: {
                itemSelectedColor: colorPrimary,
                itemHoverColor: colorPrimary,
                inkBarColor: colorPrimary
            },
            Tag: {
                defaultBg: colorPrimarySoft,
                defaultColor: colorPrimary
            },
            Table: {
                borderColor: readCssVar('--color-border', FALLBACKS.colorBorder),
                headerBg: readCssVar('--surface-raised', '#F7F1E9'),
                headerColor: readCssVar('--text-primary', FALLBACKS.colorText)
            },
            Menu: {
                itemColor: 'rgba(255, 255, 255, 0.78)',
                itemSelectedColor: colorPrimaryContrast,
                itemSelectedBg: 'rgba(255,255,255,0.18)',
                itemHoverColor: colorPrimaryContrast,
                itemHoverBg: 'rgba(255,255,255,0.12)',
                itemBorderRadius: 18
            },
            Modal: {
                borderRadiusLG: readRadius('--radius-lg', FALLBACKS.radiusLg)
            },
            Message: {
                contentBg: readCssVar('--surface-elevated', FALLBACKS.colorSurfaceElevated)
            }
        }
    };
};
