import { useAuth } from '../context/auth';

export function Footer({ onNavigate, currentPath }) {
  const { isAuthenticated } = useAuth();
  const isMatchPage = /^\/match\//.test(currentPath);

  return (
    <footer className={`site-footer ${isMatchPage ? 'with-mobile-nav' : ''}`}>
      <div className="container footer-inner">
        <div className="footer-grid">
          <div className="footer-brand-col">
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
            <p className="footer-desc">
              Real-time cricket match centre with ball-by-ball WebSocket sync, over predictions, moderated fan chat, and grounded AI Q&amp;A.
            </p>
          </div>

          <div className="footer-col">
            <h3 className="footer-heading">Explore</h3>
            <ul className="footer-links">
              <li>
                <button type="button" className="footer-link" onClick={() => onNavigate('/')}>
                  All Matches
                </button>
              </li>
              <li>
                <button type="button" className="footer-link" onClick={() => onNavigate('/match/demo')}>
                  Live Demo Match
                </button>
              </li>
              {!isAuthenticated && (
                <>
                  <li>
                    <button type="button" className="footer-link" onClick={() => onNavigate('/login')}>
                      Log in
                    </button>
                  </li>
                  <li>
                    <button type="button" className="footer-link" onClick={() => onNavigate('/signup')}>
                      Sign up
                    </button>
                  </li>
                </>
              )}
            </ul>
          </div>

          <div className="footer-col">
            <h3 className="footer-heading">Live Features</h3>
            <ul className="footer-list">
              <li>WebSocket feed with replay</li>
              <li>Over bucket predictions</li>
              <li>Rate-limited fan chat</li>
              <li>Grounded Ask the Match AI</li>
            </ul>
          </div>
        </div>

        <div className="footer-bottom">
          <span>&copy; 2026 Krikbuzz Live</span>
          <span>Built with React, Spring Boot &amp; PostgreSQL</span>
        </div>
      </div>
    </footer>
  );
}
