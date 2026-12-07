import { useEffect, useState } from 'react';
import api from '../../api/client';
import { apiErrorMessage } from '../../utils/apiError';
import { CUSTOM_SPECIALIZATION, SPECIALIZATION_PRESETS, specializationLabel } from '../../utils/specializations';
import { statusLabel } from '../../utils/status';

const empty = { fullName: '', email: '', password: '', specializationPreset: '', customSpecialization: '' };
const STATUSES = ['ACTIVE', 'INACTIVE', 'ON_LEAVE'];

function resolveSpecialization(preset, custom) {
  if (preset === CUSTOM_SPECIALIZATION) return custom.trim();
  return preset || '';
}

export default function DevelopersPage() {
  const [devs, setDevs] = useState([]);
  const [form, setForm] = useState(empty);
  const [error, setError] = useState('');
  const [msg, setMsg] = useState('');
  const [emailWarning, setEmailWarning] = useState('');
  const [editSpec, setEditSpec] = useState({});

  const load = () => api.get('/users/developers').then((r) => setDevs(r.data));

  useEffect(() => { load(); }, []);

  const create = async (e) => {
    e.preventDefault();
    setError('');
    setMsg('');
    setEmailWarning('');
    const specialization = resolveSpecialization(form.specializationPreset, form.customSpecialization);
    if (form.specializationPreset === CUSTOM_SPECIALIZATION && !specialization) {
      setError('Enter a custom specialization');
      return;
    }
    try {
      const { data } = await api.post('/users/developers', {
        fullName: form.fullName,
        email: form.email,
        password: form.password,
        specialization: specialization || null,
      });
      setForm(empty);
      if (data.credentialsEmailSent) {
        setMsg(data.notice || `Developer account created. Credentials emailed to ${data.email}.`);
      } else {
        setMsg('Developer account created successfully.');
        setEmailWarning(
          data.notice
          || 'The credentials email could not be sent. Share the login email and temporary password with the developer manually.'
        );
      }
      load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Failed to create developer'));
    }
  };

  const setStatus = async (id, status) => {
    await api.patch(`/users/developers/${id}/status`, { status });
    load();
  };

  const beginEditSpec = (d) => {
    const preset = SPECIALIZATION_PRESETS.includes(d.specialization)
      ? d.specialization
      : (d.specialization ? CUSTOM_SPECIALIZATION : '');
    setEditSpec({
      id: d.id,
      preset,
      custom: preset === CUSTOM_SPECIALIZATION ? (d.specialization || '') : '',
    });
  };

  const saveSpec = async () => {
    if (!editSpec.id) return;
    const specialization = resolveSpecialization(editSpec.preset, editSpec.custom);
    if (editSpec.preset === CUSTOM_SPECIALIZATION && !specialization) {
      setError('Enter a custom specialization');
      return;
    }
    setError('');
    try {
      await api.put(`/users/developers/${editSpec.id}`, { specialization: specialization || '' });
      setEditSpec({});
      setMsg('Specialization updated.');
      load();
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not update specialization'));
    }
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Developers</h1>
        <p className="muted">Only you can create and manage developer accounts and specializations.</p>
      </header>

      <section className="panel">
        <h2>Create developer account</h2>
        <form className="form-grid" onSubmit={create}>
          <label>
            Full name
            <input value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} required />
          </label>
          <label>
            Email
            <input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
          </label>
          <label>
            Temporary password
            <input type="password" minLength={6} value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} required />
          </label>
          <label>
            Specialization / role
            <select
              value={form.specializationPreset}
              onChange={(e) => setForm({ ...form, specializationPreset: e.target.value })}
            >
              <option value="">Select…</option>
              {SPECIALIZATION_PRESETS.map((s) => <option key={s} value={s}>{s}</option>)}
              <option value={CUSTOM_SPECIALIZATION}>Custom…</option>
            </select>
          </label>
          {form.specializationPreset === CUSTOM_SPECIALIZATION && (
            <label>
              Custom specialization
              <input
                value={form.customSpecialization}
                onChange={(e) => setForm({ ...form, customSpecialization: e.target.value })}
                maxLength={80}
                required
              />
            </label>
          )}
          <button className="btn primary" type="submit">Create account</button>
        </form>
        <p className="muted">
          On create, VirtuHub emails the developer their login email, temporary password, role, and login link.
        </p>
        {error && <p className="error">{error}</p>}
        {msg && <p className="success">{msg}</p>}
        {emailWarning && <p className="error">{emailWarning}</p>}
      </section>

      <section className="panel">
        <h2>Your developers</h2>
        <table className="table">
          <thead>
            <tr>
              <th>Name</th>
              <th>Email</th>
              <th>Specialization</th>
              <th>Status</th>
              <th>Set status</th>
            </tr>
          </thead>
          <tbody>
            {devs.map((d) => (
              <tr key={d.id}>
                <td>{d.fullName}</td>
                <td>{d.email}</td>
                <td>
                  {editSpec.id === d.id ? (
                    <div className="stack" style={{ gap: '0.4rem' }}>
                      <select
                        value={editSpec.preset}
                        onChange={(e) => setEditSpec({ ...editSpec, preset: e.target.value })}
                      >
                        <option value="">Unspecified</option>
                        {SPECIALIZATION_PRESETS.map((s) => <option key={s} value={s}>{s}</option>)}
                        <option value={CUSTOM_SPECIALIZATION}>Custom…</option>
                      </select>
                      {editSpec.preset === CUSTOM_SPECIALIZATION && (
                        <input
                          value={editSpec.custom}
                          onChange={(e) => setEditSpec({ ...editSpec, custom: e.target.value })}
                          maxLength={80}
                        />
                      )}
                      <div className="actions">
                        <button type="button" className="btn tiny primary" onClick={saveSpec}>Save</button>
                        <button type="button" className="btn tiny ghost" onClick={() => setEditSpec({})}>Cancel</button>
                      </div>
                    </div>
                  ) : (
                    <div className="actions">
                      <span className="pill pill-spec">{specializationLabel(d.specialization)}</span>
                      <button type="button" className="btn tiny" onClick={() => beginEditSpec(d)}>Edit</button>
                    </div>
                  )}
                </td>
                <td>
                  <span className={`pill status-${d.availabilityStatus}`}>
                    {statusLabel(d.availabilityStatus)}
                  </span>
                </td>
                <td className="actions">
                  {STATUSES.map((s) => (
                    <button
                      key={s}
                      type="button"
                      className="btn tiny"
                      onClick={() => setStatus(d.id, s)}
                      disabled={d.availabilityStatus === s}
                    >
                      {statusLabel(s)}
                    </button>
                  ))}
                </td>
              </tr>
            ))}
            {devs.length === 0 && (
              <tr>
                <td colSpan={5} className="muted">No developers created yet.</td>
              </tr>
            )}
          </tbody>
        </table>
      </section>
    </div>
  );
}
