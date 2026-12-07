import { useEffect, useState } from 'react';
import api from '../../api/client';
import { statusLabel } from '../../utils/status';

export default function LeavesPage() {
  const [leaves, setLeaves] = useState([]);
  const [devs, setDevs] = useState([]);

  const load = () => {
    api.get('/leaves/team').then((r) => setLeaves(r.data));
    api.get('/users/developers').then((r) => setDevs(r.data));
  };

  useEffect(() => { load(); }, []);

  const review = async (id, status) => {
    const pmResponse = prompt(`Optional note for ${status === 'APPROVED' ? 'approval' : 'rejection'}:`) || '';
    await api.patch(`/leaves/${id}/review`, { status, pmResponse });
    load();
  };

  const statusByDev = Object.fromEntries(devs.map((d) => [d.id, d.availabilityStatus]));

  return (
    <div className="page">
      <header className="page-head">
        <h1>Leave requests</h1>
        <p className="muted">
          Approve or reject leave. Approving sets the developer&apos;s status to On Leave.
        </p>
      </header>

      <section className="panel">
        <table className="table">
          <thead>
            <tr>
              <th>Developer</th>
              <th>Current status</th>
              <th>Dates</th>
              <th>Reason</th>
              <th>Request</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {leaves.map((l) => (
              <tr key={l.id}>
                <td>{l.developerName}</td>
                <td>
                  <span className={`pill status-${statusByDev[l.developerId] || ''}`}>
                    {statusLabel(statusByDev[l.developerId]) || '—'}
                  </span>
                </td>
                <td>{l.startDate} → {l.endDate}</td>
                <td>{l.reason}</td>
                <td><span className="pill">{l.status}</span></td>
                <td className="actions">
                  {l.status === 'PENDING' && (
                    <>
                      <button type="button" className="btn tiny" onClick={() => review(l.id, 'APPROVED')}>
                        Approve
                      </button>
                      <button type="button" className="btn tiny ghost" onClick={() => review(l.id, 'REJECTED')}>
                        Reject
                      </button>
                    </>
                  )}
                  {l.status !== 'PENDING' && (l.pmResponse || '—')}
                </td>
              </tr>
            ))}
            {leaves.length === 0 && (
              <tr>
                <td colSpan={6} className="muted">No leave requests yet.</td>
              </tr>
            )}
          </tbody>
        </table>
      </section>
    </div>
  );
}
