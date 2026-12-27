import { Medal, Trophy } from 'lucide-react';

export default function LeaderboardTable({ entries = [] }) {
  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
          <Trophy className="w-4 h-4 text-amber-500" /> Fan Leaderboard
        </h3>
        <span className="text-xs text-slate-500 dark:text-slate-400">Updated after every over</span>
      </div>

      {entries.length === 0 ? (
        <div className="py-10 text-center text-sm text-slate-500 dark:text-slate-400">
          No predictions scored yet. Make a prediction before the next over starts!
        </div>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="text-xs uppercase text-slate-500 dark:text-slate-400 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-2.5 px-3">Rank</th>
                <th className="py-2.5 px-3">Fan</th>
                <th className="py-2.5 px-3 text-right">Correct</th>
                <th className="py-2.5 px-3 text-right">Predictions</th>
                <th className="py-2.5 px-3 text-right">Points</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800/70">
              {entries.map((e) => (
                <tr key={e.userId} className="hover:bg-slate-50 dark:hover:bg-slate-800/40">
                  <td className="py-2.5 px-3 font-bold">
                    {e.rank <= 3 ? (
                      <span className="inline-flex items-center gap-1 text-amber-500">
                        <Medal className="w-4 h-4" /> #{e.rank}
                      </span>
                    ) : (
                      `#${e.rank}`
                    )}
                  </td>
                  <td className="py-2.5 px-3 font-medium text-slate-900 dark:text-white">{e.userName}</td>
                  <td className="py-2.5 px-3 text-right text-slate-600 dark:text-slate-300">{e.correctPredictions}</td>
                  <td className="py-2.5 px-3 text-right text-slate-600 dark:text-slate-300">{e.totalPredictions}</td>
                  <td className="py-2.5 px-3 text-right font-extrabold text-emerald-500">{e.totalPoints}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
