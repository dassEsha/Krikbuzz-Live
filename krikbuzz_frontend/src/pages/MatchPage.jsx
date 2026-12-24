import { useCallback, useEffect, useRef, useState } from 'react';
import { api } from '../api/client';
import { AskPanel } from '../components/AskPanel';
import { BallFeed } from '../components/BallFeed';
import { ChatPanel } from '../components/ChatPanel';
import { Leaderboard } from '../components/Leaderboard';
import { PredictionsPanel } from '../components/PredictionsPanel';
import { Scoreboard } from '../components/Scoreboard';
import { useAuth } from '../context/auth';
import { useMatchSocket } from '../hooks/useMatchSocket';
import { readCachedScore } from '../utils/cricket';

const TABS = [
  { id: 'feed', label: 'Commentary' },
  { id: 'predict', label: 'Predict' },
  { id: 'chat', label: 'Chat' },
  { id: 'ask', label: 'Ask AI' },
];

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
  const [simulating, setSimulating] = useState(false);
  const [simulateError, setSimulateError] = useState('');
  const [alertsEnabled, setAlertsEnabled] = useState(false);
  const alertsRef = useRef(false);
  const [cachedSnapshot] = useState(() => readCachedScore(matchId));

  useEffect(() => {
    alertsRef.current = alertsEnabled;
  }, [alertsEnabled]);

  // Initial REST metadata (matches + leaderboard)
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

  // Load persisted chat history when authenticated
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
      // Keep last 240 balls in memory (2 full innings) to stay snappy on phones.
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
    <main className="container page match-page">
      <div className="back-row">
        <button type="button" className="btn btn-ghost btn-sm" onClick={() => onNavigate('/')}>
          â† All matches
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
          <div className="scoreboard-sticky">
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

          <div className="tabs mobile-only" role="tablist" aria-label="Match sections">
            {TABS.map((t) => (
              <button
                key={t.id}
                type="button"
                role="tab"
                aria-selected={activeTab === t.id}
                className={`tab-btn ${activeTab === t.id ? 'active' : ''}`}
                onClick={() => setActiveTab(t.id)}
              >
                {t.label}
              </button>
            ))}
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
                </div>
              </div>

              <div className={activeTab === 'chat' ? 'tab-visible' : 'tab-hidden'}>
                <ChatPanel
                  matchId={matchId}
                  messages={isAuthenticated ? chatMessages : []}
                  loading={chatLoading}
                  error={chatError}
                  onNavigate={onNavigate}
                />
              </div>

              <div className={activeTab === 'ask' ? 'tab-visible' : 'tab-hidden'}>
                <AskPanel matchId={matchId} onNavigate={onNavigate} />
              </div>
            </aside>
          </div>
        </>
      )}
    </main>
  );
}
