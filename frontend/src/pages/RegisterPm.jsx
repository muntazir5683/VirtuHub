import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { apiErrorMessage } from '../utils/apiError';

export default function RegisterPm() {
  const { registerPm } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ fullName: '', email: '', password: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const onSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      await registerPm(form);
      navigate('/pm');
    } catch (err) {
      setError(apiErrorMessage(err, 'Registration failed'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-panel">
        <p className="brand-hero">VirtuHub</p>
        <h1>Register as Project Manager</h1>
        <p className="muted">
          Only PMs can self-register. Developer accounts are created by you from the dashboard —
          developers have no signup form.
        </p>
        <form onSubmit={onSubmit} className="stack">
          <label>
            Full name
            <input name="fullName" value={form.fullName} onChange={onChange} required />
          </label>
          <label>
            Email
            <input name="email" type="email" value={form.email} onChange={onChange} required />
          </label>
          <label>
            Password
            <input name="password" type="password" minLength={6} value={form.password} onChange={onChange} required />
          </label>
          {error && <p className="error">{error}</p>}
          <button className="btn primary" disabled={loading} type="submit">
            {loading ? 'Creating…' : 'Create PM account'}
          </button>
        </form>
        <p className="muted">
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </div>
  );
}
