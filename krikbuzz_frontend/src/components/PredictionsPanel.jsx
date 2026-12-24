import { useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/auth';
import { computeNextPredictionOver } from '../utils/cricket';

const BUCKETS = [
  { value: '0-5', label: '0â€“5 runs', hint: 'Quiet over' },
  { value: '6-10', label: '6â€“10 runs', hint: 'Steady over' },
  { value: '11+', label: '11+ runs', hint: 'Big over' },
];

export function PredictionsPanel({ matchId, match, balls, latestBall, onNavigate }) {
  const { isAuthenticated, user } = useAuth();
  const [selected, setSelected] = useState('6-10');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [feedback, setFeedback] = useState('');
  const [submittedMap, setSubmittedMap] = useState({});

  const target = computeNextPredictionOver(latestBall, balls, match?.innings ?? 1);
  const key = `${user?.id || 'anon'}-${matchId}-${target.game}-${target.innings}-${target.over}`;
  const alreadyPredicted = submittedMap[key];

  async function handleSubmit(e) {
    e.preventDefault();
    if (!isAuthenticated || target.closed || alreadyPredicted) {
      return;
    }
    setSubmitting(true);
    setError('');
    setFeedback('');

    try {
      const res = await api.predict(matchId, {
        innings: target.innings,
        over: target.over,
        bucket: selected,
      });
      setSubmittedMap((prev) => ({ ...prev, [key]: res.bucket }));
      setFeedback(`Locked in ${res.bucket} runs for Innings ${res.innings}, Over ${res.over}.`);
    } catch (err) {
      setError(err.message);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <section className="card" aria-label="Over predictions">
      <div className="card-header">
        <div>
          <h2 className="card-title">Predict the Next Over</h2>
          <p className="card-sub">
            10 pts exact bucket Â· 3 pts adjacent bucket Â· Locks on first ball
          </p>
        </div>
        {!target.closed && (
          <span className="target-chip">
            Inn {target.innings} Â· Over {target.over}
          </span>
        )}
      </div>

      {target.closed ? (
        <div className="inline-alert info">
          Predictions are closed for this innings. They reopen when the next innings starts.
        </div>
      ) : !isAuthenticated ? (
        <div className="auth-gate">
          <p>Log in to predict runs for Over {target.over} and climb the leaderboard.</p>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            onClick={() => onNavigate('/login')}
          >
            Log in to predict
          </button>
        </div>
      ) : (
        <form onSubmit={handleSubmit} className="predict-form">
          <div className="bucket-grid" role="radiogroup" aria-label="Select runs bucket">
            {BUCKETS.map((b) => {
              const active = selected === b.value;
              return (
                <button
                  key={b.value}
                  type="button"
                  role="radio"
                  aria-checked={active}
                  disabled={Boolean(alreadyPredicted) || submitting}
                  className={`bucket-btn ${active ? 'active' : ''}`}
                  onClick={() => setSelected(b.value)}
                >
                  <span className="bucket-label">{b.label}</span>
                  <span className="bucket-hint">{b.hint}</span>
                </button>
              );
            })}
          </div>

          {alreadyPredicted ? (
            <div className="inline-alert success" role="status">
              Prediction saved: <strong>{alreadyPredicted}</strong> for Over {target.over}. Points
              update automatically once the over completes.
            </div>
          ) : (
            <button
              type="submit"
              className="btn btn-primary btn-block"
              disabled={submitting}
            >
              {submitting ? 'Submittingâ€¦' : `Lock "${selected}" for Over ${target.over}`}
            </button>
          )}

          {feedback && !alreadyPredicted && (
            <div className="inline-alert success" role="status">
              {feedback}
            </div>
          )}
          {error && (
            <div className="inline-alert error" role="alert">
              {error}
            </div>
          )}
        </form>
      )}
    </section>
  );
}
