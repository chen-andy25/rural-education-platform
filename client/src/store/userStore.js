import { create } from 'zustand';
import { persist } from 'zustand/middleware';

export const useUserStore = create(
    persist(
        (set) => ({
            user: null,
            accessToken: null,
            authResolved: false,
            setAuth: ({ user, accessToken }) => set({ user, accessToken, authResolved: true }),
            clearAuth: () => set({ user: null, accessToken: null, authResolved: true }),
            markAuthResolved: () => set({ authResolved: true }),
            resetAuthResolution: () => set({ authResolved: false })
        }),
        {
            name: 'rural-education-auth',
            partialize: (state) => ({ user: state.user })
        }
    )
);
