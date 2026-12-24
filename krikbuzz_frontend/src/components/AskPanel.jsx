import { useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/auth';

const QUICK_QUESTIONS = [
  'Who is the top scorer?',
  'How many wickets have fallen?',
  'How many extras have been bowled?',
  'What will the weather be tomorrow?',
];

export function AskPanel({ matchId, onNavigate }) {
  const { isAuthenticated } = useAuth();
  const [question, setQuestion] = useState('');
  const [loading, setLoading] = useState(false);
  const [listening, setListening] = useState(false);
  const [error, setError] = useState('');
  const [history, setHistory] = useState([]);

  const SpeechRecognition =
    typeof window !== 'undefined'
      ? window.SpeechRecognition || window.webkitSpeechRecognition
      : null;

  async function submitQuestion(text) {
    const trimmed = text.trim();
    if (!trimmed || loading) {
      return;
    }
    setLoading(true);
    setError('');
    try {
      const res = await api.askMatch(matchId, trimmed);
      setHistory((prev) => [{ id: Date.now(), question: trimmed, answer: res.answer }, ...prev]);
      setQuestion('');
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  function handleVoice() {
    if (!SpeechRecognition || listening) {
      return;
    }
    const recognition = new SpeechRecognition();
    recognition.lang = 'en-IN';
    recognition.interimResults = false;
    recognition.onstart = () => setListening(true);
    recognition.onerror = () => setListening(false);
    recognition.onend = () => setListening(false);
    recognition.onresult = (event) => {
      const transcript = event.results?.[0]?.[0]?.transcript || '';
      if (transcript) {
        setQuestion(transcript);
        submitQuestion(transcript);
      }
    };
    recognition.start();
  }

  if (!isAuthenticated) {
    return (
      <section className="card" aria-label="Ask the match">
        <div className="card-header">
          <h2 className="card-title">Ask the Match</h2>
        </div>
        <div className="auth-gate">
          <p>Log in to ask grounded AI questions answered strictly from live match data.</p>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            onClick={() => onNavigate('/login')}
          >
            Log in to ask
          </button>
        </div>
      </section>
    );
  }

  return (
    <section className="card" aria-label="Ask the match">
      <div className="card-header">
        <div>
          <h2 className="card-title">Ask the Match</h2>
          <p className="card-sub">Grounded answers only â€” numbers are verified against live data</p>
        </div>
      </div>

      <div className="chip-row" aria-label="Suggested questions">
        {QUICK_QUESTIONS.map((q) => (
          <button
            key={q}
            type="button"
            className="suggestion-chip"
            disabled={loading}
            onClick={() => submitQuestion(q)}
          >
            {q}
          </button>
        ))}
      </div>

      <form
        className="ask-form"
        onSubmit={(e) => {
          e.preventDefault();
          submitQuestion(question);
        }}
      >
        <label htmlFor="ask-input" className="sr-only">
          Ask a question about the match
        </label>
        <input
          id="ask-input"
          type="text"
          className="input"
          placeholder="Ask about top scorer, wickets, oversâ€¦"
          maxLength={300}
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          disabled={loading}
        />
        {SpeechRecognition && (
          <button
            type="button"
            className={`btn btn-ghost ${listening ? 'mic-active' : ''}`}
            onClick={handleVoice}
            disabled={loading}
            title="Ask with voice"
            aria-label="Ask with voice"
          >
            {listening ? 'Listeningâ€¦' : 'Voice'}
          </button>
        )}
        <button type="submit" className="btn btn-primary" disabled={loading || !question.trim()}>
          {loading ? 'Thinkingâ€¦' : 'Ask'}
        </button>
      </form>

      {error && (
        <div className="inline-alert error" role="alert">
          {error}
        </div>
      )}

      {history.length === 0 ? (
        <div className="state-box compact">
          <p className="state-sub">Pick a suggestion above or type your own question.</p>
        </div>
      ) : (
        <ul className="qa-list" aria-live="polite">
          {history.map((item) => (
            <li key={item.id} className="qa-item">
              <p className="qa-q">{item.question}</p>
              <p className="qa-a">{item.answer}</p>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}
