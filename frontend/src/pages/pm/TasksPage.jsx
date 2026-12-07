import { useEffect, useState } from 'react';
import api from '../../api/client';

export default function TasksPage() {
  const [tasks, setTasks] = useState([]);
  const [projects, setProjects] = useState([]);
  const [form, setForm] = useState({
    title: '', description: '', projectId: '', assigneeId: '', deadline: '', status: 'TODO',
  });
  const [error, setError] = useState('');

  const selectedProject = projects.find((p) => String(p.id) === String(form.projectId));

  const load = () => {
    api.get('/tasks').then((r) => setTasks(r.data));
    api.get('/projects').then((r) => setProjects(r.data));
  };

  useEffect(() => { load(); }, []);

  const create = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/tasks', {
        ...form,
        projectId: Number(form.projectId),
        assigneeId: form.assigneeId ? Number(form.assigneeId) : null,
      });
      setForm({ title: '', description: '', projectId: '', assigneeId: '', deadline: '', status: 'TODO' });
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to create task');
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Tasks & deadlines</h1>
        <p className="muted">Create tasks, assign developers, set deadlines.</p>
      </header>

      <section className="panel">
        <h2>Create task</h2>
        <form className="stack" onSubmit={create}>
          <label>Title<input value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} required /></label>
          <label>Description<textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={2} /></label>
          <div className="form-grid">
            <label>
              Project
              <select value={form.projectId} onChange={(e) => setForm({ ...form, projectId: e.target.value, assigneeId: '' })} required>
                <option value="">Select…</option>
                {projects.map((p) => (
                  <option key={p.id} value={p.id}>
                    {p.name} · {(p.status || 'IN_PROGRESS').replaceAll('_', ' ')}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Assignee
              <select value={form.assigneeId} onChange={(e) => setForm({ ...form, assigneeId: e.target.value })}>
                <option value="">Unassigned</option>
                {(selectedProject?.developers || []).map((d) => (
                  <option key={d.id} value={d.id}>
                    {d.specialization ? `${d.fullName} (${d.specialization})` : d.fullName}
                  </option>
                ))}
              </select>
            </label>
            <label>Deadline<input type="date" value={form.deadline} onChange={(e) => setForm({ ...form, deadline: e.target.value })} required /></label>
          </div>
          {error && <p className="error">{error}</p>}
          <button className="btn primary" type="submit">Create task</button>
        </form>
      </section>

      <section className="panel">
        <h2>All tasks</h2>
        <table className="table">
          <thead>
            <tr><th>Title</th><th>Project</th><th>Assignee</th><th>Deadline</th><th>Status</th></tr>
          </thead>
          <tbody>
            {tasks.map((t) => (
              <tr key={t.id} className={t.overdue ? 'row-warn' : ''}>
                <td>{t.title}</td>
                <td>{t.projectName}</td>
                <td>{t.assigneeName || '—'}</td>
                <td>{t.deadline}{t.overdue ? ' ⚠' : ''}</td>
                <td><span className="pill">{t.status}</span></td>
              </tr>
            ))}
            {tasks.length === 0 && (
              <tr><td colSpan={5} className="muted">No tasks yet.</td></tr>
            )}
          </tbody>
        </table>
      </section>
    </div>
  );
}