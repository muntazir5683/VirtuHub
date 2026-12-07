import { useEffect, useState } from 'react';
import api from '../../api/client';

const TYPES = [
  { value: 'DELAYED', label: 'Delayed' },
  { value: 'STUCK', label: 'Stuck' },
  { value: 'ISSUE_PRONE', label: 'Issue-prone' },
];

export default function FlagsPage() {
  const [flags, setFlags] = useState([]);
  const [devs, setDevs] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [form, setForm] = useState({ type: 'DELAYED', reason: '', developerId: '', taskId: '' });
  const [error, setError] = useState('');

  const load = () => {
    api.get('/flags').then((r) => setFlags(r.data));
    api.get('/users/developers').then((r) => setDevs(r.data));
    api.get('/tasks').then((r) => setTasks(r.data));
  };

  useEffect(() => { load(); }, []);

  const raise = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/flags', {
        type: form.type,
        reason: form.reason,
        developerId: form.developerId ? Number(form.developerId) : null,
        taskId: form.taskId ? Number(form.taskId) : null,
      });
      setForm({ type: 'DELAYED', reason: '', developerId: '', taskId: '' });
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to raise flag');
    }
  };

  const resolve = async (id) => {
    await api.patch(`/flags/${id}/resolve`);
    load();
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Flags</h1>
        <p className="muted">Flag delayed, stuck, or issue-prone tasks/developers with a clear reason.</p>
      </header>

      <section className="panel">
        <h2>Raise flag</h2>
        <form className="stack" onSubmit={raise}>
          <label>
            Type
            <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
              {TYPES.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
            </select>
          </label>
          <div className="form-grid">
            <label>
              Developer
              <select value={form.developerId} onChange={(e) => setForm({ ...form, developerId: e.target.value })}>
                <option value="">Optional…</option>
                {devs.map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
              </select>
            </label>
            <label>
              Task
              <select value={form.taskId} onChange={(e) => setForm({ ...form, taskId: e.target.value })}>
                <option value="">Optional…</option>
                {tasks.map((t) => <option key={t.id} value={t.id}>{t.title}</option>)}
              </select>
            </label>
          </div>
          <label>Reason<textarea value={form.reason} onChange={(e) => setForm({ ...form, reason: e.target.value })} required rows={3} /></label>
          {error && <p className="error">{error}</p>}
          <button className="btn primary" type="submit">Raise flag</button>
        </form>
      </section>

      <section className="panel">
        <h2>All flags</h2>
        <ul className="list">
          {flags.map((f) => (
            <li key={f.id}>
              <div>
                <strong>{f.type}</strong> — {f.developerName || 'Task only'}
                {f.taskTitle && <span className="muted"> · {f.taskTitle}</span>}
                <p>{f.reason}</p>
              </div>
              {f.resolved ? (
                <span className="pill">RESOLVED</span>
              ) : (
                <button type="button" className="btn tiny" onClick={() => resolve(f.id)}>Resolve</button>
              )}
            </li>
          ))}
          {flags.length === 0 && <li className="muted">No flags raised.</li>}
        </ul>
      </section>
    </div>
  );
}