import { useEffect, useState } from 'react';
import api from '../../api/client';

export default function LeaveQueryBotPage() {
  const [pmOnLeave, setPmOnLeave] = useState(false);
  const [queries, setQueries] = useState([]);
  const [form, setForm] = useState({ subject: '', message: '' });
  const [error, setError] = useState('');

  const load = () => {
    api.get('/leave-queries/pm-status').then((r) => setPmOnLeave(r.data.pmOnLeave));
    api.get('/leave-queries/mine').then((r) => setQueries(r.data));
  };

  useEffect(() => { load(); }, []);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/leave-queries', form);
      setForm({ subject: '', message: '' });
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not submit query');
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>PM Leave Query Bot</h1>
        <p className="muted">
          While your PM is On Leave, tell your queries to this bot. The PM handles them in a separate inbox when back.
        </p>
      </header>

      <section className="panel">
        <p>
          Bot status:{' '}
          <span className={`pill ${pmOnLeave ? 'status-ON_LEAVE' : 'status-INACTIVE'}`}>
            {pmOnLeave ? 'AVAILABLE (PM on leave)' : 'UNAVAILABLE (PM is active)'}
          </span>
        </p>
        {pmOnLeave ? (
          <form className="stack" onSubmit={submit}>
            <label>Subject<input value={form.subject} onChange={(e) => setForm({ ...form, subject: e.target.value })} required /></label>
            <label>Message<textarea value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} required rows={4} /></label>
            {error && <p className="error">{error}</p>}
            <button className="btn primary" type="submit">Submit to leave bot</button>
          </form>
        ) : (
          <p className="muted">Contact your PM directly while they are Active. This bot unlocks only when PM status is On Leave.</p>
        )}
      </section>

      <section className="panel">
        <h2>Your queries</h2>
        <ul className="list">
          {queries.map((q) => (
            <li key={q.id}>
              <div>
                <strong>{q.subject}</strong>
                <p className="muted">{q.queryDate} · {q.status}</p>
                <p>{q.message}</p>
                {q.pmReply && <p className="success">PM: {q.pmReply}</p>}
              </div>
            </li>
          ))}
          {queries.length === 0 && <li className="muted">No queries submitted.</li>}
        </ul>
      </section>
    </div>
  );
}