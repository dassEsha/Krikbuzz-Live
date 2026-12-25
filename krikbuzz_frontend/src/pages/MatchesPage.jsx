import { useCallback, useEffect, useMemo, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/auth';
import { formatTime } from '../utils/cricket';

const MATCH_TYPES = ['All', 'International', 'League', 'Domestic', 'Women'];

function teamCode(name = '') {
  return name
    .replace(/[^A-Za-z ]/g, '')
    .trim()
    .slice(0, 3)
    .toUpperCase() || 'TM';
}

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
      // Non-fatal: demo match still works independently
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

  const tickerItems = liveFeed.matches.slice(0, 6);

  return (
    <main className="container page">
      {/* Compact modern floating ticker chips */}
      {(matches.length > 0 || tickerItems.length > 0) && (
        <div className="ticker-strip" aria-label="Quick match switcher">
          {matches.slice(0, 1).map((m) => (
            <button
              key={m.id}
              type="button"
              className="ticker-chip is-live"
              onClick={() => onNavigate(`/match/${m.id}`)}
            >
              <span className="conn-dot" aria-hidden="true" />
              <strong>{teamCode(m.teamA)} v {teamCode(m.teamB)}</strong>
              <span>{m.runs}/{m.wickets} ({Number(m.overs).toFixed(1)})</span>
            </button>
          ))}
          {tickerItems.map((m) => (
            <div key={m.matchId} className="ticker-chip">
              <strong>{m.team1Short || teamCode(m.team1)} v {m.team2Short || teamCode(m.team2)}</strong>
              <span>{m.live ? 'Live' : m.state || 'Result'}</span>
            </div>
          ))}
        </div>
      )}

      {/* Hero broadcast header */}
      <div className="studio-hero">
        <div>
          <span className="kicker">Real-Time Cricket Studio</span>
          <h1>Live Match Centre</h1>
          <p>Sub-second ball updates, reconnect replay, predictions, moderated chat, and verified AI stats.</p>
        </div>
        <button
          type="button"
          className="btn btn-soft btn-sm"
          onClick={() => {
            loadMatches();
            loadLiveFeed();
          }}
        >
          Refresh
        </button>
      </div>

      {/* Featured interactive live match */}
      <section aria-label="Featured live match" className="home-section">
        {loading ? (
          <div className="state-box" role="status">
            <div className="spinner" aria-hidden="true" />
            <p>Loading live matches...</p>
          </div>
        ) : error ? (
          <div className="state-box error-box" role="alert">
            <p className="state-title">Unable to load matches</p>
            <p className="state-sub">{error}</p>
            <button type="button" className="btn btn-primary btn-sm" onClick={loadMatches}>
              Try again
            </button>
          </div>
        ) : matches.length === 0 ? (
          <div className="state-box">
            <p className="state-title">No live matches right now</p>
            <p className="state-sub">Start the backend simulator to see the demo match live.</p>
          </div>
        ) : (
          <div className="hero-match-grid">
            {matches.map((m) => (
              <article key={m.id} className="hero-match-card">
                <div className="hm-top">
                  <span className="live-pill">
                    <span className="conn-dot" aria-hidden="true" />
                    {m.status || 'LIVE'}
                  </span>
                  <span className="hm-meta">Always-live simulator - Innings {m.innings}</span>
                </div>

                <div className="hm-body">
                  <div className="hm-teams">
                    <div className="hm-team-block">
                      <span className="team-crest crest-a" aria-hidden="true">{teamCode(m.teamA)}</span>
                      <span className="hm-team-name">{m.teamA}</span>
                    </div>
                    <span className="hm-vs">VS</span>
                    <div className="hm-team-block">
                      <span className="team-crest crest-b" aria-hidden="true">{teamCode(m.teamB)}</span>
                      <span className="hm-team-name">{m.teamB}</span>
                    </div>
                  </div>

                  <div className="hm-scoreboard">
                    <div className="hm-score-line">
                      <span className="hm-batting">{m.battingTeam}</span>
                      <strong className="hm-runs">
                        {m.runs}/{m.wickets}
                      </strong>
                      <span className="hm-overs">{Number(m.overs).toFixed(1)} ov</span>
                    </div>
                    <span className="rr-badge">RR {Number(m.runRate).toFixed(2)}</span>
                  </div>
                </div>

                <div className="hm-actions">
                  <button
                    type="button"
                    className="btn btn-primary hm-cta"
                    onClick={() => onNavigate(`/match/${m.id}`)}
                  >
                    Open Match Centre
                  </button>
                  <button
                    type="button"
                    className="btn btn-soft hm-sec"
                    onClick={() => onNavigate(`/match/${m.id}`)}
                  >
                    Predict &amp; Chat
                  </button>
                </div>
              </article>
            ))}
          </div>
        )}
      </section>

      {/* Real-world RapidAPI scores */}
      <section aria-label="World cricket scores" className="home-section">
        <div className="section-bar">
          <h2>Around the World</h2>
          <div className="real-sync-meta">
            {liveFeed.lastUpdated && (
              <span className="updated-label">Updated {formatTime(liveFeed.lastUpdated)}</span>
            )}
            {isAdmin && liveFeed.configured && (
              <button
                type="button"
                className="btn btn-soft btn-xs"
                onClick={handleAdminSync}
                disabled={refreshingLive}
              >
                {refreshingLive ? 'Syncing...' : 'Sync Now'}
              </button>
            )}
          </div>
        </div>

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

        {liveLoading ? (
          <div className="state-box" role="status">
            <div className="spinner" aria-hidden="true" />
            <p>Checking live scores...</p>
          </div>
        ) : !liveFeed.configured ? (
          <div className="card setup-hint">
            <p className="setup-title">Real-world scores ready to connect</p>
            <p className="state-sub">
              Set <code>RAPIDAPI_KEY</code> in your IntelliJ Run Configuration to display live
              international, league, and domestic fixtures here.
            </p>
          </div>
        ) : liveFeed.error && filteredLiveMatches.length === 0 ? (
          <div className="inline-alert error" role="alert">
            {liveFeed.error}
          </div>
        ) : filteredLiveMatches.length === 0 ? (
          <div className="state-box">
            <p className="state-title">
              No {selectedType === 'All' ? '' : selectedType} matches right now
            </p>
            <p className="state-sub">Try another category or check back shortly.</p>
          </div>
        ) : (
          <div className="world-grid">
            {filteredLiveMatches.map((m) => (
              <article key={m.matchId} className="world-card">
                <div className="wc-top">
                  <span className="wc-series">{m.seriesName || m.matchType}</span>
                  <span className={`rm-badge ${m.live ? 'live' : 'done'}`}>
                    {m.live ? 'LIVE' : m.state || 'RESULT'}
                  </span>
                </div>

                <p className="wc-venue">
                  {[m.matchDesc, m.city || m.venue].filter(Boolean).join(' - ')}
                </p>

                <div className="wc-scores">
                  <div className="wc-team-row">
                    <span className="wc-team-label">
                      <span className="team-crest mini" aria-hidden="true">
                        {m.team1Short || teamCode(m.team1)}
                      </span>
                      <span className="wc-team-name">{m.team1}</span>
                    </span>
                    <strong className="wc-score">{m.team1Score || '-'}</strong>
                  </div>
                  <div className="wc-team-row">
                    <span className="wc-team-label">
                      <span className="team-crest mini" aria-hidden="true">
                        {m.team2Short || teamCode(m.team2)}
                      </span>
                      <span className="wc-team-name">{m.team2}</span>
                    </span>
                    <strong className="wc-score">{m.team2Score || '-'}</strong>
                  </div>
                </div>

                {m.status && <p className="wc-status">{m.status}</p>}
              </article>
            ))}
          </div>
        )}
      </section>
    </main>
  );
}
