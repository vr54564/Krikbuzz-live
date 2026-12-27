import { useEffect, useRef, useState } from 'react';
import { getWebSocketUrl } from '../api/client';

export function useMatchWebSocket(matchId, { onBall, onChat, onLeaderboard }) {
  const [status, setStatus] = useState('connecting'); // connecting | connected | reconnecting
  const lastSeqRef = useRef(0);
  const wsRef = useRef(null);
  const callbacksRef = useRef({ onBall, onChat, onLeaderboard });
  callbacksRef.current = { onBall, onChat, onLeaderboard };

  const setLastSeq = (seq) => {
    if (seq > lastSeqRef.current || seq === 0) {
      lastSeqRef.current = seq;
    }
  };

  useEffect(() => {
    if (!matchId) return;
    let unmounted = false;
    let retryTimer = null;
    let retryDelay = 1000;

    const connect = () => {
      if (unmounted) return;
      setStatus(lastSeqRef.current > 0 ? 'reconnecting' : 'connecting');

      const url = getWebSocketUrl(matchId, lastSeqRef.current);
      const ws = new WebSocket(url);
      wsRef.current = ws;

      ws.onopen = () => {
        if (unmounted) return;
        setStatus('connected');
        retryDelay = 1000;
      };

      ws.onmessage = (event) => {
        if (unmounted) return;
        try {
          const msg = JSON.parse(event.data);
          if (msg.type === 'ball' && msg.ball) {
            if (msg.seq === 1 && lastSeqRef.current > 1) {
              lastSeqRef.current = 0;
            }
            if (msg.seq > lastSeqRef.current) {
              lastSeqRef.current = msg.seq;
              callbacksRef.current.onBall?.(msg.ball, msg.match || null);
            }
          } else if (msg.type === 'chat' && msg.data) {
            callbacksRef.current.onChat?.(msg.data);
          } else if (msg.type === 'leaderboard' && msg.data) {
            callbacksRef.current.onLeaderboard?.(msg.data);
          }
        } catch {
          // ignore malformed frames
        }
      };

      ws.onclose = () => {
        if (unmounted) return;
        setStatus('reconnecting');
        retryTimer = setTimeout(() => {
          retryDelay = Math.min(8000, retryDelay * 1.5);
          connect();
        }, retryDelay);
      };

      ws.onerror = () => {
        ws.close();
      };
    };

    lastSeqRef.current = 0;
    connect();

    return () => {
      unmounted = true;
      clearTimeout(retryTimer);
      if (wsRef.current) {
        wsRef.current.onclose = null;
        wsRef.current.close();
      }
    };
  }, [matchId]);

  return { status, setLastSeq };
}
