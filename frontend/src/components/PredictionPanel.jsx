import { useEffect, useState } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';
import { Lock, CheckCircle2, Sparkles } from 'lucide-react';

const BUCKETS = [
  { value: '0-5', label: '0–5 Runs', desc: 'Tight bowling over' },
  { value: '6-10', label: '6–10 Runs', desc: 'Balanced over' },
  { value: '11+', label: '11+ Runs', desc: 'Big hitting over' },
];

export default function PredictionPanel({ match, balls = [], onPredicted }) {
  const { isAuthenticated } = useAuth();
  const [selectedOver, setSelectedOver] = useState(1);
  const [myPredictions, setMyPredictions] = useState([]);
  const [loading, setLoading] = useState(false);
  const [feedback, setFeedback] = useState(null);

  const currentInnings = match?.currentInnings || 1;
  const currentOverNum = match?.currentOverNumber || 1;
  const ballsInCurrentOver = balls.filter(
    (b) => b.innings === currentInnings && b.over === currentOverNum
  ).length;

  // Next open over to predict
  const nextOpenOver = ballsInCurrentOver > 0
    ? Math.min(match?.totalOvers || 5, currentOverNum + 1)
    : currentOverNum;

  useEffect(() => {
    setSelectedOver(nextOpenOver);
  }, [nextOpenOver]);

  const fetchMine = async () => {
    if (!isAuthenticated || !match?.id) return;
    try {
      const { data } = await api.get(`/api/matches/${match.id}/predictions/mine`);
      setMyPredictions(data);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    fetchMine();
  }, [isAuthenticated, match?.id, balls.length]);

  const alreadyPredicted = myPredictions.find(
    (p) => p.innings === currentInnings && p.over === selectedOver
  );

  const isLocked =
    match?.status === 'COMPLETED' ||
    balls.some((b) => b.innings === currentInnings && b.over === selectedOver);

  const submit = async (bucket) => {
    setFeedback(null);
    setLoading(true);
    try {
      await api.post(`/api/matches/${match.id}/predictions`, {
        innings: currentInnings,
        over: selectedOver,
        bucket,
      });
      setFeedback({ type: 'ok', text: `Prediction "${bucket}" locked in for Over ${selectedOver}!` });
      await fetchMine();
      onPredicted?.();
    } catch (err) {
      setFeedback({
        type: 'err',
        text: err.response?.data?.message || 'Could not submit prediction',
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h3 className="text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
            <Sparkles className="w-4 h-4 text-amber-500" /> Over Run Prediction
          </h3>
          <p className="text-xs text-slate-500 dark:text-slate-400">
            10 pts for exact bucket, 3 pts for adjacent bucket. Locks when the over starts.
          </p>
        </div>

        <div className="flex items-center gap-2">
          <label className="text-xs font-medium text-slate-500">Innings {currentInnings} • Over:</label>
          <select
            value={selectedOver}
            onChange={(e) => setSelectedOver(Number(e.target.value))}
            className="px-2.5 py-1.5 rounded-lg text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-800"
          >
            {Array.from({ length: match?.totalOvers || 5 }, (_, i) => i + 1).map((ov) => (
              <option key={ov} value={ov}>
                Over {ov}
              </option>
            ))}
          </select>
        </div>
      </div>

      {!isAuthenticated ? (
        <div className="p-4 rounded-xl bg-slate-100 dark:bg-slate-800/60 text-sm text-center">
          <Link to="/login" className="text-emerald-500 font-semibold hover:underline">
            Log in as a Fan
          </Link>{' '}
          to submit over predictions and climb the leaderboard.
        </div>
      ) : (
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
          {BUCKETS.map((b) => {
            const chosen = alreadyPredicted?.bucket === b.value;
            return (
              <button
                key={b.value}
                disabled={loading || isLocked || !!alreadyPredicted}
                onClick={() => submit(b.value)}
                className={`p-4 rounded-xl border text-left transition ${
                  chosen
                    ? 'border-emerald-500 bg-emerald-500/15'
                    : isLocked || alreadyPredicted
                    ? 'border-slate-200 dark:border-slate-800 opacity-60 cursor-not-allowed'
                    : 'border-slate-200 dark:border-slate-700 hover:border-emerald-500 hover:bg-emerald-500/5'
                }`}
              >
                <div className="flex items-center justify-between">
                  <span className="font-bold text-slate-900 dark:text-white">{b.label}</span>
                  {chosen ? (
                    <CheckCircle2 className="w-4 h-4 text-emerald-500" />
                  ) : isLocked ? (
                    <Lock className="w-4 h-4 text-slate-400" />
                  ) : null}
                </div>
                <div className="text-xs text-slate-500 dark:text-slate-400 mt-1">{b.desc}</div>
              </button>
            );
          })}
        </div>
      )}

      {feedback && (
        <div
          className={`text-xs px-3 py-2 rounded-lg ${
            feedback.type === 'ok'
              ? 'bg-emerald-500/15 text-emerald-500'
              : 'bg-rose-500/15 text-rose-500'
          }`}
        >
          {feedback.text}
        </div>
      )}

      {myPredictions.length > 0 && (
        <div>
          <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2">
            Your Predictions
          </h4>
          <div className="space-y-1.5 max-h-40 overflow-y-auto">
            {myPredictions.map((p) => (
              <div
                key={p.id}
                className="flex items-center justify-between text-xs px-3 py-2 rounded-lg bg-slate-50 dark:bg-slate-950/50 border border-slate-100 dark:border-slate-800"
              >
                <span>
                  Inn {p.innings} • Over {p.over}: <strong>{p.bucket}</strong>
                </span>
                <span className={p.scored ? 'text-emerald-500 font-semibold' : 'text-slate-400'}>
                  {p.scored ? `Actual: ${p.actualRuns} runs (+${p.pointsAwarded} pts)` : 'Pending'}
                </span>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
