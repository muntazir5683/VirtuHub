import { useEffect, useState } from 'react';
import api from '../../api/client';

export default function ProgressPage() {
  const [today, setToday] = useState([]);
  const [progress, setProgress] = useState(null);
  const [devs, setDevs] = useState([]);
  const [selectedDev, setSelectedDev] = useState('');
  const [devHistory, setDevHistory] = useState([]);

  useEffect(() => {
    api.get('/daily-work/today').then((r) => setToday(r.data));
    api.get('/tasks/progress').then((r) => setProgress(r.data));
    api.get('/users/developers').then((r) => setDevs(r.data));
  }, []);

  useEffect(() => {
    if (!selectedDev) {
      setDevHistory([]);
      return;
    }
    api.get(`/daily-work/developer/${selectedDev}`).then((r) => setDevHistory(r.data));
  }, [selectedDev]);

  return (
    <div className="page">
      <header className="page-head">
        <h1>Progress tracking</h1>
        <p className="muted">Today&apos;s work from developers and overall project/task progress.</p>
      </header>

      {progress && (
        <div className="stat-row">
          <div className="stat"><span>Projects</span><strong>{progress.totalProjects}</strong></div>
          <div className="stat"><span>Tasks done</span><strong>{progress.completedTasks}/{progress.totalTasks}</strong></div>
          <div className="stat"><span>Overdue</span><strong>{progress.overdueTasks}</strong></div>
          <div className="stat"><span>Delayed/Stuck</span><strong>{progress.delayedOrStuckTasks}</strong></div>
        </div>
      )}

      <section className="panel">
        <h2>Today&apos;s work</h2>
        <ul className="list">
          {today.map((w) => (
            <li key={w.id}>
              <div>
                <strong>{w.developerName}</strong>
                <p>{w.summary}</p>
                <p className="muted">{w.projectName || 'No project'} · {w.taskTitle || 'No task'}</p>
              </div>
              <span>{w.hoursSpent != null ? `${w.hoursSpent}h` : '—'}</span>
            </li>
          ))}
          {today.length === 0 && <li className="muted">No developers logged work today.</li>}
        </ul>
      </section>

      <section className="panel">
        <h2>Project progress</h2>
        <table className="table">
          <thead>
            <tr><th>Project</th><th>Completed</th><th>Total</th><th>Overdue</th></tr>
          </thead>
          <tbody>
            {(progress?.projects || []).map((p) => (
              <tr key={p.projectId}>
                <td>{p.projectName}</td>
                <td>{p.completedTasks}</td>
                <td>{p.totalTasks}</td>
                <td>{p.overdueTasks}</td>
              </tr>
            ))}
            {(!progress || progress.projects.length === 0) && (
              <tr><td colSpan={4} className="muted">No project progress yet.</td></tr>
            )}
          </tbody>
        </table>
      </section>

      <section className="panel">
        <h2>Developer work history</h2>
        <label>
          Developer
          <select value={selectedDev} onChange={(e) => setSelectedDev(e.target.value)}>
            <option value="">Select…</option>
            {devs.map((d) => <option key={d.id} value={d.id}>{d.fullName}</option>)}
          </select>
        </label>
        <ul className="list">
          {devHistory.map((w) => (
            <li key={w.id}>
              <div>
                <strong>{w.workDate}</strong>
                <p>{w.summary}</p>
              </div>
              <span>{w.hoursSpent != null ? `${w.hoursSpent}h` : '—'}</span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}