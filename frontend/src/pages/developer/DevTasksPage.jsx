import { useEffect, useState } from 'react';
import api from '../../api/client';

const statuses = ['TODO', 'IN_PROGRESS', 'DONE', 'STUCK'];

export default function DevTasksPage() {
  const [tasks, setTasks] = useState([]);

  const load = () => api.get('/tasks').then((r) => setTasks(r.data));
  useEffect(() => { load(); }, []);

  const updateStatus = async (id, status) => {
    await api.patch(`/tasks/${id}/status`, { status });
    load();
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>My tasks</h1>
        <p className="muted">Assigned tasks and deadlines.</p>
      </header>
      <section className="panel">
        <table className="table">
          <thead>
            <tr><th>Title</th><th>Project</th><th>Deadline</th><th>Status</th></tr>
          </thead>
          <tbody>
            {tasks.map((t) => (
              <tr key={t.id} className={t.overdue ? 'row-warn' : ''}>
                <td>{t.title}<div className="muted">{t.description}</div></td>
                <td>{t.projectName}</td>
                <td>{t.deadline}{t.overdue ? ' ⚠' : ''}</td>
                <td>
                  <select value={t.status} onChange={(e) => updateStatus(t.id, e.target.value)}>
                    {statuses.map((s) => <option key={s} value={s}>{s}</option>)}
                    {t.status === 'DELAYED' && <option value="DELAYED">DELAYED</option>}
                  </select>
                </td>
              </tr>
            ))}
            {tasks.length === 0 && (
              <tr><td colSpan={4} className="muted">No tasks assigned.</td></tr>
            )}
          </tbody>
        </table>
      </section>
    </div>
  );
}