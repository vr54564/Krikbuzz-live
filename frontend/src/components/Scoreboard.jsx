import { BarChart, Bar, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import { Activity, MapPin, Target, Trophy, User, Wifi, WifiOff } from 'lucide-react';

export default function Scoreboard({ match, balls = [], wsStatus }) {
  if (!match) return null;

  // Group runs per over for the current innings chart
  const overMap = new Map();
  balls
    .filter((b) => b.innings === match.currentInnings)
    .forEach((b) => {
      const key = `Ov ${b.over}`;
      overMap.set(key, (overMap.get(key) || 0) + b.runs + b.extras);
    });
  const chartData = Array.from(overMap.entries()).map(([over, runs]) => ({ over, runs }));

  const isLive = match.status === 'LIVE';

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 shadow-sm overflow-hidden">
      <div className="px-5 py-3.5 border-b border-slate-200 dark:border-slate-800 flex flex-wrap items-center justify-between gap-2 bg-slate-50 dark:bg-slate-900/80">
        <div className="flex items-center gap-2.5">
          {isLive ? (
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-bold bg-rose-500/15 text-rose-500">
              <span className="w-2 h-2 rounded-full bg-rose-500 animate-ping" />
              LIVE
            </span>
          ) : (
            <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-bold bg-slate-500/15 text-slate-400">
              {match.status}
            </span>
          )}
          <span className="text-sm font-semibold text-slate-800 dark:text-slate-100">{match.title}</span>
        </div>

        <div className="flex items-center gap-3 text-xs text-slate-500 dark:text-slate-400">
          <span className="inline-flex items-center gap-1">
            <MapPin className="w-3.5 h-3.5" /> {match.venue}
          </span>
          <span className={`inline-flex items-center gap-1 px-2 py-0.5 rounded-full font-medium ${
            wsStatus === 'connected'
              ? 'bg-emerald-500/15 text-emerald-500'
              : 'bg-amber-500/15 text-amber-500'
          }`}>
            {wsStatus === 'connected' ? <Wifi className="w-3 h-3" /> : <WifiOff className="w-3 h-3" />}
            {wsStatus === 'connected' ? 'Synced' : wsStatus}
          </span>
        </div>
      </div>

      <div className="p-5 grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 space-y-5">
          {/* Team Score Row */}
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3.5">
              <img
                src={match.battingTeam?.logoUrl}
                alt={match.battingTeam?.shortName}
                className="w-12 h-12 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-800"
              />
              <div>
                <div className="flex items-center gap-2">
                  <span className="text-xs uppercase tracking-wider font-bold text-emerald-500">
                    Batting • Innings {match.currentInnings}/{2}
                  </span>
                </div>
                <h2 className="text-2xl sm:text-3xl font-extrabold text-slate-900 dark:text-white tracking-tight">
                  {match.battingTeam?.shortName}{' '}
                  <span className="text-emerald-500">
                    {match.totalRuns}/{match.wickets}
                  </span>
                  <span className="ml-2 text-base sm:text-lg font-medium text-slate-500 dark:text-slate-400">
                    ({match.overs} / {match.totalOvers} ov)
                  </span>
                </h2>
              </div>
            </div>

            <div className="flex flex-wrap gap-3">
              <div className="px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800/80 text-center">
                <div className="text-[11px] uppercase text-slate-500 dark:text-slate-400 font-semibold">CRR</div>
                <div className="text-lg font-bold text-slate-900 dark:text-white">{match.runRate.toFixed(2)}</div>
              </div>
              {match.targetScore != null && (
                <>
                  <div className="px-3.5 py-2 rounded-xl bg-amber-500/10 border border-amber-500/20 text-center">
                    <div className="text-[11px] uppercase text-amber-500 font-semibold flex items-center justify-center gap-1">
                      <Target className="w-3 h-3" /> Target
                    </div>
                    <div className="text-lg font-bold text-amber-500">{match.targetScore}</div>
                  </div>
                  <div className="px-3.5 py-2 rounded-xl bg-slate-100 dark:bg-slate-800/80 text-center">
                    <div className="text-[11px] uppercase text-slate-500 dark:text-slate-400 font-semibold">RRR</div>
                    <div className="text-lg font-bold text-slate-900 dark:text-white">
                      {match.requiredRunRate != null ? match.requiredRunRate.toFixed(2) : '—'}
                    </div>
                  </div>
                </>
              )}
            </div>
          </div>

          {/* Other Innings / Result Banner */}
          <div className="flex flex-wrap items-center justify-between gap-2 text-sm px-4 py-2.5 rounded-xl bg-slate-100/80 dark:bg-slate-800/50">
            <div className="flex items-center gap-4 text-slate-600 dark:text-slate-300">
              <span>
                <strong>{match.team1?.shortName}:</strong> {match.team1Runs}/{match.team1Wickets} ({match.team1Overs})
              </span>
              <span>
                <strong>{match.team2?.shortName}:</strong> {match.team2Runs}/{match.team2Wickets} ({match.team2Overs})
              </span>
            </div>
            {match.resultSummary && (
              <span className="inline-flex items-center gap-1.5 font-semibold text-emerald-500">
                <Trophy className="w-4 h-4" /> {match.resultSummary}
              </span>
            )}
          </div>

          {/* Crease Info */}
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div className="p-3 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950/50">
              <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1">
                <User className="w-3.5 h-3.5 text-emerald-500" /> Striker
              </div>
              <div className="font-semibold text-slate-900 dark:text-white mt-0.5 truncate">
                {match.currentBatsman || '—'} *
              </div>
            </div>
            <div className="p-3 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950/50">
              <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1">
                <User className="w-3.5 h-3.5 text-slate-400" /> Non-Striker
              </div>
              <div className="font-semibold text-slate-900 dark:text-white mt-0.5 truncate">
                {match.currentNonStriker || '—'}
              </div>
            </div>
            <div className="p-3 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950/50">
              <div className="text-xs text-slate-500 dark:text-slate-400 flex items-center gap-1">
                <Activity className="w-3.5 h-3.5 text-rose-500" /> Bowler
              </div>
              <div className="font-semibold text-slate-900 dark:text-white mt-0.5 truncate">
                {match.currentBowler || '—'}
              </div>
            </div>
          </div>
        </div>

        {/* Runs per Over Chart */}
        <div className="rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950/50 p-3 flex flex-col">
          <div className="text-xs font-semibold uppercase tracking-wider text-slate-500 dark:text-slate-400 mb-2">
            Runs per Over (Innings {match.currentInnings})
          </div>
          {chartData.length === 0 ? (
            <div className="flex-1 flex items-center justify-center text-xs text-slate-500 min-h-[140px]">
              Waiting for deliveries...
            </div>
          ) : (
            <div className="h-36 w-full">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={chartData}>
                  <XAxis dataKey="over" tick={{ fontSize: 11, fill: '#94a3b8' }} />
                  <YAxis tick={{ fontSize: 11, fill: '#94a3b8' }} width={24} />
                  <Tooltip
                    contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: 8, fontSize: 12 }}
                  />
                  <Bar dataKey="runs" fill="#10b981" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
