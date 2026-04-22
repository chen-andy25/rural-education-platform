import { useEffect } from 'react';
import { RouterProvider } from 'react-router-dom';
import { refreshAccessToken } from './api';
import { router } from './router';
import RouteLoadingFallback from './router/RouteLoadingFallback';
import { useUserStore } from './store/userStore';

function App() {
  const authResolved = useUserStore((state) => state.authResolved);
  const accessToken = useUserStore((state) => state.accessToken);
  const user = useUserStore((state) => state.user);
  const markAuthResolved = useUserStore((state) => state.markAuthResolved);
  const clearAuth = useUserStore((state) => state.clearAuth);

  useEffect(() => {
    let cancelled = false;

    const resolveAuth = async () => {
      if (accessToken) {
        markAuthResolved();
        return;
      }

      try {
        await refreshAccessToken();
      } catch {
        if (!cancelled) {
          clearAuth();
          return;
        }
      }

      if (!cancelled) {
        markAuthResolved();
      }
    };

    if (!authResolved || user) {
      resolveAuth();
    } else {
      markAuthResolved();
    }

    return () => {
      cancelled = true;
    };
  }, [accessToken, authResolved, clearAuth, markAuthResolved, user]);

  if (!authResolved) {
    return <RouteLoadingFallback />;
  }

  return <RouterProvider router={router} fallbackElement={<RouteLoadingFallback />} />;
}

export default App;
