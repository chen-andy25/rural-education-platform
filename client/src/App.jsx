import { RouterProvider } from 'react-router-dom';
import { router } from './router';
import RouteLoadingFallback from './router/RouteLoadingFallback';

function App() {
  return <RouterProvider router={router} fallbackElement={<RouteLoadingFallback />} />;
}

export default App;
