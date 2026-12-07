import { useEffect, useState } from 'react';
import api from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { statusLabel } from '../../utils/status';

export default function LeaveQueriesPage() {
  const { user, refreshMe } = useAuth();
  const [queries, setQueries] = useState([]);
  const [date, setDate] = useState('');

  const load = () => {
    const params = date ? { date } : {};
    api.get('/leave-queries/inbox', { params }).then((r) => setQueries(r.data));
  };

  useEffect(() => { load(); }, [date]);

  const setMyStatus = async (status) => {
    await api.patch('/users/me/availability', { status });
    await refreshMe();
  };

  const reply = async (id) => {
    const pmReply = prompt('Your reply:');
    if (!pmReply) return;
    await api.patch(`/leave-queries/${id}/reply`, { pmReply, status: 'RESOLVED' });
    load();
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Leave query inbox</h1>
        <p className="muted">
          Separate section for queries submitted while you were On Leave. Handle them when you return.
        </p>
      </header>

      <section className="panel">
        <h2>Your availability</h2>
        <p>
          Current:{' '}
          <span className={`pill status-${user.availabilityStatus}`}>
            {statusLabel(user.availabilityStatus)}
          </span>
        </p>
        <p className="muted">Set yourself On Leave so developers can use the Leave Query Bot.</p>
        <div className="actions">
          <button type="button" className="btn secondary" onClick={() => setMyStatus('ACTIVE')}>Set Active</button>
          <button type="button" className="btn secondary" onClick={() => setMyStatus('ON_LEAVE')}>Set On Leave</button>
        </div>
      </section>

      <section className="panel">
        <label>
          Filter by day
          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} />
        </label>
        {date && <button type="button" className="btn ghost" onClick={() => setDate('')}>Clear</button>}
      </section>

      <section className="panel">
        <ul className="list">
          {queries.map((q) => (
            <li key={q.id}>
              <div>
                <strong>{q.subject}</strong>
                <p className="muted">{q.queryDate} · {q.developerName} · {q.status}</p>
                <p>{q.message}</p>
                {q.pmReply && <p className="success">Reply: {q.pmReply}</p>}
              </div>
              {q.status !== 'RESOLVED' && (
                <button type="button" className="btn tiny" onClick={() => reply(q.id)}>Reply</button>
              )}
            </li>
          ))}
          {queries.length === 0 && <li className="muted">No leave queries yet.</li>}
        </ul>
      </section>
    </div>
  );
}