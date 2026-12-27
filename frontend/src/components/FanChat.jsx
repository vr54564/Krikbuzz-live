import { useState } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';
import { Send, ShieldAlert, MessageSquare } from 'lucide-react';

export default function FanChat({ matchId, messages = [] }) {
  const { isAuthenticated } = useAuth();
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [error, setError] = useState(null);

  const send = async (e) => {
    e.preventDefault();
    if (!text.trim()) return;
    setError(null);
    setSending(true);
    try {
      await api.post(`/api/matches/${matchId}/chat`, { text: text.trim() });
      setText('');
    } catch (err) {
      const status = err.response?.status;
      if (status === 422) {
        setError('Blocked by AI moderation: please keep chat respectful.');
      } else if (status === 429) {
        setError('Rate limit: max 5 messages every 10 seconds.');
      } else {
        setError(err.response?.data?.message || 'Failed to send message');
      }
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 flex flex-col h-[520px]">
      <div className="flex items-center justify-between mb-3">
        <h3 className="text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
          <MessageSquare className="w-4 h-4 text-emerald-500" /> Live Fan Chat
        </h3>
        <span className="text-[11px] text-slate-500">AI Moderated • 5 msg / 10s</span>
      </div>

      <div className="flex-1 overflow-y-auto space-y-2.5 pr-1 mb-3">
        {messages.length === 0 ? (
          <div className="h-full flex items-center justify-center text-sm text-slate-500">
            No messages yet. Start the conversation!
          </div>
        ) : (
          messages.map((m) => (
            <div
              key={m.id}
              className="p-2.5 rounded-xl bg-slate-50 dark:bg-slate-950/50 border border-slate-100 dark:border-slate-800/80"
            >
              <div className="flex items-center justify-between text-xs mb-0.5">
                <span className="font-semibold text-emerald-600 dark:text-emerald-400">{m.senderName}</span>
                <span className="text-slate-400 text-[10px]">
                  {m.createdAt ? new Date(m.createdAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : ''}
                </span>
              </div>
              <p className="text-sm text-slate-800 dark:text-slate-200 break-words">{m.text}</p>
            </div>
          ))
        )}
      </div>

      {error && (
        <div className="mb-2 px-3 py-2 rounded-lg bg-rose-500/15 text-rose-500 text-xs flex items-center gap-1.5">
          <ShieldAlert className="w-4 h-4 shrink-0" /> {error}
        </div>
      )}

      {!isAuthenticated ? (
        <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800/60 text-xs text-center">
          <Link to="/login" className="text-emerald-500 font-semibold hover:underline">
            Log in
          </Link>{' '}
          to join the live fan chat.
        </div>
      ) : (
        <form onSubmit={send} className="flex gap-2">
          <input
            type="text"
            value={text}
            onChange={(e) => setText(e.target.value)}
            maxLength={500}
            placeholder="Cheer for your team..."
            className="flex-1 px-3.5 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 focus:outline-none focus:ring-2 focus:ring-emerald-500"
          />
          <button
            type="submit"
            disabled={sending || !text.trim()}
            className="px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 disabled:opacity-50 text-white text-sm font-semibold inline-flex items-center gap-1.5"
          >
            <Send className="w-4 h-4" /> Send
          </button>
        </form>
      )}
    </div>
  );
}
