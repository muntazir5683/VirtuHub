import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import api from '../api/client';
import { apiErrorMessage } from '../utils/apiError';

export default function ForgotPassword() {
  const navigate = useNavigate();
  const [step, setStep] = useState(1);
  const [email, setEmail] = useState('');
  const [otp, setOtp] = useState('');
  const [password, setPassword] = useState('');
  const [confirm, setConfirm] = useState('');
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const [loading, setLoading] = useState(false);

  const clearFeedback = () => {
    setError('');
    setInfo('');
  };

  const sendOtp = async (e) => {
    e?.preventDefault();
    clearFeedback();
    setLoading(true);
    try {
      const { data } = await api.post('/auth/forgot-password', { email: email.trim() });
      setInfo(data.message || 'A 6-digit OTP has been sent to your email.');
      setStep(2);
      setOtp('');
    } catch (err) {
      // Stay on email step when unregistered or SMTP fails.
      setError(apiErrorMessage(err, 'Could not send OTP'));
    } finally {
      setLoading(false);
    }
  };

  const verifyOtp = async (e) => {
    e.preventDefault();
    clearFeedback();
    setLoading(true);
    try {
      const { data } = await api.post('/auth/verify-reset-otp', { email: email.trim(), otp });
      setInfo(data.message || 'OTP verified.');
      setStep(3);
    } catch (err) {
      setError(apiErrorMessage(err, 'OTP verification failed'));
    } finally {
      setLoading(false);
    }
  };

  const updatePassword = async (e) => {
    e.preventDefault();
    clearFeedback();
    if (password !== confirm) {
      setError('Passwords do not match');
      return;
    }
    setLoading(true);
    try {
      const { data } = await api.post('/auth/reset-password', {
        email: email.trim(),
        otp,
        newPassword: password,
      });
      setInfo(data.message || 'Password updated.');
      setTimeout(() => navigate('/login'), 1000);
    } catch (err) {
      setError(apiErrorMessage(err, 'Could not update password'));
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-panel">
        <p className="brand-hero">VirtuHub</p>
        <h1>Forgot password</h1>
        <p className="muted">
          Step {step} of 3 — reset with a 6-digit code sent to your registered email.
        </p>

        {step === 1 && (
          <form onSubmit={sendOtp} className="stack">
            <label>
              Registered email
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </label>
            {error && <p className="error">{error}</p>}
            <button className="btn primary" disabled={loading} type="submit">
              {loading ? 'Sending…' : 'Send OTP'}
            </button>
          </form>
        )}

        {step === 2 && (
          <form onSubmit={verifyOtp} className="stack">
            {info && <p className="success">{info}</p>}
            <label>
              6-digit OTP
              <input
                inputMode="numeric"
                pattern="\d{6}"
                maxLength={6}
                value={otp}
                onChange={(e) => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))}
                required
              />
            </label>
            {error && <p className="error">{error}</p>}
            <button className="btn primary" disabled={loading || otp.length !== 6} type="submit">
              {loading ? 'Verifying…' : 'Verify OTP'}
            </button>
            <button className="btn secondary" type="button" disabled={loading} onClick={sendOtp}>
              Resend OTP
            </button>
            <button
              className="btn ghost"
              type="button"
              disabled={loading}
              onClick={() => { clearFeedback(); setStep(1); }}
            >
              Change email
            </button>
          </form>
        )}

        {step === 3 && (
          <form onSubmit={updatePassword} className="stack">
            {info && <p className="success">{info}</p>}
            <label>
              New password
              <input
                type="password"
                minLength={6}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
            </label>
            <label>
              Confirm password
              <input
                type="password"
                minLength={6}
                value={confirm}
                onChange={(e) => setConfirm(e.target.value)}
                required
              />
            </label>
            {error && <p className="error">{error}</p>}
            <button className="btn primary" disabled={loading} type="submit">
              {loading ? 'Updating…' : 'Update password'}
            </button>
          </form>
        )}

        <p className="muted">
          <Link to="/login">Back to sign in</Link>
        </p>
      </div>
    </div>
  );
}
