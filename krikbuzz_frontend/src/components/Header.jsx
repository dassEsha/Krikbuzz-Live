import { useAuth } from '../context/auth';
import { useTheme } from '../context/theme';

function SunIcon() {
  return (
    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <circle cx="12" cy="12" r="4" />
      <path d="M12 2v2M12 20v2M4.93 4.93l1.41 1.41M17.66 17.66l1.41 1.41M2 12h2M20 12h2M6.34 17.66l-1.41 1.41M19.07 4.93l-1.41 1.41" />
    </svg>
  );
}

function MoonIcon() {
  return (
    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d="M21 12.79A9 9 0 1 1 11.21 3 7 7 0 0 0 21 12.79z" />
    </svg>
  );
}

export function Header({ onNavigate, currentPath }) {
  const { isAuthenticated, user, isAdmin, logout } = useAuth();
  const { theme, toggleTheme } = useTheme();

  return (
    <header className="site-header">
      <div className="container header-inner">
        <button
          type="button"
          className="brand"
          onClick={() => onNavigate('/')}
          aria-label="Krikbuzz Live home"
        >
          <span className="brand-mark" aria-hidden="true">KB</span>
          <span className="brand-text">
            Krikbuzz <span className="brand-accent">Live</span>
          </span>
        </button>

        <nav className="header-nav" aria-label="Main navigation">
          <button
            type="button"
            className={`nav-link desktop-only ${currentPath === '/' ? 'active' : ''}`}
            onClick={() => onNavigate('/')}
          >
            Matches
          </button>

          <button
            type="button"
            className="theme-toggle"
            onClick={toggleTheme}
            aria-label={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
            title={`Switch to ${theme === 'dark' ? 'light' : 'dark'} theme`}
          >
            {theme === 'dark' ? <SunIcon /> : <MoonIcon />}
            <span className="theme-label">{theme === 'dark' ? 'Light' : 'Dark'}</span>
          </button>

          {isAuthenticated ? (
            <div className="user-controls">
              <span className="user-pill" title={user.email}>
                <span className="user-avatar" aria-hidden="true">
                  {(user.name || 'F').charAt(0).toUpperCase()}
                </span>
                <span className="user-name">{user.name}</span>
                {isAdmin && <span className="role-badge admin">ADMIN</span>}
              </span>
              <button
                type="button"
                className="btn btn-soft btn-sm"
                onClick={() => {
                  logout();
                  onNavigate(currentPath);
                }}
              >
                Log out
              </button>
            </div>
          ) : (
            <div className="auth-actions">
              <button
                type="button"
                className={`btn btn-soft btn-sm ${currentPath === '/login' ? 'active' : ''}`}
                onClick={() => onNavigate('/login')}
              >
                Log in
              </button>
              <button
                type="button"
                className="btn btn-primary btn-sm hide-xs"
                onClick={() => onNavigate('/signup')}
              >
                Sign up
              </button>
            </div>
          )}
        </nav>
      </div>
    </header>
  );
}
