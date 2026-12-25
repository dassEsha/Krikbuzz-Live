import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../api/client';
import { AskPanel } from '../components/AskPanel';
import { BallFeed } from '../components/BallFeed';
import { ChatPanel } from '../components/ChatPanel';
import { Leaderboard } from '../components/Leaderboard';
import { MatchPulse } from '../components/MatchPulse';
import { PredictionsPanel } from '../components/PredictionsPanel';
import { Scoreboard } from '../components/Scoreboard';
import { useAuth } from '../context/auth';
import { useMatchSocket } from '../hooks/useMatchSocket';
import { readCachedScore } from '../utils/cricket';

const TABS = [
  { id: 'feed', label: 'Feed' },
  { id: 'predict', label: 'Predict' },
  { id: 'chat', label: 'Chat' },
  { id: 'ask', label: 'Ask AI' },
];

function TabIcon({ id }) {
  if (id === 'feed') {
    return (
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d="M4 6h16M4 12h16M4 18h10" />
      </svg>
    );
  }
  if (id === 'predict') {
    return (
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d="M12 20V10M18 20V4M6 20v-6" />
      </svg>
    );
  }
  if (id === 'chat') {
    return (
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
        <path d="M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z" />
      </svg>
    );
  }
  return (
    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <circle cx="12" cy="12" r="10" />
      <path d="M9.09 9a3 3 0 0 1 5.83 1c0 2-3 3-3 3M12 17h.01" />
    </svg>
  );
}

export function MatchPage({ matchId, onNavigate }) {
  const { isAuthenticated, isAdmin } = useAuth();
  const [match, setMatch] = useState(null);
  const [matchError, setMatchError] = useState('');
  const [loadingInitial, setLoadingInitial] = useState(true);
  const [balls, setBalls] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [leaderboardError, setLeaderboardError] = useState('');
  const [chatMessages, setChatMessages] = useState([]);
  const [chatLoading, setChatLoading] = useState(false);
  const [chatError, setChatError] = useState('');
  const [activeTab, setActiveTab] = useState('feed');
  const [dockTab, setDockTab] = useState('ask');
  const [dockOpen, setDockOpen] = useState(true);
  const [simulating, setSimulating] = useState(false);
  const [simulateError, setSimulateError] = useState('');
  const [alertsEnabled, setAlertsEnabled] = useState(false);
  const alertsRef = useRef(false);
  const scoreboardWrapRef = useRef(null);
  const [scoreboardHeight, setScoreboardHeight] = useState(178);
  const [cachedSnapshot] = useState(() => readCachedScore(matchId));

  useEffect(() => {
    const el = scoreboardWrapRef.current;
    if (!el || typeof ResizeObserver === 'undefined') {
      return undefined;
    }
    const update = () => setScoreboardHeight(Math.ceil(el.getBoundingClientRect().height));
    update();
    const observer = new ResizeObserver(update);
    observer.observe(el);
    return () => observer.disconnect();
  }, [matchId, matchError]);

  useEffect(() => {
    alertsRef.current = alertsEnabled;
  }, [alertsEnabled]);

  useEffect(() => {
    let active = true;
    async function loadMeta() {
      setLoadingInitial(true);
      setMatchError('');
      setLeaderboardError('');
      try {
        const list = await api.getMatches();
        if (!active) {
          return;
        }
        const found = Array.isArray(list) ? list.find((m) => m.id === matchId) : null;
        if (!found) {
          setMatchError(`Match "${matchId}" was not found.`);
        } else {
          setMatch(found);
        }
      } catch (err) {
        if (active) {
          setMatchError(err.message);
        }
      } finally {
        if (active) {
          setLoadingInitial(false);
        }
      }

      try {
        const board = await api.getLeaderboard(matchId);
        if (active && Array.isArray(board)) {
          setLeaderboard(board);
        }
      } catch (err) {
        if (active) {
          setLeaderboardError(err.message);
        }
      }
    }

    loadMeta();
    return () => {
      active = false;
    };
  }, [matchId]);

  useEffect(() => {
    if (!isAuthenticated) {
      return undefined;
    }
    let active = true;
    async function loadChat() {
      setChatLoading(true);
      setChatError('');
      try {
        const history = await api.getChatHistory(matchId);
        if (active && Array.isArray(history)) {
          setChatMessages(history);
        }
      } catch (err) {
        if (active) {
          setChatError(err.message);
        }
      } finally {
        if (active) {
          setChatLoading(false);
        }
      }
    }
    loadChat();
    return () => {
      active = false;
    };
  }, [matchId, isAuthenticated]);

  const handleBall = useCallback((ball) => {
    setBalls((prev) => {
      if (prev.some((b) => b.seq === ball.seq)) {
        return prev;
      }
      const next = [...prev, ball];
      return next.length > 240 ? next.slice(next.length - 240) : next;
    });

    if (ball.wicket && alertsRef.current && typeof Notification !== 'undefined' && Notification.permission === 'granted') {
      try {
        new Notification('WICKET on Krikbuzz Live!', {
          body: `${ball.bowler || 'Bowler'} dismisses ${ball.batter || 'Batter'}! Score: ${ball.score?.runs ?? ''}/${ball.score?.wickets ?? ''}`,
        });
      } catch {
        // Ignore notification errors
      }
    }
  }, []);

  const handleCommentary = useCallback((evt) => {
    setBalls((prev) =>
      prev.map((b) => (b.seq === evt.ballSeq ? { ...b, commentary: evt.text } : b))
    );
  }, []);

  const handleChat = useCallback((msg) => {
    setChatMessages((prev) => {
      if (prev.some((m) => m.id === msg.id)) {
        return prev;
      }
      const next = [...prev, msg];
      return next.length > 100 ? next.slice(next.length - 100) : next;
    });
  }, []);

  const handleLeaderboard = useCallback((rows) => {
    setLeaderboard(rows);
    setLeaderboardError('');
  }, []);

  const { status: wsStatus, lastSeq } = useMatchSocket({
    matchId,
    enabled: !matchError,
    onBall: handleBall,
    onCommentary: handleCommentary,
    onChat: handleChat,
    onLeaderboard: handleLeaderboard,
  });

  async function handleSimulate() {
    setSimulating(true);
    setSimulateError('');
    try {
      await api.simulateBall(matchId);
    } catch (err) {
      setSimulateError(err.message);
    } finally {
      setSimulating(false);
    }
  }

  async function handleToggleAlerts() {
    if (typeof Notification === 'undefined') {
      return;
    }
    if (alertsEnabled) {
      setAlertsEnabled(false);
      return;
    }
    if (Notification.permission === 'granted') {
      setAlertsEnabled(true);
    } else {
      const permission = await Notification.requestPermission();
      setAlertsEnabled(permission === 'granted');
    }
  }

  const latestBall = balls.length > 0 ? balls[balls.length - 1] : null;

  return (
    <main
      className={`container page match-page ${dockOpen ? 'has-dock-open' : 'has-dock-collapsed'}`}
      style={{ '--sb-height': `${scoreboardHeight}px` }}
    >
      <div className="back-row">
        <button type="button" className="btn btn-soft btn-sm" onClick={() => onNavigate('/')}>
          &lt; All matches
        </button>
      </div>

      {matchError && !cachedSnapshot ? (
        <div className="state-box error-box" role="alert">
          <p className="state-title">Match unavailable</p>
          <p className="state-sub">{matchError}</p>
          <button type="button" className="btn btn-primary btn-sm" onClick={() => onNavigate('/')}>
            Back to Matches
          </button>
        </div>
      ) : (
        <>
          <div className="scoreboard-sticky" ref={scoreboardWrapRef}>
            <Scoreboard
              match={match}
              latestBall={latestBall}
              cachedSnapshot={cachedSnapshot}
              wsStatus={wsStatus}
              lastSeq={lastSeq}
              isAdmin={isAdmin}
              simulating={simulating}
              simulateError={simulateError}
              onSimulate={handleSimulate}
              alertsEnabled={alertsEnabled}
              onToggleAlerts={handleToggleAlerts}
            />
          </div>

          <div className="match-layout">
            <div className={`layout-main ${activeTab === 'feed' ? 'tab-visible' : 'tab-hidden'}`}>
              <BallFeed balls={balls} loading={loadingInitial} />
            </div>

            <aside className="layout-side">
              <div className={activeTab === 'predict' ? 'tab-visible' : 'tab-hidden'}>
                <div className="panel-stack">
                  <PredictionsPanel
                    matchId={matchId}
                    match={match}
                    balls={balls}
                    latestBall={latestBall}
                    onNavigate={onNavigate}
                  />
                  <Leaderboard
                    rows={leaderboard}
                    loading={loadingInitial}
                    error={leaderboardError}
                  />
                  <MatchPulse balls={balls} latestBall={latestBall} />
                </div>
              </div>

              {/* Mobile-only inline Chat & Ask AI views */}
              <div className={`mobile-tab-panel ${activeTab === 'chat' ? 'tab-visible' : 'tab-hidden'}`}>
                <ChatPanel
                  matchId={matchId}
                  messages={isAuthenticated ? chatMessages : []}
                  loading={chatLoading}
                  error={chatError}
                  onNavigate={onNavigate}
                />
              </div>

              <div className={`mobile-tab-panel ${activeTab === 'ask' ? 'tab-visible' : 'tab-hidden'}`}>
                <AskPanel matchId={matchId} onNavigate={onNavigate} />
              </div>
            </aside>
          </div>

          {/* Desktop fixed bottom-right dock for Ask AI & Fan Chat */}
          <div className={`desktop-dock ${dockOpen ? 'is-open' : 'is-collapsed'}`} aria-label="Chat and Ask AI panel">
            <div className="dock-bar">
              <div className="dock-tabs" role="tablist" aria-label="Switch dock panel">
                <button
                  type="button"
                  role="tab"
                  aria-selected={dockOpen && dockTab === 'ask'}
                  className={`dock-tab ${dockOpen && dockTab === 'ask' ? 'active' : ''}`}
                  onClick={() => {
                    setDockTab('ask');
                    setDockOpen(true);
                  }}
                >
                  <TabIcon id="ask" />
                  <span>Ask AI</span>
                </button>
                <button
                  type="button"
                  role="tab"
                  aria-selected={dockOpen && dockTab === 'chat'}
                  className={`dock-tab ${dockOpen && dockTab === 'chat' ? 'active' : ''}`}
                  onClick={() => {
                    setDockTab('chat');
                    setDockOpen(true);
                  }}
                >
                  <TabIcon id="chat" />
                  <span>Chat</span>
                  {chatMessages.length > 0 && (
                    <span className="dock-count">{chatMessages.length}</span>
                  )}
                </button>
              </div>
              <button
                type="button"
                className="dock-toggle"
                onClick={() => setDockOpen((prev) => !prev)}
                aria-label={dockOpen ? 'Minimize panel' : 'Expand panel'}
                title={dockOpen ? 'Minimize' : 'Expand'}
              >
                {dockOpen ? '−' : '+'}
              </button>
            </div>

            {dockOpen && (
              <div className="dock-body">
                {dockTab === 'ask' ? (
                  <AskPanel matchId={matchId} onNavigate={onNavigate} />
                ) : (
                  <ChatPanel
                    matchId={matchId}
                    messages={isAuthenticated ? chatMessages : []}
                    loading={chatLoading}
                    error={chatError}
                    onNavigate={onNavigate}
                  />
                )}
              </div>
            )}
          </div>

          {/* Native-style mobile bottom navigation bar */}
          <nav className="mobile-bottom-nav" role="tablist" aria-label="Match sections">
            {TABS.map((t) => (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={activeTab === t.id}
                className={`bottom-tab ${activeTab === t.id ? 'active' : ''}`}
                onClick={() => {
                  setActiveTab(t.id);
                  window.scrollTo({ top: 0, behavior: 'smooth' });
                }}
              >
                <TabIcon id={t.id} />
                <span>{t.label}</span>
              </button>
            ))}
          </nav>
        </>
      )}
    </main>
  );
}
