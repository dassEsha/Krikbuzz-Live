import { useMemo } from 'react';
import { formatOvers } from '../utils/cricket';

function getBucketClass(runs) {
  if (runs <= 5) {
    return 'low';
  }
  if (runs <= 10) {
    return 'mid';
  }
  return 'high';
}

export function MatchPulse({ balls, latestBall }) {
  const pulse = useMemo(() => {
    if (!balls || balls.length === 0) {
      return null;
    }

    const active = latestBall || balls[balls.length - 1];
    const activeGame = active.game ?? 1;
    const activeInnings = active.innings ?? 1;

    const inningsBalls = balls.filter(
      (b) => (b.game ?? 1) === activeGame && b.innings === activeInnings
    );

    if (inningsBalls.length === 0) {
      return null;
    }

    let fours = 0;
    let sixes = 0;
    let dots = 0;
    let extras = 0;

    const battersMap = new Map();
    const bowlersMap = new Map();
    const oversMap = new Map();

    for (const b of inningsBalls) {
      const batRuns = b.batsmanRuns ?? 0;
      const totalRuns = b.runs ?? batRuns;
      const extraRuns = b.extras ?? Math.max(0, totalRuns - batRuns);
      const isLegal = b.legal ?? (b.extraType !== 'wide' && b.extraType !== 'noball');

      if (batRuns === 4) {
        fours += 1;
      } else if (batRuns === 6) {
        sixes += 1;
      }
      if (totalRuns === 0 && isLegal && !b.wicket) {
        dots += 1;
      }
      extras += extraRuns;

      if (b.batter) {
        const cur = battersMap.get(b.batter) || { name: b.batter, runs: 0, balls: 0, fours: 0, sixes: 0, out: false };
        cur.runs += batRuns;
        if (b.extraType !== 'wide') {
          cur.balls += 1;
        }
        if (batRuns === 4) {
          cur.fours += 1;
        } else if (batRuns === 6) {
          cur.sixes += 1;
        }
        if (b.wicket) {
          cur.out = true;
        }
        battersMap.set(b.batter, cur);
      }

      if (b.bowler) {
        const cur = bowlersMap.get(b.bowler) || { name: b.bowler, runs: 0, wickets: 0, legal: 0 };
        cur.runs += totalRuns;
        if (isLegal) {
          cur.legal += 1;
        }
        if (b.wicket) {
          cur.wickets += 1;
        }
        bowlersMap.set(b.bowler, cur);
      }

      const ov = b.over ?? 1;
      const ovStat = oversMap.get(ov) || { over: ov, runs: 0, wickets: 0 };
      ovStat.runs += totalRuns;
      if (b.wicket) {
        ovStat.wickets += 1;
      }
      oversMap.set(ov, ovStat);
    }

    const topBatters = Array.from(battersMap.values())
      .sort((a, b) => b.runs - a.runs || a.balls - b.balls)
      .slice(0, 3);

    const topBowlers = Array.from(bowlersMap.values())
      .sort((a, b) => b.wickets - a.wickets || a.runs - b.runs)
      .slice(0, 2);

    const recentOvers = Array.from(oversMap.values())
      .sort((a, b) => a.over - b.over)
      .slice(-5);

    const maxOverRuns = Math.max(12, ...recentOvers.map((o) => o.runs));

    return {
      innings: activeInnings,
      game: activeGame,
      fours,
      sixes,
      dots,
      extras,
      topBatters,
      topBowlers,
      recentOvers,
      maxOverRuns,
    };
  }, [balls, latestBall]);

  return (
    <section className="card pulse-card" aria-label="Innings snapshot and stats">
      <div className="card-header pulse-header">
        <div>
          <h2 className="card-title">Innings Pulse</h2>
          <p className="card-sub">
            {pulse ? `Game ${pulse.game} · Innings ${pulse.innings} live stats` : 'Live momentum & key performers'}
          </p>
        </div>
      </div>

      {!pulse ? (
        <div className="state-box compact">
          <p className="state-sub">Innings stats appear as soon as the first ball is bowled.</p>
        </div>
      ) : (
        <div className="pulse-body">
          <div className="pulse-tiles">
            <div className="pulse-tile">
              <span className="pulse-tile-val tile-four">{pulse.fours}</span>
              <span className="pulse-tile-lbl">4s</span>
            </div>
            <div className="pulse-tile">
              <span className="pulse-tile-val tile-six">{pulse.sixes}</span>
              <span className="pulse-tile-lbl">6s</span>
            </div>
            <div className="pulse-tile">
              <span className="pulse-tile-val">{pulse.dots}</span>
              <span className="pulse-tile-lbl">Dots</span>
            </div>
            <div className="pulse-tile">
              <span className="pulse-tile-val tile-extra">{pulse.extras}</span>
              <span className="pulse-tile-lbl">Extras</span>
            </div>
          </div>

          {pulse.recentOvers.length > 0 && (
            <div className="pulse-section">
              <h3 className="pulse-section-title">Recent Overs</h3>
              <div className="over-bars">
                {pulse.recentOvers.map((ov) => {
                  const pct = Math.max(12, Math.round((ov.runs / pulse.maxOverRuns) * 100));
                  const bucketClass = getBucketClass(ov.runs);
                  return (
                    <div key={ov.over} className="over-bar-col" title={`Over ${ov.over}: ${ov.runs} runs (${ov.wickets} wkt)`}>
                      <span className="over-bar-runs">{ov.runs}{ov.wickets > 0 ? '*' : ''}</span>
                      <div className="over-bar-track">
                        <div className={`over-bar-fill bucket-${bucketClass}`} style={{ height: `${pct}%` }} />
                      </div>
                      <span className="over-bar-lbl">Ov {ov.over}</span>
                    </div>
                  );
                })}
              </div>
            </div>
          )}

          {pulse.topBatters.length > 0 && (
            <div className="pulse-section">
              <h3 className="pulse-section-title">Top Batters</h3>
              <ul className="mini-stat-list">
                {pulse.topBatters.map((bat) => (
                  <li key={bat.name} className="mini-stat-row">
                    <span className="mini-stat-name">
                      {bat.name}{!bat.out ? '*' : ''}
                    </span>
                    <span className="mini-stat-meta">
                      {bat.fours}×4 · {bat.sixes}×6
                    </span>
                    <span className="mini-stat-val">
                      {bat.runs} <small>({bat.balls})</small>
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}

          {pulse.topBowlers.length > 0 && (
            <div className="pulse-section">
              <h3 className="pulse-section-title">Key Bowlers</h3>
              <ul className="mini-stat-list">
                {pulse.topBowlers.map((bowl) => (
                  <li key={bowl.name} className="mini-stat-row">
                    <span className="mini-stat-name">{bowl.name}</span>
                    <span className="mini-stat-meta">{formatOvers(bowl.legal)} ov</span>
                    <span className="mini-stat-val">
                      {bowl.wickets}/{bowl.runs}
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      )}
    </section>
  );
}
