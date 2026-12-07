import { useEffect, useMemo, useState } from 'react';
import api from '../../api/client';
import { apiErrorMessage } from '../../utils/apiError';
import { statusLabel } from '../../utils/status';

function todayIso() {
  return new Date().toISOString().slice(0, 10);
}

function currentYearMonth() {
  return new Date().toISOString().slice(0, 7);
}

function formatTime(iso) {
  if (!iso) return '—';
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

export default function AttendancePage() {
  const [devs, setDevs] = useState([]);
  const [date, setDate] = useState(todayIso());
  const [daily, setDaily] = useState([]);
  const [yearMonth, setYearMonth] = useState(currentYearMonth());
  const [developerId, setDeveloperId] = useState('');
  const [report, setReport] = useState(null);
  const [error, setError] = useState('');
  const [loadingReport, setLoadingReport] = useState(false);

  const loadDaily = async (d = date) => {
    try {
      const { data } = await api.get('/attendance/daily', { params: { date: d } });
      setDaily(data);
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not load team attendance'));
    }
  };

  useEffect(() => {
    api.get('/users/developers').then((r) => setDevs(r.data)).catch(() => {});
    loadDaily();
  }, []);

  const byUser = useMemo(() => {
    const map = new Map(daily.map((row) => [row.userId, row]));
    return map;
  }, [daily]);

  const generateReport = async () => {
    setLoadingReport(true);
    setError('');
    try {
      const { data } = await api.get('/attendance/report', {
        params: {
          yearMonth,
          developerId: developerId || undefined,
        },
      });
      setReport(data);
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not generate attendance report'));
    } finally {
      setLoadingReport(false);
    }
  };

  const downloadCsv = async () => {
    setError('');
    try {
      const res = await api.get('/attendance/report/csv', {
        params: {
          yearMonth,
          developerId: developerId || undefined,
        },
        responseType: 'blob',
      });
      const url = URL.createObjectURL(res.data);
      const a = document.createElement('a');
      a.href = url;
      a.download = `attendance-${yearMonth}.csv`;
      a.click();
      URL.revokeObjectURL(url);
    } catch (err) {
      setError(apiErrorMessage(err, 'CSV download failed'));
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Team attendance</h1>
        <p className="muted">Daily check-ins and monthly attendance reports.</p>
      </header>

      <section className="panel">
        <h2>Daily team view</h2>
        <div className="form-grid">
          <label>
            Date
            <input
              type="date"
              value={date}
              onChange={(e) => {
                setDate(e.target.value);
                loadDaily(e.target.value);
              }}
            />
          </label>
        </div>
        <table className="table">
          <thead>
            <tr>
              <th>Developer</th>
              <th>Availability</th>
              <th>Attendance</th>
              <th>Check in</th>
              <th>Check out</th>
              <th>Break</th>
              <th>Hours</th>
            </tr>
          </thead>
          <tbody>
            {devs.map((d) => {
              const row = byUser.get(d.id);
              return (
                <tr key={d.id}>
                  <td>{d.fullName}</td>
                  <td>
                    <span className={`pill status-${d.availabilityStatus}`}>
                      {statusLabel(d.availabilityStatus)}
                    </span>
                  </td>
                  <td>
                    {row ? (
                      <>
                        <span className={`pill status-${row.status}`}>{statusLabel(row.status)}</span>
                        {row.onBreak && <span className="pill status-ON_HOLD" style={{ marginLeft: '0.35rem' }}>On break</span>}
                      </>
                    ) : (
                      <span className="muted">No log</span>
                    )}
                  </td>
                  <td>{formatTime(row?.checkInAt)}</td>
                  <td>{formatTime(row?.checkOutAt)}</td>
                  <td>{row?.totalBreakMinutes != null ? `${row.totalBreakMinutes}m` : '—'}</td>
                  <td>{row?.hoursWorked != null ? row.hoursWorked : '—'}</td>
                </tr>
              );
            })}
            {devs.length === 0 && (
              <tr><td colSpan={7} className="muted">No developers yet.</td></tr>
            )}
          </tbody>
        </table>
      </section>

      <section className="panel">
        <h2>Monthly attendance report</h2>
        <div className="form-grid">
          <label>
            Month
            <input type="month" value={yearMonth} onChange={(e) => setYearMonth(e.target.value)} />
          </label>
          <label>
            Developer
            <select value={developerId} onChange={(e) => setDeveloperId(e.target.value)}>
              <option value="">All developers</option>
              {devs.map((d) => (
                <option key={d.id} value={d.id}>{d.fullName}</option>
              ))}
            </select>
          </label>
        </div>
        <div className="actions">
          <button type="button" className="btn primary" onClick={generateReport} disabled={loadingReport}>
            {loadingReport ? 'Generating…' : 'Generate report'}
          </button>
          <button type="button" className="btn secondary" onClick={downloadCsv}>
            Download CSV
          </button>
        </div>
        {error && <p className="error">{error}</p>}
      </section>

      {report && (
        <section className="panel">
          <h2>Summary · {report.yearMonth}</h2>
          <p className="muted">{report.from} → {report.to}</p>
          <table className="table">
            <thead>
              <tr>
                <th>Developer</th>
                <th>Present</th>
                <th>Late</th>
                <th>Half day</th>
                <th>Absent</th>
                <th>On leave</th>
                <th>Hours</th>
              </tr>
            </thead>
            <tbody>
              {report.developers.map((d) => (
                <tr key={d.developerId}>
                  <td>{d.developerName}</td>
                  <td>{d.present}</td>
                  <td>{d.late}</td>
                  <td>{d.halfDay}</td>
                  <td>{d.absent}</td>
                  <td>{d.onLeave}</td>
                  <td>{d.totalHours}</td>
                </tr>
              ))}
            </tbody>
          </table>

          {report.developers.map((d) => (
            <div key={`days-${d.developerId}`} style={{ marginTop: '1.25rem' }}>
              <h3>{d.developerName} · daily breakdown</h3>
              <table className="table">
                <thead>
                  <tr>
                    <th>Date</th>
                    <th>Status</th>
                    <th>In</th>
                    <th>Out</th>
                    <th>Hours</th>
                    <th>Source</th>
                  </tr>
                </thead>
                <tbody>
                  {d.days.map((day) => (
                    <tr key={`${d.developerId}-${day.date}`}>
                      <td>{day.date}</td>
                      <td><span className={`pill status-${day.status}`}>{statusLabel(day.status)}</span></td>
                      <td>{formatTime(day.checkInAt)}</td>
                      <td>{formatTime(day.checkOutAt)}</td>
                      <td>{day.hoursWorked != null ? day.hoursWorked : '—'}</td>
                      <td>{day.recorded ? 'Logged' : 'Inferred'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ))}
        </section>
      )}
    </div>
  );
}
