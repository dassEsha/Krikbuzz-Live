import { useEffect, useRef, useState } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/auth';
import { formatTime } from '../utils/cricket';

export function ChatPanel({ matchId, messages, loading, error: loadError, onNavigate }) {
  const { isAuthenticated, user } = useAuth();
  const [text, setText] = useState('');
  const [sending, setSending] = useState(false);
  const [sendError, setSendError] = useState('');
  const listEndRef = useRef(null);

  useEffect(() => {
    listEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' });
  }, [messages.length]);

  async function handleSend(e) {
    e.preventDefault();
    const trimmed = text.trim();
    if (!trimmed || sending) {
      return;
    }

    setSending(true);
    setSendError('');
    try {
      await api.postChat(matchId, trimmed);
      setText('');
    } catch (err) {
      if (err.status === 422) {
        setSendError('Message blocked by AI chat moderation. Please keep chat respectful.');
      } else if (err.message.toLowerCase().includes('rate limit')) {
        setSendError('Slow down - maximum 5 messages every 10 seconds.');
      } else {
        setSendError(err.message);
      }
    } finally {
      setSending(false);
    }
  }

  if (!isAuthenticated) {
    return (
      <section className="card" aria-label="Fan chat">
        <div className="card-header">
          <div>
            <h2 className="card-title">Fan Chat</h2>
            <p className="card-sub">Realtime · AI-moderated</p>
          </div>
        </div>
        <div className="auth-gate">
          <p>Log in to read the conversation and cheer live with other fans.</p>
          <button
            type="button"
            className="btn btn-primary btn-sm"
            onClick={() => onNavigate('/login')}
          >
            Log in to chat
          </button>
        </div>
      </section>
    );
  }

  return (
    <section className="card chat-card" aria-label="Fan chat">
      <div className="card-header">
        <div>
          <h2 className="card-title">Fan Chat</h2>
          <p className="card-sub">Realtime - AI-moderated - Max 5 msgs / 10s</p>
        </div>
      </div>

      <div className="chat-messages" role="log" aria-live="polite" aria-label="Chat messages">
        {loading && messages.length === 0 ? (
          <div className="state-box compact">
            <div className="spinner" aria-hidden="true" />
            <p>Loading messages...</p>
          </div>
        ) : loadError ? (
          <div className="inline-alert error" role="alert">
            {loadError}
          </div>
        ) : messages.length === 0 ? (
          <div className="state-box compact">
            <p className="state-title">No messages yet</p>
            <p className="state-sub">Say hi and react to the live match.</p>
          </div>
        ) : (
          messages.map((m) => {
            const isMine = user && Number(user.id) === Number(m.userId);
            return (
              <div key={m.id} className={`chat-bubble ${isMine ? 'mine' : ''}`}>
                <div className="chat-meta">
                  <strong>{isMine ? 'You' : m.name || 'Fan'}</strong>
                  <span>{formatTime(m.createdAt)}</span>
                </div>
                <p>{m.text}</p>
              </div>
            );
          })
        )}
        <div ref={listEndRef} />
      </div>

      {sendError && (
        <div className="inline-alert error" role="alert">
          {sendError}
        </div>
      )}

      <form onSubmit={handleSend} className="chat-form">
        <label htmlFor="chat-input" className="sr-only">
          Chat message
        </label>
        <input
          id="chat-input"
          type="text"
          className="input"
          placeholder="React to the match..."
          maxLength={500}
          value={text}
          onChange={(e) => setText(e.target.value)}
          disabled={sending}
        />
        <button type="submit" className="btn btn-primary" disabled={sending || !text.trim()}>
          {sending ? '...' : 'Send'}
        </button>
      </form>
    </section>
  );
}
