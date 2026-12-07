import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../../api/client';
import { statusLabel } from '../../utils/status';

export default function PmDashboard() {
  const [devs, setDevs] = useState([]);
  const [today, setToday] = useState([]);
  const [progress, setProgress] = useState(null);
  const [openFlags, setOpenFlags] = useState(0);
  const [attendanceToday, setAttendanceToday] = useState([]);

  useEffect(() => {
    Promise.all([
      api.get('/users/developers'),
      api.get('/daily-work/today'),
      api.get('/tasks/progress'),
      api.get('/flags'),
      api.get('/attendance/daily'),
    ]).then(([d, t, p, f, a]) => {
      setDevs(d.data);
      setToday(t.data);
      setProgress(p.data);
      setOpenFlags(f.data.filter((x) => !x.resolved).length);
      setAttendanceToday(a.data);
    }).catch(() => {});
  }, []);

  return (
    <div className="page">
      <header className="page-head">
        <h1>PM overview</h1>
        <p className="muted">Projects, deadlines, today&apos;s work, and flags.</p>
      </header>

      <div className="stat-row">
        <div className="stat"><span>Developers</span><strong>{devs.length}</strong></div>
        <div className="stat"><span>Tasks done</span><strong>{progress ? `${progress.completedTasks}/${progress.totalTasks}` : '—'}</strong></div>
        <div className="stat"><span>Today logs</span><strong>{today.length}</strong></div>
        <div className="stat"><span>Checked in</span><strong>{attendanceToday.length}</strong></div>
        <div className="stat"><span>Open flags</span><strong>{openFlags}</strong></div>
      </div>

      <section className="split">
        <div className="panel">
          <h2>Team status</h2>
          <ul className="list">
            {devs.map((d) => (
              <li key={d.id}>
                <span>
                  {d.fullName}
                  {d.specialization && <span className="pill pill-spec" style={{ marginLeft: '0.4rem' }}>{d.specialization}</span>}
                </span>
                <span className={`pill status-${d.availabilityStatus}`}>{statusLabel(d.availabilityStatus)}</span>
              </li>
            ))}
            {devs.length === 0 && <li className="muted">No developers yet.</li>}
          </ul>
          <div className="actions">
            <Link to="/pm/projects" className="btn secondary">Projects</Link>
            <Link to="/pm/progress" className="btn secondary">Progress</Link>
            <Link to="/pm/attendance" className="btn secondary">Attendance</Link>
          </div>
        </div>
        <div className="panel">
          <h2>Today&apos;s work</h2>
          <ul className="list">
            {today.slice(0, 5).map((w) => (
              <li key={w.id}>
                <div>
                  <strong>{w.developerName}</strong>
                  <p className="muted">{w.summary}</p>
                </div>
              </li>
            ))}
            {today.length === 0 && <li className="muted">No updates logged today.</li>}
          </ul>
          <Link to="/pm/progress" className="btn secondary">View all progress</Link>
        </div>
      </section>
    </div>
  );
}