import { useEffect, useMemo, useState } from 'react';
import api from '../../api/client';
import { apiErrorMessage } from '../../utils/apiError';
import { specializationLabel } from '../../utils/specializations';
import { statusLabel } from '../../utils/status';

const FILTERS = [
  { key: 'ALL', label: 'All' },
  { key: 'IN_PROGRESS', label: 'In Progress' },
  { key: 'COMPLETED', label: 'Completed' },
  { key: 'ON_HOLD', label: 'On Hold' },
];

function formatDevOption(d) {
  return d.specialization ? `${d.fullName} (${d.specialization})` : d.fullName;
}

export default function ProjectsPage() {
  const [projects, setProjects] = useState([]);
  const [devs, setDevs] = useState([]);
  const [filter, setFilter] = useState('ALL');
  const [form, setForm] = useState({ name: '', description: '', startDate: '', endDate: '', developerIds: [] });
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const [assignPick, setAssignPick] = useState({});
  const [busyKey, setBusyKey] = useState('');

  const load = async () => {
    const [p, d] = await Promise.all([
      api.get('/projects'),
      api.get('/users/developers'),
    ]);
    setProjects(p.data);
    setDevs(d.data);
  };

  useEffect(() => { load().catch(() => {}); }, []);

  const counts = useMemo(() => ({
    total: projects.length,
    inProgress: projects.filter((p) => p.status === 'IN_PROGRESS').length,
    completed: projects.filter((p) => p.status === 'COMPLETED').length,
    onHold: projects.filter((p) => p.status === 'ON_HOLD').length,
  }), [projects]);

  const visible = useMemo(() => {
    if (filter === 'ALL') return projects;
    return projects.filter((p) => p.status === filter);
  }, [projects, filter]);

  const toggleDev = (id) => {
    setForm((f) => ({
      ...f,
      developerIds: f.developerIds.includes(id)
        ? f.developerIds.filter((x) => x !== id)
        : [...f.developerIds, id],
    }));
  };

  const create = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    try {
      await api.post('/projects', {
        ...form,
        startDate: form.startDate || null,
        endDate: form.endDate || null,
      });
      setForm({ name: '', description: '', startDate: '', endDate: '', developerIds: [] });
      setMsg('Project created as In Progress.');
      await load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Failed to create project'));
    }
  };

  const remove = async (id) => {
    if (!confirm('Delete this project and its tasks?')) return;
    setError('');
    try {
      await api.delete(`/projects/${id}`);
      setMsg('Project deleted.');
      await load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Failed to delete project'));
    }
  };

  const setStatus = async (projectId, status) => {
    setBusyKey(`s-${projectId}`);
    setError('');
    setMsg('');
    try {
      await api.patch(`/projects/${projectId}/status`, { status });
      setMsg(status === 'COMPLETED' ? 'Project marked Completed.' : `Project set to ${statusLabel(status)}.`);
      await load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not update project status'));
    } finally {
      setBusyKey('');
    }
  };

  const availableToAssign = (project) => {
    const assigned = new Set((project.developers || []).map((d) => d.id));
    return devs.filter((d) => !assigned.has(d.id));
  };

  const assignDeveloper = async (projectId) => {
    const developerId = Number(assignPick[projectId]);
    if (!developerId) {
      setError('Select a developer to assign');
      return;
    }
    setBusyKey(`a-${projectId}`);
    setError('');
    setMsg('');
    try {
      await api.post(`/projects/${projectId}/developers/${developerId}`);
      setAssignPick((prev) => ({ ...prev, [projectId]: '' }));
      setMsg('Developer assigned to project.');
      await load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not assign developer'));
    } finally {
      setBusyKey('');
    }
  };

  const unassignDeveloper = async (projectId, developer) => {
    if (!confirm(`Remove ${developer.fullName} from this project? Their account stays; tasks on this project will be unassigned from them.`)) {
      return;
    }
    setBusyKey(`u-${projectId}-${developer.id}`);
    setError('');
    setMsg('');
    try {
      await api.delete(`/projects/${projectId}/developers/${developer.id}`);
      setMsg(`${developer.fullName} removed from project.`);
      await load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not remove developer'));
    } finally {
      setBusyKey('');
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Projects</h1>
        <p className="muted">Track project status and manage assigned specialists.</p>
      </header>

      <div className="stat-row">
        <div className="stat"><span>Total</span><strong>{counts.total}</strong></div>
        <div className="stat"><span>In Progress</span><strong>{counts.inProgress}</strong></div>
        <div className="stat"><span>Completed</span><strong>{counts.completed}</strong></div>
        <div className="stat"><span>On Hold</span><strong>{counts.onHold}</strong></div>
      </div>

      <section className="panel">
        <h2>New project</h2>
        <form className="stack" onSubmit={create}>
          <label>Name<input value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} required /></label>
          <label>Description<textarea value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} rows={3} /></label>
          <div className="form-grid">
            <label>Start<input type="date" value={form.startDate} onChange={(e) => setForm({ ...form, startDate: e.target.value })} /></label>
            <label>End<input type="date" value={form.endDate} onChange={(e) => setForm({ ...form, endDate: e.target.value })} /></label>
          </div>
          <fieldset>
            <legend>Assign developers</legend>
            <div className="check-row">
              {devs.map((d) => (
                <label key={d.id} className="check">
                  <input type="checkbox" checked={form.developerIds.includes(d.id)} onChange={() => toggleDev(d.id)} />
                  {formatDevOption(d)}
                </label>
              ))}
              {devs.length === 0 && <p className="muted">Create developers first.</p>}
            </div>
          </fieldset>
          {error && <p className="error">{error}</p>}
          {msg && <p className="success">{msg}</p>}
          <button className="btn primary" type="submit">Create project</button>
        </form>
      </section>

      <section className="panel">
        <h2>All projects</h2>
        <div className="filter-tabs">
          {FILTERS.map((f) => (
            <button
              key={f.key}
              type="button"
              className={`btn ${filter === f.key ? 'primary' : 'secondary'}`}
              onClick={() => setFilter(f.key)}
            >
              {f.label}
            </button>
          ))}
        </div>
        <div className="card-list">
          {visible.map((p) => {
            const available = availableToAssign(p);
            return (
              <article key={p.id} className="item-block" style={{ display: 'grid', gap: '0.85rem' }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', gap: '1rem', alignItems: 'flex-start' }}>
                  <div>
                    <h3 style={{ display: 'flex', gap: '0.5rem', alignItems: 'center', flexWrap: 'wrap' }}>
                      {p.name}
                      <span className={`pill status-${p.status || 'IN_PROGRESS'}`}>
                        {statusLabel(p.status || 'IN_PROGRESS')}
                      </span>
                    </h3>
                    <p className="muted">{p.description || 'No description'}</p>
                  </div>
                  <div className="actions">
                    {p.status !== 'COMPLETED' && (
                      <button
                        type="button"
                        className="btn secondary"
                        disabled={busyKey === `s-${p.id}`}
                        onClick={() => setStatus(p.id, 'COMPLETED')}
                      >
                        Mark completed
                      </button>
                    )}
                    {p.status === 'COMPLETED' && (
                      <button
                        type="button"
                        className="btn secondary"
                        disabled={busyKey === `s-${p.id}`}
                        onClick={() => setStatus(p.id, 'IN_PROGRESS')}
                      >
                        Reopen
                      </button>
                    )}
                    {p.status !== 'ON_HOLD' && p.status !== 'COMPLETED' && (
                      <button
                        type="button"
                        className="btn ghost"
                        disabled={busyKey === `s-${p.id}`}
                        onClick={() => setStatus(p.id, 'ON_HOLD')}
                      >
                        On hold
                      </button>
                    )}
                    {p.status === 'ON_HOLD' && (
                      <button
                        type="button"
                        className="btn secondary"
                        disabled={busyKey === `s-${p.id}`}
                        onClick={() => setStatus(p.id, 'IN_PROGRESS')}
                      >
                        Resume
                      </button>
                    )}
                    <button type="button" className="btn ghost" onClick={() => remove(p.id)}>Delete</button>
                  </div>
                </div>

                <div>
                  <h4 style={{ margin: '0 0 0.5rem' }}>Team members</h4>
                  <ul className="list">
                    {(p.developers || []).map((d) => (
                      <li key={d.id}>
                        <span>
                          {d.fullName}
                          {' '}
                          <span className="pill pill-spec">{specializationLabel(d.specialization)}</span>
                          <span className="muted"> · {d.email}</span>
                        </span>
                        <button
                          type="button"
                          className="btn ghost"
                          disabled={busyKey === `u-${p.id}-${d.id}`}
                          onClick={() => unassignDeveloper(p.id, d)}
                        >
                          Remove
                        </button>
                      </li>
                    ))}
                    {(p.developers || []).length === 0 && (
                      <li className="muted">No developers assigned yet.</li>
                    )}
                  </ul>
                </div>

                <div className="actions" style={{ alignItems: 'end' }}>
                  <label style={{ flex: 1 }}>
                    Add developer
                    <select
                      value={assignPick[p.id] || ''}
                      onChange={(e) => setAssignPick((prev) => ({ ...prev, [p.id]: e.target.value }))}
                    >
                      <option value="">Select…</option>
                      {available.map((d) => (
                        <option key={d.id} value={d.id}>{formatDevOption(d)}</option>
                      ))}
                    </select>
                  </label>
                  <button
                    type="button"
                    className="btn secondary"
                    disabled={!assignPick[p.id] || busyKey === `a-${p.id}` || available.length === 0}
                    onClick={() => assignDeveloper(p.id)}
                  >
                    Assign
                  </button>
                </div>
                {available.length === 0 && (devs.length > 0) && (
                  <p className="muted">All your developers are already on this project.</p>
                )}
              </article>
            );
          })}
          {visible.length === 0 && <p className="muted">No projects in this filter.</p>}
        </div>
      </section>
    </div>
  );
}
