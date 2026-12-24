import { useAuth } from '../context/auth';

export function Header({ onNavigate, currentPath }) {
  const { isAuthenticated, user, isAdmin, logout } = useAuth();

  return (
    <header className="site-header">
      <div className="container header-inner">
        <button
          type="button"
          className="brand"
          onClick={() => onNavigate('/')}
          aria-label="Krikbuzz Live home"
        >
          <span className="brand-dot" aria-hidden="true" />
          <span className="brand-text">
            Krikbuzz <strong>Live</strong>
          </span>
        </button>

        <nav className="header-nav" aria-label="Main navigation">
          <button
            type="button"
            className={`nav-link ${currentPath === '/' ? 'active' : ''}`}
            onClick={() => onNavigate('/')}
          >
            Matches
          </button>

          {isAuthenticated ? (
            <div className="user-controls">
              <span className="user-pill" title={user.email}>
                <span className="user-name">{user.name}</span>
                {isAdmin && <span className="role-badge admin">ADMIN</span>}
              </span>
              <button
                type="button"
                className="btn btn-ghost btn-sm"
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
                className={`btn btn-ghost btn-sm ${currentPath === '/login' ? 'active' : ''}`}
                onClick={() => onNavigate('/login')}
              >
                Log in
              </button>
              <button
                type="button"
                className="btn btn-primary btn-sm"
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
