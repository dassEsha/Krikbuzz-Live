import { formatOvers, formatRunRate, formatTime } from '../utils/cricket';

const STATUS_LABELS = {
  live: 'Live',
  connecting: 'Connecting…',
  reconnecting: 'Reconnecting…',
  offline: 'Offline',
};

export function Scoreboard({
  match,
  latestBall,
  cachedSnapshot,
  wsStatus,
  lastSeq,
  isAdmin,
  simulating,
  simulateError,
  onSimulate,
  alertsEnabled,
  onToggleAlerts,
}) {
  const score = latestBall?.score || cachedSnapshot?.score || null;
  const runs = score ? score.runs : (match?.runs ?? 0);
  const wickets = score ? score.wickets : (match?.wickets ?? 0);
  const legalBalls = score ? score.legalBalls : null;
  const oversDisplay =
    legalBalls !== null ? formatOvers(legalBalls) : (match?.overs?.toFixed(1) ?? '0.0');
  const rrDisplay =
    legalBalls !== null
      ? formatRunRate(runs, legalBalls)
      : (match?.runRate?.toFixed(2) ?? '0.00');

  const innings = latestBall?.innings ?? cachedSnapshot?.innings ?? match?.innings ?? 1;
  const game = latestBall?.game ?? cachedSnapshot?.game ?? 1;
  const batter = latestBall?.batter || cachedSnapshot?.batter || '';
  const bowler = latestBall?.bowler || cachedSnapshot?.bowler || '';

  const battingTeam =
    match?.teamA && match?.teamB
      ? innings === 1
        ? match.teamA
        : match.teamB
      : match?.battingTeam || '—';

  const statusText = STATUS_LABELS[wsStatus] || 'Connecting…';
  const showOfflineCache = wsStatus === 'offline' && !latestBall && cachedSnapshot;

  return (
    <section className="scoreboard" aria-label="Live scoreboard">
      <div className="scoreboard-top">
        <div className="match-meta">
          <span className="innings-chip">
            Game {game} · Innings {innings}
          </span>
          <span className="teams-line">
            {match?.teamA || 'Team A'} <span className="vs">vs</span> {match?.teamB || 'Team B'}
          </span>
        </div>

        <div className="scoreboard-status-group">
          <span
            className={`conn-badge conn-${wsStatus}`}
            role="status"
            aria-live="polite"
            title={`Last synced ball seq: ${lastSeq}`}
          >
            <span className="conn-dot" aria-hidden="true" />
            {statusText}
          </span>

          {typeof Notification !== 'undefined' && (
            <button
              type="button"
              className={`btn btn-ghost btn-xs ${alertsEnabled ? 'alert-on' : ''}`}
              onClick={onToggleAlerts}
              aria-pressed={alertsEnabled}
              title="Toggle browser notification on wickets"
            >
              {alertsEnabled ? 'Wicket Alerts On' : 'Wicket Alerts'}
            </button>
          )}
        </div>
      </div>

      <div className="scoreboard-main" aria-live="polite">
        <div className="score-block">
          <span className="batting-team">{battingTeam}</span>
          <div className="score-digits">
            <span className="runs-wickets">
              {runs}/{wickets}
            </span>
            <span className="overs-inline">({oversDisplay} ov)</span>
          </div>
        </div>

        <div className="score-stats">
          <div className="stat-item">
            <span className="stat-label">CRR</span>
            <span className="stat-value">{rrDisplay}</span>
          </div>
          {lastSeq > 0 && (
            <div className="stat-item">
              <span className="stat-label">Seq</span>
              <span className="stat-value">#{lastSeq}</span>
            </div>
          )}
          {isAdmin && (
            <button
              type="button"
              className="btn btn-accent btn-sm"
              onClick={onSimulate}
              disabled={simulating}
            >
              {simulating ? 'Bowling…' : 'Bowl Next Ball'}
            </button>
          )}
        </div>
      </div>

      {(batter || bowler || showOfflineCache) && (
        <div className="scoreboard-footer">
          <div className="matchup-info">
            {batter && (
              <span>
                Batter: <strong>{batter}</strong>
              </span>
            )}
            {bowler && (
              <span>
                Bowler: <strong>{bowler}</strong>
              </span>
            )}
          </div>
          {showOfflineCache && (
            <span className="cache-note">
              Showing cached score ({formatTime(cachedSnapshot.updatedAt)})
            </span>
          )}
        </div>
      )}

      {simulateError && (
        <div className="inline-alert error" role="alert">
          {simulateError}
        </div>
      )}
    </section>
  );
}
