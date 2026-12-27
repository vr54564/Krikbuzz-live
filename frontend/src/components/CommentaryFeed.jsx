export default function CommentaryFeed({ balls = [] }) {
  const ordered = [...balls].sort((a, b) => b.seq - a.seq);

  const badgeForBall = (b) => {
    if (b.wicket) return { label: 'W', cls: 'bg-rose-600 text-white' };
    if (b.extraType === 'WIDE') return { label: 'WD', cls: 'bg-amber-500 text-slate-950' };
    if (b.extraType === 'NO_BALL') return { label: 'NB', cls: 'bg-amber-500 text-slate-950' };
    if (b.runs === 6) return { label: '6', cls: 'bg-purple-600 text-white' };
    if (b.runs === 4) return { label: '4', cls: 'bg-emerald-600 text-white' };
    return { label: String(b.runs), cls: 'bg-slate-200 dark:bg-slate-800 text-slate-800 dark:text-slate-200' };
  };

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
      <div className="flex items-center justify-between mb-4">
        <h3 className="text-base font-bold text-slate-900 dark:text-white">Ball-by-Ball Commentary</h3>
        <span className="text-xs text-slate-500 dark:text-slate-400">{ordered.length} deliveries</span>
      </div>

      {ordered.length === 0 ? (
        <div className="py-12 text-center text-sm text-slate-500 dark:text-slate-400">
          No deliveries yet. Waiting for the next ball...
        </div>
      ) : (
        <div className="space-y-3 max-h-[480px] overflow-y-auto pr-1">
          {ordered.map((b) => {
            const badge = badgeForBall(b);
            return (
              <div
                key={`${b.seq}-${b.innings}-${b.over}-${b.ball}`}
                className="flex items-start gap-3 p-3 rounded-xl border border-slate-100 dark:border-slate-800/80 bg-slate-50/70 dark:bg-slate-950/40"
              >
                <div className="flex flex-col items-center min-w-[44px]">
                  <span className={`w-9 h-9 rounded-full flex items-center justify-center text-xs font-extrabold ${badge.cls}`}>
                    {badge.label}
                  </span>
                  <span className="text-[11px] font-mono text-slate-500 mt-1">
                    {b.over}.{b.ball}
                  </span>
                </div>
                <div className="flex-1 min-w-0">
                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500 dark:text-slate-400 mb-1">
                    <span className="font-semibold text-slate-700 dark:text-slate-200">
                      Inn {b.innings} • {b.bowlerName} to {b.batsmanName}
                    </span>
                    <span className="font-mono">
                      Score: {b.totalRuns}/{b.totalWickets} (#{b.seq})
                    </span>
                  </div>
                  <p className="text-sm text-slate-800 dark:text-slate-200 leading-relaxed">
                    {b.commentary}
                  </p>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
