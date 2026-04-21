import { create } from 'zustand';
import { persist } from 'zustand/middleware';

export const useUserStore = create(
    persist(
        (set) => ({
            user: null,
            accessToken: null,
            setAuth: ({ user, accessToken }) => set({ user, accessToken }),
            clearAuth: () => set({ user: null, accessToken: null })
        }),
        {
            name: 'rural-education-auth',
            partialize: (state) => ({ user: state.user })
        }
    )
);
