export function formatOvers(legalBalls = 0) {
  return `${Math.floor(legalBalls / 6)}.${legalBalls % 6}`;
}

export function formatRunRate(runs = 0, legalBalls = 0) {
  if (!legalBalls) {
    return '0.00';
  }
  return ((runs * 6) / legalBalls).toFixed(2);
}

export function ballBadge(ball) {
  if (ball.wicket) {
    return { label: 'W', variant: 'wicket' };
  }
  if (ball.extraType === 'wide') {
    return { label: ball.batsmanRuns > 0 ? `WD+${ball.batsmanRuns}` : 'WD', variant: 'extra' };
  }
  if (ball.extraType === 'noball') {
    return { label: ball.batsmanRuns > 0 ? `NB+${ball.batsmanRuns}` : 'NB', variant: 'extra' };
  }
  if (ball.batsmanRuns === 6) {
    return { label: '6', variant: 'six' };
  }
  if (ball.batsmanRuns === 4) {
    return { label: '4', variant: 'four' };
  }
  return { label: String(ball.batsmanRuns ?? ball.runs ?? 0), variant: 'normal' };
}

export function computeNextPredictionOver(latestBall, balls, fallbackInnings = 1) {
  if (!latestBall) {
    return { game: 1, innings: fallbackInnings, over: 1, closed: false };
  }
  const game = latestBall.game ?? 1;
  const innings = latestBall.innings ?? fallbackInnings;
  const legalBalls = latestBall.score?.legalBalls ?? 0;
  const wickets = latestBall.score?.wickets ?? 0;

  // Match backend PredictionService: next over starts at floor(legalBalls / 6) + 1
  // and locks as soon as ANY delivery (including a wide/noball) is bowled in it.
  let target = Math.floor(legalBalls / 6) + 1;
  const started = balls.some(
    (b) => (b.game ?? 1) === game && b.innings === innings && b.over === target
  );
  if (started) {
    target += 1;
  }

  const closed = wickets >= 10 || legalBalls >= 120 || target > 20;
  return { game, innings, over: target, closed };
}

export function formatTime(isoString) {
  if (!isoString) {
    return '';
  }
  try {
    return new Date(isoString).toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
    });
  } catch {
    return '';
  }
}

export function readCachedScore(matchId) {
  try {
    const raw = localStorage.getItem(`krikbuzz_score_${matchId}`);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function writeCachedScore(matchId, snapshot) {
  try {
    localStorage.setItem(`krikbuzz_score_${matchId}`, JSON.stringify(snapshot));
  } catch {
    // Ignore storage errors
  }
}
