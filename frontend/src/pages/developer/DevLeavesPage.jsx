import { useEffect, useState } from 'react';
import api from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { statusLabel } from '../../utils/status';

export default function DevLeavesPage() {
  const { user } = useAuth();
  const [leaves, setLeaves] = useState([]);
  const [form, setForm] = useState({ startDate: '', endDate: '', reason: '' });
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');

  const load = () => api.get('/leaves/mine').then((r) => setLeaves(r.data));

  useEffect(() => { load(); }, []);

  const apply = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await api.post('/leaves', form);
      setForm({ startDate: '', endDate: '', reason: '' });
      setMsg('Leave request submitted to your PM.');
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not submit leave request');
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Apply for leave</h1>
        <p className="muted">
          Current status:{' '}
          <span className={`pill status-${user.availabilityStatus}`}>
            {statusLabel(user.availabilityStatus)}
          </span>
          {' '}— approved leave will set you to On Leave.
        </p>
      </header>

      <section className="panel">
        <form className="stack" onSubmit={apply}>
          <div className="form-grid">
            <label>
              Start date
              <input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} required />
            </label>
            <label>
              End date
              <input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} required />
            </label>
          </div>
          <label>
            Reason
            <textarea value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} required rows={3} />
          </label>
          {error && <p className="error">{error}</p>}
          {msg && <p className="success">{msg}</p>}
          <button className="btn primary" type="submit">Submit leave request</button>
        </form>
      </section>

      <section className="panel">
        <h2>Your leave history</h2>
        <table className="table">
          <thead>
            <tr>
              <th>Dates</th>
              <th>Reason</th>
              <th>Status</th>
              <th>PM note</th>
            </tr>
          </thead>
          <tbody>
            {leaves.map((l) => (
              <tr key={l.id}>
                <td>{l.startDate} → {l.endDate}</td>
                <td>{l.reason}</td>
                <td><span className="pill">{l.status}</span></td>
                <td>{l.pmResponse || '—'}</td>
              </tr>
            ))}
            {leaves.length === 0 && (
              <tr>
                <td colSpan={4} className="muted">No leave requests yet.</td>
              </tr>
            )}
          </tbody>
        </table>
      </section>
    </div>
  );
}
