import { useCallback, useEffect, useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import api from '../api/client';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import Scoreboard from '../components/Scoreboard';
import CommentaryFeed from '../components/CommentaryFeed';
import PredictionPanel from '../components/PredictionPanel';
import LeaderboardTable from '../components/LeaderboardTable';
import FanChat from '../components/FanChat';
import AskMatchChat from '../components/AskMatchChat';

const TABS = [
  { id: 'commentary', label: 'Commentary' },
  { id: 'predictions', label: 'Predictions' },
  { id: 'leaderboard', label: 'Leaderboard' },
  { id: 'chat', label: 'Fan Chat' },
  { id: 'ask', label: 'Ask AI' },
];

export default function MatchCenterPage() {
  const { id = 'demo' } = useParams();
  const [searchParams, setSearchParams] = useSearchParams();
  const activeTab = searchParams.get('tab') || 'commentary';

  const [match, setMatch] = useState(null);
  const [balls, setBalls] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [chatMessages, setChatMessages] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const loadLeaderboard = useCallback(async () => {
    try {
      const { data } = await api.get(`/api/matches/${id}/leaderboard`);
      setLeaderboard(data);
    } catch {
      // ignore
    }
  }, [id]);

  const { status: wsStatus, setLastSeq } = useMatchWebSocket(id, {
    onBall: (ball, matchSnapshot) => {
      setBalls((prev) => {
        if (ball.seq === 1 && prev.length > 1) {
          return [ball];
        }
        if (prev.some((b) => b.seq === ball.seq)) return prev;
        return [...prev, ball];
      });
      if (matchSnapshot) {
        setMatch(matchSnapshot);
      } else {
        api.get(`/api/matches/${id}`).then((r) => setMatch(r.data)).catch(() => {});
      }
    },
    onChat: (msg) => {
      setChatMessages((prev) => {
        if (prev.some((m) => m.id === msg.id)) return prev;
        return [...prev, msg];
      });
    },
    onLeaderboard: (entries) => {
      setLeaderboard(entries);
    },
  });

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    Promise.all([
      api.get(`/api/matches/${id}`),
      api.get(`/api/matches/${id}/balls?since=0`),
      api.get(`/api/matches/${id}/leaderboard`),
      api.get(`/api/matches/${id}/chat`),
    ])
      .then(([mRes, bRes, lRes, cRes]) => {
        if (!active) return;
        setMatch(mRes.data);
        const fetchedBalls = bRes.data.balls || [];
        setBalls(fetchedBalls);
        if (fetchedBalls.length > 0) {
          setLastSeq(fetchedBalls[fetchedBalls.length - 1].seq);
        }
        setLeaderboard(lRes.data || []);
        setChatMessages(cRes.data || []);
      })
      .catch(() => {
        if (active) setError('Could not load match data.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
    };
  }, [id]);

  if (loading) {
    return (
      <div className="space-y-4">
        <div className="h-56 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
        <div className="h-80 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
      </div>
    );
  }

  if (error || !match) {
    return (
      <div className="p-8 rounded-2xl border border-rose-500/30 bg-rose-500/10 text-rose-500 text-center">
        {error || 'Match not found.'}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <Scoreboard match={match} balls={balls} wsStatus={wsStatus} />

      {/* Mobile/Desktop Tabs */}
      <div className="flex flex-wrap gap-2 border-b border-slate-200 dark:border-slate-800 pb-3">
        {TABS.map((t) => (
          <button
            key={t.id}
            onClick={() => setSearchParams({ tab: t.id })}
            className={`px-4 py-2 rounded-xl text-sm font-semibold transition ${
              activeTab === t.id
                ? 'bg-emerald-600 text-white'
                : 'bg-slate-100 dark:bg-slate-900 text-slate-600 dark:text-slate-300 hover:bg-slate-200 dark:hover:bg-slate-800'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>

      {/* Main Content Grid */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2">
          {activeTab === 'commentary' && <CommentaryFeed balls={balls} />}
          {activeTab === 'predictions' && (
            <PredictionPanel match={match} balls={balls} onPredicted={loadLeaderboard} />
          )}
          {activeTab === 'leaderboard' && <LeaderboardTable entries={leaderboard} />}
          {activeTab === 'chat' && <FanChat matchId={id} messages={chatMessages} />}
          {activeTab === 'ask' && <AskMatchChat matchId={id} />}
        </div>

        {/* Side Column: Always handy Chat or Ask AI */}
        <div className="space-y-6">
          {activeTab !== 'chat' ? (
            <FanChat matchId={id} messages={chatMessages} />
          ) : (
            <AskMatchChat matchId={id} />
          )}
        </div>
      </div>
    </div>
  );
}
