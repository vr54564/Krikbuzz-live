import { useState } from 'react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { Link } from 'react-router-dom';
import { Bot, Send } from 'lucide-react';

const QUICK_QUESTIONS = [
  'Who is the top scorer?',
  'What is the current score?',
  'How many wickets have fallen?',
  'What is the current run rate?',
  'How many runs are required?',
  'Which team is leading?',
];

export default function AskMatchChat({ matchId }) {
  const { isAuthenticated } = useAuth();
  const [question, setQuestion] = useState('');
  const [history, setHistory] = useState([]);
  const [loading, setLoading] = useState(false);

  const ask = async (q) => {
    const query = (q || question).trim();
    if (!query || loading) return;
    setQuestion('');
    setHistory((prev) => [...prev, { role: 'user', text: query }]);
    setLoading(true);
    try {
      const { data } = await api.post(`/api/matches/${matchId}/ask`, { question: query });
      setHistory((prev) => [...prev, { role: 'ai', text: data.answer }]);
    } catch (err) {
      setHistory((prev) => [
        ...prev,
        { role: 'ai', text: err.response?.data?.message || 'Unable to answer right now.' },
      ]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="rounded-2xl border border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 p-5 flex flex-col h-[520px]">
      <div className="flex items-center justify-between mb-3">
        <h3 className="text-base font-bold text-slate-900 dark:text-white flex items-center gap-2">
          <Bot className="w-4 h-4 text-purple-500" /> Ask the Match (AI)
        </h3>
        <span className="text-[11px] text-slate-500">Grounded in live DB stats</span>
      </div>

      <div className="flex flex-wrap gap-1.5 mb-3">
        {QUICK_QUESTIONS.map((q) => (
          <button
            key={q}
            disabled={!isAuthenticated || loading}
            onClick={() => ask(q)}
            className="text-xs px-2.5 py-1 rounded-full border border-slate-200 dark:border-slate-700 hover:border-purple-500 text-slate-600 dark:text-slate-300 disabled:opacity-50 transition"
          >
            {q}
          </button>
        ))}
      </div>

      <div className="flex-1 overflow-y-auto space-y-2.5 pr-1 mb-3">
        {history.length === 0 ? (
          <div className="h-full flex items-center justify-center text-sm text-slate-500 text-center px-4">
            Ask any question about the live match. Answers are strictly grounded in recorded ball-by-ball data.
          </div>
        ) : (
          history.map((item, idx) => (
            <div
              key={idx}
              className={`p-3 rounded-xl text-sm ${
                item.role === 'user'
                  ? 'ml-8 bg-purple-600 text-white'
                  : 'mr-8 bg-slate-100 dark:bg-slate-800 text-slate-800 dark:text-slate-200'
              }`}
            >
              {item.text}
            </div>
          ))
        )}
        {loading && (
          <div className="mr-8 p-3 rounded-xl bg-slate-100 dark:bg-slate-800 text-xs text-slate-400 animate-pulse">
            Analyzing match data...
          </div>
        )}
      </div>

      {!isAuthenticated ? (
        <div className="p-3 rounded-xl bg-slate-100 dark:bg-slate-800/60 text-xs text-center">
          <Link to="/login" className="text-purple-500 font-semibold hover:underline">
            Log in
          </Link>{' '}
          to ask the AI Match Assistant.
        </div>
      ) : (
        <form
          onSubmit={(e) => {
            e.preventDefault();
            ask();
          }}
          className="flex gap-2"
        >
          <input
            type="text"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="Ask about top scorer, run rate, target..."
            className="flex-1 px-3.5 py-2 rounded-xl text-sm border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 focus:outline-none focus:ring-2 focus:ring-purple-500"
          />
          <button
            type="submit"
            disabled={loading || !question.trim()}
            className="px-4 py-2 rounded-xl bg-purple-600 hover:bg-purple-500 disabled:opacity-50 text-white text-sm font-semibold inline-flex items-center gap-1.5"
          >
            <Send className="w-4 h-4" /> Ask
          </button>
        </form>
      )}
    </div>
  );
}
