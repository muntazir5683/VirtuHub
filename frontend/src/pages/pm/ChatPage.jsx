import { useEffect, useState } from 'react';
import api from '../../api/client';
import { useAuth } from '../../context/AuthContext';

export default function ChatPage() {
  const { user } = useAuth();
  const [projects, setProjects] = useState([]);
  const [projectId, setProjectId] = useState('');
  const [messages, setMessages] = useState([]);
  const [content, setContent] = useState('');

  useEffect(() => {
    api.get('/projects').then((r) => {
      setProjects(r.data);
      if (r.data[0]) setProjectId(String(r.data[0].id));
    });
  }, []);

  useEffect(() => {
    if (!projectId) return undefined;
    const load = () => api.get(`/chat/project/${projectId}`).then((r) => setMessages(r.data));
    load();
    const timer = setInterval(load, 4000);
    return () => clearInterval(timer);
  }, [projectId]);

  const send = async (e) => {
    e.preventDefault();
    if (!content.trim() || !projectId) return;
    const { data } = await api.post('/chat', { projectId: Number(projectId), content });
    setMessages((m) => [...m, data]);
    setContent('');
  };

  return (
    <div className="page">
      <header className="page-head">
        <h1>Team chat</h1>
        <p className="muted">Project chat room for PM and developers to discuss work.</p>
      </header>
      <section className="panel chat-panel">
        <label>
          Project room
          <select value={projectId} onChange={(e) => setProjectId(e.target.value)}>
            {projects.map((p) => (
              <option key={p.id} value={p.id}>
                {p.name} · {(p.status || 'IN_PROGRESS').replace('_', ' ')}
              </option>
            ))}
          </select>
        </label>
        <div className="chat-log">
          {messages.map((m) => (
            <div key={m.id} className={`chat-bubble ${m.senderId === user.id ? 'mine' : ''}`}>
              <strong>{m.senderName}</strong> <span className="muted">{m.senderRole}</span>
              <p>{m.content}</p>
            </div>
          ))}
          {messages.length === 0 && <p className="muted">No messages yet. Start the discussion.</p>}
        </div>
        <form className="chat-form" onSubmit={send}>
          <input value={content} onChange={(e) => setContent(e.target.value)} placeholder="Write a message…" />
          <button className="btn primary" type="submit">Send</button>
        </form>
      </section>
    </div>
  );
}