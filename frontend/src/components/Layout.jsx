import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { statusLabel } from '../utils/status';
import api from '../api/client';

export default function Layout({ links }) {
  const { user, logout, refreshMe } = useAuth();
  const navigate = useNavigate();
  const [unread, setUnread] = useState(0);

  useEffect(() => {
    refreshMe().catch(() => {});
    api.get('/notifications/unread-count')
      .then((r) => setUnread(r.data.count))
      .catch(() => {});
  }, []);

  const onLogout = () => {
    logout();
    navigate('/login');
  };

  const notifPath = user?.role === 'PM' ? '/pm/notifications' : '/dev/notifications';

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <Link to={user?.role === 'PM' ? '/pm' : '/dev'} className="brand">
          <span className="brand-mark">VH</span>
          <span className="brand-text">VirtuHub</span>
        </Link>
        <nav className="side-nav">
          {links.map((l) => (
            <NavLink
              key={l.to}
              to={l.to}
              end={l.end}
              className={({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')}
            >
              {l.label}
            </NavLink>
          ))}
        </nav>
        <div className="sidebar-foot">
          <div className="user-chip">
            <strong>{user?.fullName}</strong>
            <span>
              {user?.role === 'PM' ? 'Project Manager' : 'Developer'}
              {` · ${statusLabel(user?.availabilityStatus)}`}
            </span>
          </div>
          <button type="button" className="btn ghost" onClick={onLogout}>Sign out</button>
        </div>
      </aside>
      <div className="main">
        <header className="topbar">
          <p className="eyebrow">VirtuHub workspace</p>
          <Link to={notifPath} className="bell">
            Alerts {unread > 0 && <span className="badge">{unread}</span>}
          </Link>
        </header>
        <main className="content">
          <Outlet />
        </main>
      </div>
    </div>
  );
}