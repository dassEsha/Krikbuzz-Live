import { formatOvers, formatRunRate, formatTime } from '../utils/cricket';

const STATUS_LABELS = {
  live: 'Live',
  connecting: 'Connecting...',
  reconnecting: 'Reconnecting...',
  offline: 'Offline',
};

function teamCode(name = '') {
  return name
    .replace(/[^A-Za-z ]/g, '')
    .trim()
    .slice(0, 3)
    .toUpperCase() || 'TM';
}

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

  const teamA = match?.teamA || 'India';
  const teamB = match?.teamB || 'Australia';
  const battingTeam = innings === 1 ? teamA : teamB;

  const statusText = STATUS_LABELS[wsStatus] || 'Connecting...';
  const showOfflineCache = wsStatus === 'offline' && !latestBall && cachedSnapshot;

  return (
    <section className="scoreboard" aria-label="Live scoreboard">
      <div className="sb-top">
        <div className="sb-match-id">
          <span className="sb-pill">G{game}</span>
          <span className="sb-pill">Inn {innings}</span>
          <span className="sb-teams">
            {teamA} <span className="vs">vs</span> {teamB}
          </span>
        </div>

        <div className="sb-status-group">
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
              className={`btn btn-soft btn-xs ${alertsEnabled ? 'alert-on' : ''}`}
              onClick={onToggleAlerts}
              aria-pressed={alertsEnabled}
              title="Toggle browser notification on wickets"
            >
              {alertsEnabled ? 'Alerts On' : 'Alerts'}
            </button>
          )}
        </div>
      </div>

      <div className="sb-main" aria-live="polite">
        <div className="sb-score-wrap">
          <div className="team-crest batting" aria-hidden="true">
            {teamCode(battingTeam)}
          </div>
          <div className="sb-score-info">
            <span className="batting-team">{battingTeam}</span>
            <div className="score-digits">
              <span className="runs-wickets">
                {runs}/{wickets}
              </span>
              <span className="overs-inline">{oversDisplay} ov</span>
            </div>
          </div>
        </div>

        <div className="sb-metrics">
          <div className="metric-chip">
            <span className="metric-label">CRR</span>
            <span className="metric-value">{rrDisplay}</span>
          </div>
          {lastSeq > 0 && (
            <div className="metric-chip">
              <span className="metric-label">Seq</span>
              <span className="metric-value">#{lastSeq}</span>
            </div>
          )}
          {isAdmin && (
            <button
              type="button"
              className="btn btn-coral btn-sm"
              onClick={onSimulate}
              disabled={simulating}
            >
              {simulating ? 'Bowling...' : 'Bowl Ball'}
            </button>
          )}
        </div>
      </div>

      {(batter || bowler || showOfflineCache) && (
        <div className="sb-footer">
          <div className="matchup-info">
            {batter && (
              <span>
                Batting: <strong>{batter}</strong>
              </span>
            )}
            {bowler && (
              <span>
                Bowling: <strong>{bowler}</strong>
              </span>
            )}
          </div>
          {showOfflineCache && (
            <span className="cache-note">
              Cached score ({formatTime(cachedSnapshot.updatedAt)})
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
