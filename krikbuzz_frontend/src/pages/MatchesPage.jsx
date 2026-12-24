import { useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/auth';
import { formatTime } from '../utils/cricket';

const MATCH_TYPES = ['All', 'International', 'League', 'Domestic', 'Women'];
const DEMO_FEATURES = ['Live Score', 'Commentary', 'Predictions', 'Fan Chat', 'Ask AI'];

export function MatchesPage({ onNavigate }) {
  const { isAdmin } = useAuth();
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [liveFeed, setLiveFeed] = useState({
    configured: false,
    lastUpdated: '',
    error: '',
    matches: [],
  });
  const [liveLoading, setLiveLoading] = useState(true);
  const [refreshingLive, setRefreshingLive] = useState(false);
  const [selectedType, setSelectedType] = useState('All');

  const loadMatches = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await api.getMatches();
      setMatches(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }, []);

  const loadLiveFeed = useCallback(async () => {
    setLiveLoading(true);
    try {
      const data = await api.getLiveMatches();
      if (data) {
        setLiveFeed({
          configured: Boolean(data.configured),
          lastUpdated: data.lastUpdated || '',
          error: data.error || '',
          matches: Array.isArray(data.matches) ? data.matches : [],
        });
      }
    } catch {
      // Non-fatal: demo match still works even if real feed call fails
    } finally {
      setLiveLoading(false);
    }
  }, []);

  const handleAdminSync = useCallback(async () => {
    setRefreshingLive(true);
    try {
      const data = await api.refreshLiveMatches();
      if (data) {
        setLiveFeed({
          configured: Boolean(data.configured),
          lastUpdated: data.lastUpdated || '',
          error: data.error || '',
          matches: Array.isArray(data.matches) ? data.matches : [],
        });
      }
    } catch (err) {
      setLiveFeed((prev) => ({ ...prev, error: err.message }));
    } finally {
      setRefreshingLive(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    async function init() {
      try {
        const [demoData, extData] = await Promise.allSettled([
          api.getMatches(),
          api.getLiveMatches(),
        ]);
        if (!active) {
          return;
        }
        if (demoData.status === 'fulfilled') {
          setMatches(Array.isArray(demoData.value) ? demoData.value : []);
        } else {
          setError(demoData.reason?.message || 'Unable to load matches');
        }
        if (extData.status === 'fulfilled' && extData.value) {
          setLiveFeed({
            configured: Boolean(extData.value.configured),
            lastUpdated: extData.value.lastUpdated || '',
            error: extData.value.error || '',
            matches: Array.isArray(extData.value.matches) ? extData.value.matches : [],
          });
        }
      } finally {
        if (active) {
          setLoading(false);
          setLiveLoading(false);
        }
      }
    }
    init();
    return () => {
      active = false;
    };
  }, []);

  const filteredLiveMatches = useMemo(() => {
    if (selectedType === 'All') {
      return liveFeed.matches;
    }
    return liveFeed.matches.filter(
      (m) => (m.matchType || '').toLowerCase() === selectedType.toLowerCase()
    );
  }, [liveFeed.matches, selectedType]);

  const groupedBySeries = useMemo(() => {
    const groups = new Map();
    for (const m of filteredLiveMatches) {
      const key = m.seriesName || m.matchType || 'Other Matches';
      if (!groups.has(key)) {
        groups.set(key, []);
      }
      groups.get(key).push(m);
    }
    return Array.from(groups.entries());
  }, [filteredLiveMatches]);

  const tickerItems = liveFeed.matches.slice(0, 6);

  return (
    <>
      <div className="match-ticker" aria-label="Match ticker">
        <div className="container ticker-inner">
          <span className="ticker-label">MATCHES</span>
          <div className="ticker-list">
            {matches.slice(0, 1).map((m) => (
              <button
                key={m.id}
                type="button"
                className="ticker-item"
                onClick={() => onNavigate(`/match/${m.id}`)}
              >
                {m.teamA.slice(0, 3).toUpperCase()} vs {m.teamB.slice(0, 3).toUpperCase()} –{' '}
                {m.runs}/{m.wickets} ({Number(m.overs).toFixed(1)})
              </button>
            ))}
            {tickerItems.map((m) => (
              <span key={m.matchId} className="ticker-item static">
                {m.team1Short || m.team1} vs {m.team2Short || m.team2} –{' '}
                {m.state === 'Complete' ? m.status : m.state || 'Live'}
              </span>
            ))}
          </div>
        </div>
      </div>

      <main className="container page">
        <div className="page-title-row">
          <h1>Live Cricket Score</h1>
          <div className="title-actions">
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={() => {
                loadMatches();
                loadLiveFeed();
              }}
            >
              Refresh
            </button>
          </div>
        </div>

        {/* Always-live interactive simulator match centre */}
        <section aria-label="Interactive match centre" className="home-section">
          <div className="section-head">
            <h2>Interactive Live Match Centre</h2>
            <span className="section-meta">Always-live simulator</span>
          </div>

          {loading ? (
            <div className="state-box attached" role="status">
              <div className="spinner" aria-hidden="true" />
              <p>Loading live matches…</p>
            </div>
          ) : error ? (
            <div className="state-box attached error-box" role="alert">
              <p className="state-title">Unable to load matches</p>
              <p className="state-sub">{error}</p>
              <button type="button" className="btn btn-primary btn-sm" onClick={loadMatches}>
                Try again
              </button>
            </div>
          ) : matches.length === 0 ? (
            <div className="state-box attached">
              <p className="state-title">No live matches right now</p>
              <p className="state-sub">Start the backend simulator to see the demo match live.</p>
            </div>
          ) : (
            <div className="match-grid">
              {matches.map((m) => (
                <article key={m.id} className="match-card">
                  <div className="match-card-top">
                    <span className="live-chip">
                      <span className="conn-dot" aria-hidden="true" />
                      {m.status || 'LIVE'}
                    </span>
                    <span className="match-id-label">Innings {m.innings}</span>
                  </div>

                  <h3 className="match-card-title">
                    {m.teamA} <span className="vs">vs</span> {m.teamB}
                  </h3>

                  <div className="match-card-score">
                    <div className="mc-score-left">
                      <span className="mc-team">{m.battingTeam}</span>
                      <strong className="mc-runs">
                        {m.runs}/{m.wickets}
                      </strong>
                      <span className="mc-overs">({Number(m.overs).toFixed(1)} ov)</span>
                    </div>
                    <span className="mc-rr">RR {Number(m.runRate).toFixed(2)}</span>
                  </div>

                  <div className="mc-feature-pills" aria-label="Included features">
                    {DEMO_FEATURES.map((feat) => (
                      <span key={feat} className="mc-feature-pill">
                        {feat}
                      </span>
                    ))}
                  </div>

                  <div className="mc-footer">
                    <button
                      type="button"
                      className="btn btn-primary mc-open-btn"
                      onClick={() => onNavigate(`/match/${m.id}`)}
                    >
                      Open Live Match Centre →
                    </button>
                  </div>
                </article>
              ))}
            </div>
          )}
        </section>

        {/* Real-world RapidAPI Cricbuzz live & recent scores */}
        <section aria-label="Real-world cricket scores" className="home-section">
          <div className="real-scores-toolbar">
            <div className="filter-pills" role="tablist" aria-label="Filter matches by type">
              {MATCH_TYPES.map((type) => (
                <button
                  key={type}
                  type="button"
                  role="tab"
                  aria-selected={selectedType === type}
                  className={`filter-pill ${selectedType === type ? 'active' : ''}`}
                  onClick={() => setSelectedType(type)}
                >
                  {type}
                </button>
              ))}
            </div>

            <div className="real-sync-meta">
              {liveFeed.lastUpdated && (
                <span className="updated-label">
                  Updated {formatTime(liveFeed.lastUpdated)}
                </span>
              )}
              {isAdmin && liveFeed.configured && (
                <button
                  type="button"
                  className="btn btn-primary btn-xs"
                  onClick={handleAdminSync}
                  disabled={refreshingLive}
                >
                  {refreshingLive ? 'Syncing…' : 'Sync Live Scores'}
                </button>
              )}
            </div>
          </div>

          {liveLoading ? (
            <div className="state-box" role="status">
              <div className="spinner" aria-hidden="true" />
              <p>Checking real-world live scores…</p>
            </div>
          ) : !liveFeed.configured ? (
            <div className="card setup-hint">
              <p className="setup-title">Real-world live scores are optional and ready to enable</p>
              <p className="state-sub">
                Start your backend with <code>RAPIDAPI_KEY</code> set in your environment (or
                IntelliJ Run Configuration) to load live Cricbuzz matches here. Your always-live
                demo match above works independently.
              </p>
            </div>
          ) : liveFeed.error && filteredLiveMatches.length === 0 ? (
            <div className="inline-alert error" role="alert">
              {liveFeed.error}
            </div>
          ) : groupedBySeries.length === 0 ? (
            <div className="state-box">
              <p className="state-title">
                No {selectedType === 'All' ? '' : selectedType} matches found
              </p>
              <p className="state-sub">Check back later or try another category filter.</p>
            </div>
          ) : (
            <div className="series-stack">
              {liveFeed.error && (
                <div className="inline-alert error" role="alert">
                  {liveFeed.error}
                </div>
              )}

              {groupedBySeries.map(([seriesName, seriesItems]) => (
                <div key={seriesName} className="series-card">
                  <div className="series-banner">
                    <span className="series-title">{seriesName}</span>
                    <span className="series-count">{seriesItems.length}</span>
                  </div>

                  {seriesItems.map((m) => (
                    <article key={m.matchId} className="real-match-row">
                      <div className="rm-meta">
                        <span className="rm-venue">
                          {[m.matchDesc, [m.venue, m.city].filter(Boolean).join(', ')]
                            .filter(Boolean)
                            .join(' • ')}
                        </span>
                        <span className={`rm-badge ${m.live ? 'live' : 'done'}`}>
                          {m.live ? 'LIVE' : m.state || 'RESULT'}
                        </span>
                      </div>

                      <div className="rm-teams">
                        <div className="rm-team-line">
                          <span className="rm-team-name">{m.team1}</span>
                          <strong className="rm-team-score">{m.team1Score || '—'}</strong>
                        </div>
                        <div className="rm-team-line">
                          <span className="rm-team-name">{m.team2}</span>
                          <strong className="rm-team-score">{m.team2Score || '—'}</strong>
                        </div>
                      </div>

                      {m.status && <p className="rm-status">{m.status}</p>}
                    </article>
                  ))}
                </div>
              ))}
            </div>
          )}
        </section>
      </main>
    </>
  );
}
