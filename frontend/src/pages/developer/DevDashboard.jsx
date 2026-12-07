import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { apiErrorMessage } from '../../utils/apiError';
import { statusLabel } from '../../utils/status';

export default function DevDashboard() {
  const { user, refreshMe } = useAuth();
  const [tasks, setTasks] = useState([]);
  const [flags, setFlags] = useState([]);
  const [projects, setProjects] = useState([]);
  const [todayAtt, setTodayAtt] = useState(null);
  const [attMsg, setAttMsg] = useState('');
  const [attError, setAttError] = useState('');
  const [attBusy, setAttBusy] = useState(false);

  const loadAttendance = () => api.get('/attendance/today/me')
    .then((r) => setTodayAtt(r.data || null))
    .catch(() => setTodayAtt(null));

  useEffect(() => {
    refreshMe().catch(() => {});
    Promise.all([
      api.get('/tasks'),
      api.get('/flags/mine'),
      api.get('/projects'),
      loadAttendance(),
    ]).then(([t, f, p]) => {
      setTasks(t.data);
      setFlags(f.data.filter((x) => !x.resolved));
      setProjects(p.data);
    }).catch(() => {});
  }, []);

  const overdue = tasks.filter((t) => t.overdue).length;

  const onLeaveToday = user?.availabilityStatus === 'ON_LEAVE';

  const attendanceAction = async (path, successMsg) => {
    setAttBusy(true);
    setAttError('');
    setAttMsg('');
    try {
      const { data } = await api.post(path, {});
      setTodayAtt(data);
      setAttMsg(successMsg);
      await refreshMe().catch(() => {});
    } catch (err) {
      setAttError(apiErrorMessage(err, 'Attendance failed'));
    } finally {
      setAttBusy(false);
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Hello, {user.fullName}</h1>
        <p className="muted">
          Status:{' '}
          <span className={`pill status-${user.availabilityStatus}`}>{statusLabel(user.availabilityStatus)}</span>
          {user?.specialization && (
            <>
              {' · '}
              <span className="pill pill-spec">{user.specialization}</span>
            </>
          )}
        </p>
      </header>

      <div className="stat-row" style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))' }}>
        <div className="stat"><span>Assigned tasks</span><strong>{tasks.length}</strong></div>
        <div className="stat"><span>Overdue</span><strong>{overdue}</strong></div>
        <div className="stat"><span>Open flags</span><strong>{flags.length}</strong></div>
      </div>

      <section className="panel">
        <h2>Attendance</h2>
        {onLeaveToday && (
          <p className="error">On approved leave today — check-in is disabled.</p>
        )}
        <p className="muted">
          {todayAtt
            ? `${statusLabel(todayAtt.status)} · in ${todayAtt.checkInAt ? new Date(todayAtt.checkInAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'} · out ${todayAtt.checkOutAt ? new Date(todayAtt.checkOutAt).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : '—'}${todayAtt.onBreak ? ' · on break' : ''}${todayAtt.totalBreakMinutes ? ` · break ${todayAtt.totalBreakMinutes}m` : ''}${todayAtt.hoursWorked != null ? ` · ${todayAtt.hoursWorked}h` : ''}`
            : (onLeaveToday ? 'No attendance required while on leave.' : 'Not checked in yet today.')}
        </p>
        <div className="actions">
          <button
            type="button"
            className="btn primary"
            disabled={attBusy || onLeaveToday || Boolean(todayAtt?.checkInAt)}
            onClick={() => attendanceAction('/attendance/check-in', 'Checked in.')}
          >
            Check in
          </button>
          <button
            type="button"
            className="btn secondary"
            disabled={attBusy || !todayAtt?.checkInAt || Boolean(todayAtt?.checkOutAt) || Boolean(todayAtt?.onBreak)}
            onClick={() => attendanceAction('/attendance/break/start', 'Break started.')}
          >
            Take break
          </button>
          <button
            type="button"
            className="btn secondary"
            disabled={attBusy || !todayAtt?.onBreak || Boolean(todayAtt?.checkOutAt)}
            onClick={() => attendanceAction('/attendance/break/end', 'Break ended.')}
          >
            End break
          </button>
          <button
            type="button"
            className="btn secondary"
            disabled={attBusy || !todayAtt?.checkInAt || Boolean(todayAtt?.checkOutAt)}
            onClick={() => attendanceAction('/attendance/check-out', 'Checked out.')}
          >
            Check out
          </button>
          <Link to="/dev/attendance" className="btn ghost">History</Link>
        </div>
        {attError && <p className="error">{attError}</p>}
        {attMsg && <p className="success">{attMsg}</p>}
      </section>

      <section className="panel">
        <h2>My projects</h2>
        <ul className="list">
          {projects.map((p) => (
            <li key={p.id}>
              <span>{p.name}</span>
              <span className={`pill status-${p.status || 'IN_PROGRESS'}`}>
                {statusLabel(p.status || 'IN_PROGRESS')}
              </span>
            </li>
          ))}
          {projects.length === 0 && <li className="muted">No projects assigned yet.</li>}
        </ul>
      </section>

      <section className="split">
        <div className="panel">
          <h2>Today&apos;s work</h2>
          <p className="muted">Log aaj kitna kaam kiya for your PM.</p>
          <Link to="/dev/daily-work" className="btn primary">Log progress</Link>
        </div>
        <div className="panel">
          <h2>Open flags</h2>
          <ul className="list">
            {flags.slice(0, 3).map((f) => (
              <li key={f.id}>
                <div>
                  <strong>{f.type}</strong>
                  <p className="muted">{f.reason}</p>
                </div>
              </li>
            ))}
            {flags.length === 0 && <li className="muted">No open flags.</li>}
          </ul>
          <Link to="/dev/flags" className="btn secondary">View flags</Link>
        </div>
      </section>
    </div>
  );
}