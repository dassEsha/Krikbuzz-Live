import { useAuth } from '../context/auth';

export function Leaderboard({ rows, loading, error }) {
  const { user } = useAuth();

  return (
    <section className="card" aria-label="Live leaderboard">
      <div className="card-header">
        <div>
          <h2 className="card-title">Live Leaderboard</h2>
          <p className="card-sub">Top 20 fans by prediction points</p>
        </div>
      </div>

      {loading && rows.length === 0 ? (
        <div className="state-box compact" role="status">
          <div className="spinner" aria-hidden="true" />
          <p>Loading standings...</p>
        </div>
      ) : error ? (
        <div className="inline-alert error" role="alert">
          {error}
        </div>
      ) : rows.length === 0 ? (
        <div className="state-box compact">
          <p className="state-title">No predictions scored yet</p>
          <p className="state-sub">Be the first to lock a prediction before the next over.</p>
        </div>
      ) : (
        <ol className="leaderboard-list">
          {rows.map((row, idx) => {
            const isMe = user && Number(user.id) === Number(row.userId);
            return (
              <li key={row.userId} className={`lb-row ${isMe ? 'is-me' : ''}`}>
                <span className={`lb-rank rank-${idx < 3 ? idx + 1 : 'other'}`}>{idx + 1}</span>
                <span className="lb-name">
                  {row.name || 'Fan'}
                  {isMe && <span className="me-tag">You</span>}
                </span>
                <span className="lb-points">{row.points} pts</span>
              </li>
            );
          })}
        </ol>
      )}
    </section>
  );
}
