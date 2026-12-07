import { useState } from 'react';
import api from '../../api/client';

const periods = ['DAILY', 'WEEKLY', 'MONTHLY'];

export default function ReportsPage() {
  const [period, setPeriod] = useState('DAILY');
  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const generate = async (p = period) => {
    setLoading(true);
    setError('');
    try {
      const { data } = await api.get(`/reports/${p}`);
      setReport(data);
      setPeriod(p);
    } catch (err) {
      setError(err.response?.data?.message || 'Could not generate report');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Report chatbot</h1>
        <p className="muted">Ask for Daily, Weekly, or Monthly progress reports from live database data.</p>
      </header>

      <section className="panel">
        <div className="actions">
          {periods.map((p) => (
            <button
              key={p}
              type="button"
              className={`btn ${period === p && report ? 'primary' : 'secondary'}`}
              onClick={() => generate(p)}
              disabled={loading}
            >
              {p}
            </button>
          ))}
        </div>
        {error && <p className="error">{error}</p>}
      </section>

      {report && (
        <section className="panel">
          <h2>{report.period} report</h2>
          <p className="muted">{report.from} → {report.to}</p>
          <p>{report.summary}</p>
          <div className="stat-row">
            <div className="stat"><span>Tasks</span><strong>{report.completedTasks}/{report.totalTasks}</strong></div>
            <div className="stat"><span>Delayed</span><strong>{report.delayedTasks}</strong></div>
            <div className="stat"><span>Work logs</span><strong>{report.dailyWorkEntries}</strong></div>
            <div className="stat"><span>Hours</span><strong>{report.totalHoursLogged.toFixed(1)}</strong></div>
          </div>
          <table className="table">
            <thead>
              <tr><th>Developer</th><th>Assigned</th><th>Done</th><th>Logs</th><th>Hours</th><th>Open flags</th></tr>
            </thead>
            <tbody>
              {report.developerProgress.map((d) => (
                <tr key={d.developerId}>
                  <td>{d.developerName}</td>
                  <td>{d.tasksAssigned}</td>
                  <td>{d.tasksDone}</td>
                  <td>{d.workEntries}</td>
                  <td>{d.hoursLogged.toFixed(1)}</td>
                  <td>{d.openFlags}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </div>
  );
}