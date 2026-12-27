import { useEffect, useState } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Play, Square, SkipForward, RotateCcw, Plus, Shield, Users, Activity } from 'lucide-react';

export default function AdminDashboardPage() {
  const { isAdmin } = useAuth();
  const [users, setUsers] = useState([]);
  const [teams, setTeams] = useState([]);
  const [matches, setMatches] = useState([]);
  const [selectedMatch, setSelectedMatch] = useState('demo');
  const [balls, setBalls] = useState([]);
  const [chat, setChat] = useState([]);
  const [leaderboard, setLeaderboard] = useState([]);
  const [statusMsg, setStatusMsg] = useState(null);

  const [newMatch, setNewMatch] = useState({
    id: '',
    title: '',
    venue: '',
    team1Id: '',
    team2Id: '',
    totalOvers: 5,
    simulationActive: false,
  });

  const refreshAll = async () => {
    try {
      const [uRes, tRes, mRes] = await Promise.all([
        api.get('/api/admin/users'),
        api.get('/api/admin/teams'),
        api.get('/api/matches'),
      ]);
      setUsers(uRes.data);
      setTeams(tRes.data);
      setMatches(mRes.data);
      if (tRes.data.length >= 2 && !newMatch.team1Id) {
        setNewMatch((p) => ({ ...p, team1Id: tRes.data[0].id, team2Id: tRes.data[1].id }));
      }
    } catch {
      // ignore
    }
  };

  const loadMatchDetails = async (matchId) => {
    try {
      const [bRes, cRes, lRes] = await Promise.all([
        api.get(`/api/matches/${matchId}/balls?since=0`),
        api.get(`/api/admin/matches/${matchId}/chat`),
        api.get(`/api/matches/${matchId}/leaderboard`),
      ]);
      setBalls((bRes.data.balls || []).slice(-15).reverse());
      setChat(cRes.data || []);
      setLeaderboard(lRes.data || []);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    if (isAdmin) {
      refreshAll();
    }
  }, [isAdmin]);

  useEffect(() => {
    if (isAdmin && selectedMatch) {
      loadMatchDetails(selectedMatch);
    }
  }, [isAdmin, selectedMatch]);

  if (!isAdmin) {
    return (
      <div className="p-10 rounded-2xl border border-rose-500/30 bg-rose-500/10 text-center text-rose-500 font-semibold">
        Access Denied: Admin role required to view this dashboard.
      </div>
    );
  }

  const simulateAction = async (matchId, action) => {
    try {
      await api.post(`/api/matches/${matchId}/simulate`, { action });
      setStatusMsg(`Action "${action}" executed on match "${matchId}".`);
      await refreshAll();
      await loadMatchDetails(selectedMatch);
    } catch (err) {
      setStatusMsg(err.response?.data?.message || 'Simulation action failed');
    }
  };

  const handleCreateMatch = async (e) => {
    e.preventDefault();
    try {
      await api.post('/api/admin/matches', {
        ...newMatch,
        team1Id: Number(newMatch.team1Id),
        team2Id: Number(newMatch.team2Id),
        totalOvers: Number(newMatch.totalOvers),
      });
      setStatusMsg(`Created match "${newMatch.id}".`);
      setNewMatch((p) => ({ ...p, id: '', title: '', venue: '' }));
      await refreshAll();
    } catch (err) {
      setStatusMsg(err.response?.data?.message || 'Failed to create match');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-extrabold text-slate-900 dark:text-white flex items-center gap-2">
          <Shield className="w-6 h-6 text-amber-500" /> Admin Control Centre
        </h1>
        {statusMsg && (
          <span className="text-xs px-3 py-1.5 rounded-full bg-emerald-500/15 text-emerald-500 font-medium">
            {statusMsg}
          </span>
        )}
      </div>

      {/* Simulation Controls */}
      <section className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-4">
        <h2 className="text-base font-bold flex items-center gap-2">
          <Activity className="w-4 h-4 text-emerald-500" /> Match & Simulation Controls
        </h2>
        <div className="space-y-3">
          {matches.map((m) => (
            <div
              key={m.id}
              className="flex flex-wrap items-center justify-between gap-3 p-4 rounded-xl border border-slate-200 dark:border-slate-800 bg-slate-50 dark:bg-slate-950/40"
            >
              <div>
                <div className="font-bold text-slate-900 dark:text-white">
                  {m.title} <span className="text-xs font-mono text-slate-400">({m.id})</span>
                </div>
                <div className="text-xs text-slate-500">
                  Status: {m.status} • Score: {m.totalRuns}/{m.wickets} ({m.overs}) • Sim:{' '}
                  <strong className={m.simulationActive ? 'text-emerald-500' : 'text-slate-400'}>
                    {m.simulationActive ? 'RUNNING' : 'PAUSED'}
                  </strong>
                </div>
              </div>
              <div className="flex flex-wrap gap-2">
                <button
                  onClick={() => simulateAction(m.id, 'start')}
                  className="px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-semibold inline-flex items-center gap-1"
                >
                  <Play className="w-3.5 h-3.5" /> Start
                </button>
                <button
                  onClick={() => simulateAction(m.id, 'stop')}
                  className="px-3 py-1.5 rounded-lg bg-amber-600 hover:bg-amber-500 text-white text-xs font-semibold inline-flex items-center gap-1"
                >
                  <Square className="w-3.5 h-3.5" /> Stop
                </button>
                <button
                  onClick={() => simulateAction(m.id, 'step')}
                  className="px-3 py-1.5 rounded-lg bg-sky-600 hover:bg-sky-500 text-white text-xs font-semibold inline-flex items-center gap-1"
                >
                  <SkipForward className="w-3.5 h-3.5" /> Next Ball
                </button>
                <button
                  onClick={() => simulateAction(m.id, 'reset')}
                  className="px-3 py-1.5 rounded-lg bg-rose-600 hover:bg-rose-500 text-white text-xs font-semibold inline-flex items-center gap-1"
                >
                  <RotateCcw className="w-3.5 h-3.5" /> Reset
                </button>
                <button
                  onClick={() => setSelectedMatch(m.id)}
                  className="px-3 py-1.5 rounded-lg border border-slate-300 dark:border-slate-700 text-xs font-semibold"
                >
                  Inspect
                </button>
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Create Match + Users */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <form
          onSubmit={handleCreateMatch}
          className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3"
        >
          <h2 className="text-base font-bold flex items-center gap-2">
            <Plus className="w-4 h-4 text-emerald-500" /> Create New Match
          </h2>
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <input
              required
              placeholder="Match ID (e.g. aus-eng-t20)"
              value={newMatch.id}
              onChange={(e) => setNewMatch({ ...newMatch, id: e.target.value })}
              className="px-3 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950"
            />
            <input
              required
              placeholder="Match Title"
              value={newMatch.title}
              onChange={(e) => setNewMatch({ ...newMatch, title: e.target.value })}
              className="px-3 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950"
            />
            <input
              required
              placeholder="Venue"
              value={newMatch.venue}
              onChange={(e) => setNewMatch({ ...newMatch, venue: e.target.value })}
              className="px-3 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950"
            />
            <input
              type="number"
              min={2}
              max={50}
              value={newMatch.totalOvers}
              onChange={(e) => setNewMatch({ ...newMatch, totalOvers: e.target.value })}
              className="px-3 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950"
            />
            <select
              value={newMatch.team1Id}
              onChange={(e) => setNewMatch({ ...newMatch, team1Id: e.target.value })}
              className="px-3 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950"
            >
              {teams.map((t) => (
                <option key={t.id} value={t.id}>{t.name}</option>
              ))}
            </select>
            <select
              value={newMatch.team2Id}
              onChange={(e) => setNewMatch({ ...newMatch, team2Id: e.target.value })}
              className="px-3 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950"
            >
              {teams.map((t) => (
                <option key={t.id} value={t.id}>{t.name}</option>
              ))}
            </select>
          </div>
          <label className="flex items-center gap-2 text-xs text-slate-500">
            <input
              type="checkbox"
              checked={newMatch.simulationActive}
              onChange={(e) => setNewMatch({ ...newMatch, simulationActive: e.target.checked })}
            />
            Start simulation immediately
          </label>
          <button
            type="submit"
            className="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white text-sm font-semibold"
          >
            Create Match
          </button>
        </form>

        {/* Registered Users */}
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 space-y-3">
          <h2 className="text-base font-bold flex items-center gap-2">
            <Users className="w-4 h-4 text-sky-500" /> Registered Users ({users.length})
          </h2>
          <div className="max-h-60 overflow-y-auto space-y-2">
            {users.map((u) => (
              <div
                key={u.id}
                className="flex items-center justify-between text-xs px-3 py-2 rounded-lg bg-slate-50 dark:bg-slate-950/50 border border-slate-100 dark:border-slate-800"
              >
                <div>
                  <div className="font-semibold text-slate-800 dark:text-slate-200">{u.name}</div>
                  <div className="text-slate-500">{u.email}</div>
                </div>
                <span className={`px-2 py-0.5 rounded-full font-bold ${
                  u.role === 'ADMIN' ? 'bg-amber-500/15 text-amber-500' : 'bg-emerald-500/15 text-emerald-500'
                }`}>
                  {u.role}
                </span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Inspector: Balls, Chat, Leaderboard */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-bold mb-3">Recent Balls ({selectedMatch})</h3>
          <div className="max-h-64 overflow-y-auto space-y-1.5 text-xs">
            {balls.map((b) => (
              <div key={b.seq} className="p-2 rounded-lg bg-slate-50 dark:bg-slate-950/50">
                <strong>#{b.seq}</strong> ({b.over}.{b.ball}): {b.batsmanName} — {b.runs}r
                {b.wicket ? ' [WICKET]' : ''}
              </div>
            ))}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-bold mb-3">Fan Chat Monitor ({selectedMatch})</h3>
          <div className="max-h-64 overflow-y-auto space-y-1.5 text-xs">
            {chat.length === 0 ? (
              <div className="text-slate-500">No chat messages.</div>
            ) : (
              chat.map((c) => (
                <div key={c.id} className="p-2 rounded-lg bg-slate-50 dark:bg-slate-950/50">
                  <strong>{c.senderName}:</strong> {c.text}
                </div>
              ))
            )}
          </div>
        </div>

        <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5">
          <h3 className="text-sm font-bold mb-3">Leaderboard ({selectedMatch})</h3>
          <div className="max-h-64 overflow-y-auto space-y-1.5 text-xs">
            {leaderboard.length === 0 ? (
              <div className="text-slate-500">No predictions yet.</div>
            ) : (
              leaderboard.map((l) => (
                <div key={l.userId} className="flex justify-between p-2 rounded-lg bg-slate-50 dark:bg-slate-950/50">
                  <span>#{l.rank} {l.userName}</span>
                  <strong className="text-emerald-500">{l.totalPoints} pts</strong>
                </div>
              ))
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
