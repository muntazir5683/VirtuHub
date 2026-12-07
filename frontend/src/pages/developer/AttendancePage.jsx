import { useEffect, useState } from 'react';
import api from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { apiErrorMessage } from '../../utils/apiError';
import { statusLabel } from '../../utils/status';

function formatTime(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

export default function AttendancePage() {
  const { user, refreshMe } = useAuth();
  const [today, setToday] = useState(null);
  const [history, setHistory] = useState([]);
  const [notes, setNotes] = useState('');
  const [msg, setMsg] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const onLeaveToday = user?.availabilityStatus === 'ON_LEAVE';

  const load = async () => {
    try {
      await refreshMe().catch(() => {});
      const [t, h] = await Promise.all([
        api.get('/attendance/today/me'),
        api.get('/attendance/mine'),
      ]);
      setToday(t.data || null);
      setHistory(h.data);
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not load attendance'));
    }
  };

  useEffect(() => { load(); }, []);

  const act = async (path, successMsg) => {
    setBusy(true);
    setError('');
    setMsg('');
    try {
      const { data } = await api.post(path, notes.trim() ? { notes } : {});
      setToday(data);
      setMsg(successMsg);
      setNotes('');
      const hist = await api.get('/attendance/mine');
      setHistory(hist.data);
      await refreshMe().catch(() => {});
    } catch (err) {
      setError(apiErrorMessage(err, 'Attendance action failed'));
    } finally {
      setBusy(false);
    }
  };

  const checkedIn = Boolean(today?.checkInAt);
  const checkedOut = Boolean(today?.checkOutAt);
  const onBreak = Boolean(today?.onBreak);

  return (
    <div className="page">
      <header className="page-head">
        <h1>Attendance</h1>
        <p className="muted">Check in / out, take breaks, and review recent days.</p>
      </header>

      <section className="panel">
        <h2>Today</h2>
        {onLeaveToday && (
          <p className="error">You are on approved leave today — check-in is disabled until leave ends.</p>
        )}
        {today ? (
          <p>
            <span className={`pill status-${today.status}`}>{statusLabel(today.status)}</span>
            {' · '}In {formatTime(today.checkInAt)}
            {' · '}Out {formatTime(today.checkOutAt)}
            {today.onBreak && <>{' · '}<span className="pill status-ON_HOLD">On break</span></>}
            {today.totalBreakMinutes > 0 && ` · break ${today.totalBreakMinutes}m`}
            {today.hoursWorked != null && ` · ${today.hoursWorked}h worked`}
          </p>
        ) : (
          <p className="muted">{onLeaveToday ? 'On leave — no attendance required.' : 'Not checked in yet.'}</p>
        )}
        <label>
          Notes (optional)
          <input value={notes} onChange={(e) => setNotes(e.target.value)} maxLength={1000} />
        </label>
        <div className="actions">
          <button
            type="button"
            className="btn primary"
            disabled={busy || onLeaveToday || checkedIn}
            onClick={() => act('/attendance/check-in', 'Checked in.')}
          >
            Check in
          </button>
          <button
            type="button"
            className="btn secondary"
            disabled={busy || !checkedIn || checkedOut || onBreak}
            onClick={() => act('/attendance/break/start', 'Break started.')}
          >
            Take break
          </button>
          <button
            type="button"
            className="btn secondary"
            disabled={busy || !onBreak || checkedOut}
            onClick={() => act('/attendance/break/end', 'Break ended.')}
          >
            End break
          </button>
          <button
            type="button"
            className="btn secondary"
            disabled={busy || !checkedIn || checkedOut}
            onClick={() => act('/attendance/check-out', 'Checked out.')}
          >
            Check out
          </button>
        </div>
        {error && <p className="error">{error}</p>}
        {msg && <p className="success">{msg}</p>}
      </section>

      <section className="panel">
        <h2>History</h2>
        <table className="table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Status</th>
              <th>In</th>
              <th>Out</th>
              <th>Break</th>
              <th>Hours</th>
              <th>Notes</th>
            </tr>
          </thead>
          <tbody>
            {history.map((row) => (
              <tr key={row.id}>
                <td>{row.attendanceDate}</td>
                <td><span className={`pill status-${row.status}`}>{statusLabel(row.status)}</span></td>
                <td>{formatTime(row.checkInAt)}</td>
                <td>{formatTime(row.checkOutAt)}</td>
                <td>{row.totalBreakMinutes != null ? `${row.totalBreakMinutes}m` : '—'}</td>
                <td>{row.hoursWorked != null ? row.hoursWorked : '—'}</td>
                <td>{row.notes || '—'}</td>
              </tr>
            ))}
            {history.length === 0 && (
              <tr><td colSpan={7} className="muted">No attendance records yet.</td></tr>
            )}
          </tbody>
        </table>
      </section>
    </div>
  );
}
