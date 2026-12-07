/** Prefer backend error message; fall back for network/CORS failures. */
export function apiErrorMessage(err, fallback = 'Request failed') {
  const data = err?.response?.data;
  if (typeof data === 'string' && data.trim()) return data.trim();
  if (data?.message) return data.message;
  if (data?.error && data?.status) return `${data.error}: ${data.message || fallback}`;
  if (err?.message === 'Network Error') {
    return 'Network/CORS error: cannot reach API. Is the backend running, and is this origin allowed?';
  }
  if (err?.message) return err.message;
  return fallback;
}
