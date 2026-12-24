import { useEffect, useRef, useState } from 'react';
import { WS_URL } from '../api/client';
import { writeCachedScore } from '../utils/cricket';

/**
 * Connects to /ws?matchId=<id>&since=<lastSeq> with automatic exponential backoff
 * reconnect and strict sequence deduplication so no deliveries are missed or duplicated.
 * Caller should pass key={matchId} to the owning component when switching matches.
 */
export function useMatchSocket({
  matchId,
  enabled = true,
  onBall,
  onCommentary,
  onChat,
  onLeaderboard,
}) {
  const [status, setStatus] = useState(enabled && matchId ? 'connecting' : 'offline');
  const [lastSeq, setLastSeq] = useState(0);
  const lastSeqRef = useRef(0);
  const retryCountRef = useRef(0);
  const reconnectTimerRef = useRef(null);

  const handlersRef = useRef({ onBall, onCommentary, onChat, onLeaderboard });
  useEffect(() => {
    handlersRef.current = { onBall, onCommentary, onChat, onLeaderboard };
  }, [onBall, onCommentary, onChat, onLeaderboard]);

  useEffect(() => {
    if (!enabled || !matchId) {
      return undefined;
    }

    let disposed = false;
    let activeSocket = null;

    function clearTimer() {
      if (reconnectTimerRef.current) {
        clearTimeout(reconnectTimerRef.current);
        reconnectTimerRef.current = null;
      }
    }

    function connect() {
      if (disposed) {
        return;
      }

      const url = `${WS_URL}/ws?matchId=${encodeURIComponent(matchId)}&since=${lastSeqRef.current}`;
      let ws;
      try {
        ws = new WebSocket(url);
      } catch {
        scheduleReconnect();
        return;
      }
      activeSocket = ws;

      ws.onopen = () => {
        if (disposed || activeSocket !== ws) {
          ws.close();
          return;
        }
        retryCountRef.current = 0;
        setStatus('live');
      };

      ws.onmessage = (event) => {
        if (disposed) {
          return;
        }
        let msg;
        try {
          msg = JSON.parse(event.data);
        } catch {
          return;
        }

        if (msg.type === 'ball') {
          if (typeof msg.seq !== 'number' || msg.seq <= lastSeqRef.current) {
            return;
          }
          lastSeqRef.current = msg.seq;
          setLastSeq(msg.seq);
          if (msg.score) {
            writeCachedScore(matchId, {
              seq: msg.seq,
              game: msg.game,
              innings: msg.innings,
              score: msg.score,
              batter: msg.batter,
              bowler: msg.bowler,
              updatedAt: new Date().toISOString(),
            });
          }
          handlersRef.current.onBall?.(msg);
        } else if (msg.type === 'commentary') {
          handlersRef.current.onCommentary?.(msg);
        } else if (msg.type === 'chat') {
          handlersRef.current.onChat?.(msg);
        } else if (msg.type === 'leaderboard') {
          handlersRef.current.onLeaderboard?.(msg.rows || []);
        }
      };

      ws.onerror = () => {
        if (activeSocket === ws && !disposed) {
          ws.close();
        }
      };

      ws.onclose = () => {
        if (disposed || activeSocket !== ws) {
          return;
        }
        scheduleReconnect();
      };
    }

    function scheduleReconnect() {
      if (disposed) {
        return;
      }
      setStatus('reconnecting');
      const delay = Math.min(1000 * 2 ** retryCountRef.current, 10000);
      retryCountRef.current += 1;
      clearTimer();
      reconnectTimerRef.current = setTimeout(connect, delay);
    }

    function handleOnline() {
      if (!disposed && (!activeSocket || activeSocket.readyState !== WebSocket.OPEN)) {
        retryCountRef.current = 0;
        clearTimer();
        setStatus('reconnecting');
        connect();
      }
    }

    function handleOffline() {
      if (!disposed) {
        setStatus('offline');
      }
    }

    window.addEventListener('online', handleOnline);
    window.addEventListener('offline', handleOffline);
    connect();

    return () => {
      disposed = true;
      clearTimer();
      window.removeEventListener('online', handleOnline);
      window.removeEventListener('offline', handleOffline);
      if (activeSocket) {
        activeSocket.close();
        activeSocket = null;
      }
    };
  }, [matchId, enabled]);

  return { status, lastSeq };
}
