import { useEffect, useState } from 'react';
import api from '../../api/client';

export default function DevFlagsPage() {
  const [flags, setFlags] = useState([]);

  useEffect(() => {
    api.get('/flags/mine').then((r) => setFlags(r.data));
  }, []);

  return (
    <div className="page">
      <header className="page-head">
        <h1>My flags</h1>
        <p className="muted">Flags raised by your PM with reasons — delayed, stuck, or issue-prone.</p>
      </header>
      <section className="panel">
        <ul className="list">
          {flags.map((f) => (
            <li key={f.id}>
              <div>
                <strong>{f.type}</strong>{' '}
                {f.resolved
                  ? <span className="pill">RESOLVED</span>
                  : <span className="pill status-ON_LEAVE">OPEN</span>}
                {f.taskTitle && <p className="muted">Task: {f.taskTitle}</p>}
                <p>{f.reason}</p>
                <p className="muted">{new Date(f.createdAt).toLocaleString()}</p>
              </div>
            </li>
          ))}
          {flags.length === 0 && <li className="muted">No flags on your account.</li>}
        </ul>
      </section>
    </div>
  );
}