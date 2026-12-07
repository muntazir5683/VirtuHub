import { useEffect, useState } from 'react';
import api from '../api/client';

export default function NotificationsPage() {
  const [items, setItems] = useState([]);

  const load = () => api.get('/notifications').then((r) => setItems(r.data));
  useEffect(() => { load(); }, []);

  const markRead = async (id) => {
    await api.patch(`/notifications/${id}/read`);
    load();
  };

  const markAll = async () => {
    await api.post('/notifications/read-all');
    load();
  };

  return (
    <div className="page">
      <header className="page-head">
        <div>
          <h1>Notifications</h1>
          <p className="muted">Deadline and flag alerts only.</p>
        </div>
        <button type="button" className="btn secondary" onClick={markAll}>Mark all read</button>
      </header>
      <section className="panel">
        <ul className="list">
          {items.map((n) => (
            <li key={n.id} className={n.read ? '' : 'unread'}>
              <div>
                <strong>{n.title}</strong>
                <p className="muted">{n.type} · {new Date(n.createdAt).toLocaleString()}</p>
                <p>{n.message}</p>
              </div>
              {!n.read && (
                <button type="button" className="btn tiny" onClick={() => markRead(n.id)}>Mark read</button>
              )}
            </li>
          ))}
          {items.length === 0 && <li className="muted">No notifications.</li>}
        </ul>
      </section>
    </div>
  );
}