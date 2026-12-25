import { useCallback, useEffect, useState } from 'react';
import { Footer } from './components/Footer';
import { Header } from './components/Header';
import { AuthProvider } from './context/AuthContext';
import { ThemeProvider } from './context/ThemeContext';
import { AuthPage } from './pages/AuthPage';
import { MatchesPage } from './pages/MatchesPage';
import { MatchPage } from './pages/MatchPage';

function AppRoutes() {
  const [path, setPath] = useState(() => window.location.pathname || '/');

  useEffect(() => {
    const onPopState = () => setPath(window.location.pathname || '/');
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  const navigate = useCallback((nextPath) => {
    if (window.location.pathname !== nextPath) {
      window.history.pushState({}, '', nextPath);
    }
    setPath(nextPath);
    window.scrollTo({ top: 0, behavior: 'auto' });
  }, []);

  const matchRoute = path.match(/^\/match\/([^/]+)$/);
  const matchId = matchRoute ? decodeURIComponent(matchRoute[1]) : null;

  let page;
  if (path === '/login') {
    page = <AuthPage mode="login" onNavigate={navigate} />;
  } else if (path === '/signup') {
    page = <AuthPage mode="signup" onNavigate={navigate} />;
  } else if (matchId) {
    page = <MatchPage key={matchId} matchId={matchId} onNavigate={navigate} />;
  } else {
    page = <MatchesPage onNavigate={navigate} />;
  }

  return (
    <div className="app-shell">
      <Header onNavigate={navigate} currentPath={path} />
      {page}
      <Footer onNavigate={navigate} currentPath={path} />
    </div>
  );
}

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <AppRoutes />
      </AuthProvider>
    </ThemeProvider>
  );
}
