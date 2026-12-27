import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/client';
import { Radio, ArrowRight, Trophy, Bot, Zap } from 'lucide-react';

export default function HomePage() {
  const [matches, setMatches] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    api.get('/api/matches')
      .then((res) => setMatches(res.data))
      .catch(() => setError('Failed to load matches from server.'))
      .finally(() => setLoading(false));
  }, []);

  return (
    <div className="space-y-8">
      {/* Hero */}
      <section className="rounded-3xl bg-gradient-to-br from-emerald-950 via-slate-900 to-slate-950 border border-emerald-500/20 p-6 sm:p-10 text-white">
        <div className="max-w-3xl space-y-4">
          <span className="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-emerald-500/20 text-emerald-300 border border-emerald-500/30">
            <Radio className="w-3.5 h-3.5 animate-pulse" /> Real-Time Cricket + AI Match Centre
          </span>
          <h1 className="text-3xl sm:text-5xl font-extrabold tracking-tight">
            Every Ball. Zero Delay. <span className="text-emerald-400">Powered by AI.</span>
          </h1>
          <p className="text-slate-300 text-sm sm:text-base max-w-2xl">
            Follow live matches with sub-second WebSocket updates, automatic missed-ball replay, over-by-over fan predictions, AI-moderated chat, and grounded match Q&A.
          </p>
          <div className="flex flex-wrap gap-3 pt-2">
            <Link
              to="/match/demo"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-400 text-slate-950 font-bold text-sm transition"
            >
              Watch Live Demo Match <ArrowRight className="w-4 h-4" />
            </Link>
            <Link
              to="/login"
              className="inline-flex items-center gap-2 px-5 py-2.5 rounded-xl border border-slate-700 hover:border-emerald-400 text-slate-200 font-semibold text-sm transition"
            >
              Sign In / Register
            </Link>
          </div>
        </div>
      </section>

      {/* Feature Highlights */}
      <section className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <div className="p-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
          <Zap className="w-6 h-6 text-emerald-500 mb-2" />
          <h3 className="font-bold text-slate-900 dark:text-white">Ordered WebSocket Replay</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Lose connection? Reconnect with your last sequence number and catch every missed ball in exact order.
          </p>
        </div>
        <div className="p-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
          <Trophy className="w-6 h-6 text-amber-500 mb-2" />
          <h3 className="font-bold text-slate-900 dark:text-white">Over Predictions & Leaderboard</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Predict runs per over before it begins. Earn 10 pts for exact buckets and climb the live fan rankings.
          </p>
        </div>
        <div className="p-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900">
          <Bot className="w-6 h-6 text-purple-500 mb-2" />
          <h3 className="font-bold text-slate-900 dark:text-white">Grounded AI Commentary & Q&A</h3>
          <p className="text-xs text-slate-500 dark:text-slate-400 mt-1">
            Ask the Match answers strictly from stored ball-by-ball records—never inventing stats.
          </p>
        </div>
      </section>

      {/* Matches List */}
      <section className="space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-xl font-bold text-slate-900 dark:text-white">Matches</h2>
        </div>

        {loading ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {[1, 2].map((i) => (
              <div key={i} className="h-40 rounded-2xl bg-slate-200 dark:bg-slate-800 animate-pulse" />
            ))}
          </div>
        ) : error ? (
          <div className="p-6 rounded-2xl border border-rose-500/30 bg-rose-500/10 text-rose-500 text-sm">
            {error}
          </div>
        ) : matches.length === 0 ? (
          <div className="p-8 rounded-2xl border border-slate-200 dark:border-slate-800 text-center text-sm text-slate-500">
            No matches available right now.
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {matches.map((m) => (
              <Link
                key={m.id}
                to={`/match/${m.id}`}
                className="group p-5 rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 hover:border-emerald-500 transition shadow-sm"
              >
                <div className="flex items-center justify-between text-xs mb-3">
                  <span className="font-semibold text-slate-500 dark:text-slate-400">{m.venue}</span>
                  <span className={`px-2.5 py-0.5 rounded-full font-bold ${
                    m.status === 'LIVE'
                      ? 'bg-rose-500/15 text-rose-500'
                      : 'bg-slate-500/15 text-slate-400'
                  }`}>
                    {m.status === 'LIVE' ? '● LIVE' : m.status}
                  </span>
                </div>
                <h3 className="text-lg font-bold text-slate-900 dark:text-white group-hover:text-emerald-500 transition">
                  {m.title}
                </h3>
                <div className="mt-4 flex items-center justify-between text-sm">
                  <div>
                    <div className="font-semibold text-slate-800 dark:text-slate-200">
                      {m.team1?.shortName}: {m.team1Runs}/{m.team1Wickets} ({m.team1Overs})
                    </div>
                    <div className="text-slate-500 dark:text-slate-400">
                      {m.team2?.shortName}: {m.team2Runs}/{m.team2Wickets} ({m.team2Overs})
                    </div>
                  </div>
                  <span className="inline-flex items-center gap-1 text-emerald-500 font-semibold text-xs">
                    Open Match Centre <ArrowRight className="w-4 h-4" />
                  </span>
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}
