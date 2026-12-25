import { ballBadge, formatOvers } from '../utils/cricket';

export function BallFeed({ balls, loading }) {
  if (loading && balls.length === 0) {
    return (
      <div className="state-box" role="status">
        <div className="spinner" aria-hidden="true" />
        <p>Loading ball-by-ball feed...</p>
      </div>
    );
  }

  if (balls.length === 0) {
    return (
      <div className="state-box">
        <p className="state-title">Waiting for the first ball</p>
        <p className="state-sub">Deliveries will appear here live the moment play begins.</p>
      </div>
    );
  }

  const ordered = [...balls].reverse();
  const recentStrip = [...balls].slice(-10);

  return (
    <div className="panel-stack">
      <div className="recent-strip" aria-label="Last 10 deliveries">
        <span className="strip-label">Last 10</span>
        <div className="strip-pills">
          {recentStrip.map((b) => {
            const { label, variant } = ballBadge(b);
            return (
              <span
                key={b.seq}
                className={`mini-pill pill-${variant}`}
                title={`Over ${b.over}.${b.ball}: ${b.batter || ''} (${label})`}
              >
                {label}
              </span>
            );
          })}
        </div>
      </div>

      <ul className="ball-list" aria-label="Ball-by-ball commentary">
        {ordered.map((b) => {
          const { label, variant } = ballBadge(b);
          const scoreLabel = b.score
            ? `${b.score.runs}/${b.score.wickets} (${formatOvers(b.score.legalBalls)})`
            : '';

          return (
            <li key={b.seq} className={`ball-row ${b.wicket ? 'is-wicket' : ''}`}>
              <div className="ball-left">
                <span className="ball-over">
                  {b.over}.{b.ball}
                </span>
                <span className={`ball-pill pill-${variant}`}>{label}</span>
              </div>

              <div className="ball-body">
                <div className="ball-headline">
                  <span className="ball-matchup">
                    {b.bowler && b.batter ? (
                      <>
                        {b.bowler} to <strong>{b.batter}</strong>
                      </>
                    ) : (
                      `Delivery #${b.seq}`
                    )}
                  </span>
                  {scoreLabel && <span className="ball-score-snap">{scoreLabel}</span>}
                </div>
                <p className={`ball-commentary ${b.commentary ? '' : 'pending'}`}>
                  {b.commentary || 'Generating AI commentary...'}
                </p>
              </div>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
