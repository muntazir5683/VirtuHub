import { useEffect, useState } from 'react';
import api from '../../api/client';
import { statusLabel } from '../../utils/status';

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

export default function DailyWorkPage() {
  const [projects, setProjects] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [history, setHistory] = useState([]);
  const [form, setForm] = useState({
    workDate: todayIso(),
    summary: '',
    projectId: '',
    taskId: '',
    hoursSpent: '',
  });
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    api.get('/projects').then((r) => setProjects(r.data));
    api.get('/tasks').then((r) => setTasks(r.data));
    api.get('/daily-work/mine').then((r) => setHistory(r.data));
  };

  useEffect(() => { load(); }, []);

  const submit = async (e) => {
    e.preventDefault();
    setMsg('');
    setError('');
    try {
      await api.post('/daily-work', {
        workDate: form.workDate,
        summary: form.summary,
        projectId: form.projectId ? Number(form.projectId) : null,
        taskId: form.taskId ? Number(form.taskId) : null,
        hoursSpent: form.hoursSpent ? Number(form.hoursSpent) : null,
      });
      setMsg('Daily progress saved.');
      setForm((f) => ({ ...f, summary: '', hoursSpent: '' }));
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not save daily work');
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Today&apos;s work</h1>
        <p className="muted">Log daily progress — aaj kitna kaam kiya.</p>
      </header>

      <section className="panel">
        <form className="stack" onSubmit={submit}>
          <label>Date<input type="date" value={form.workDate} onChange={(e) => setForm({ ...form, workDate: e.target.value })} required /></label>
          <label>What did you work on?<textarea value={form.summary} onChange={(e) => setForm({ ...form, summary: e.target.value })} required rows={4} /></label>
          <div className="form-grid">
            <label>
              Project
              <select value={form.projectId} onChange={(e) => setForm({ ...form, projectId: e.target.value })}>
                <option value="">Optional…</option>
                {projects.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name} · {statusLabel(p.status || 'IN_PROGRESS')}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Task
              <select value={form.taskId} onChange={(e) => setForm({ ...form, taskId: e.target.value })}>
                <option value="">Optional…</option>
                {tasks.map((t) => <option key={t.id} value={t.id}>{t.title}</option>)}
              </select>
            </label>
            <label>Hours<input type="number" step="0.25" min="0" value={form.hoursSpent} onChange={(e) => setForm({ ...form, hoursSpent: e.target.value })} /></label>
          </div>
          {error && <p className="error">{error}</p>}
          {msg && <p className="success">{msg}</p>}
          <button className="btn primary" type="submit">Save progress</button>
        </form>
      </section>

      <section className="panel">
        <h2>Recent logs</h2>
        <ul className="list">
          {history.map((w) => (
            <li key={w.id}>
              <div>
                <strong>{w.workDate}</strong>
                <p>{w.summary}</p>
              </div>
              <span>{w.hoursSpent != null ? `${w.hoursSpent}h` : '—'}</span>
            </li>
          ))}
          {history.length === 0 && <li className="muted">No logs yet.</li>}
        </ul>
      </section>
    </div>
  );
}