import { useEffect, useState } from 'react';
import { loghubApi } from './api/loghubApi';
import { Button } from './components/ui/Button';
import { ApplicationsPage } from './pages/ApplicationsPage';
import { LoginPage } from './pages/LoginPage';
import { LogsPage } from './pages/LogsPage';
import logoMark from './assets/logo-mark.svg';

type Page = 'logs' | 'applications';

function App() {
  // undefined: ainda verificando a sessão; null: sem sessão.
  const [username, setUsername] = useState<string | null | undefined>(undefined);
  const [page, setPage] = useState<Page>('logs');

  useEffect(() => {
    loghubApi.me().then(setUsername);
  }, []);

  if (username === undefined) return null;
  if (username === null) return <LoginPage onLogin={setUsername} />;

  const logout = async () => {
    await loghubApi.logout();
    setUsername(null);
  };
  const caption = { color: 'var(--text-tertiary)', font: 'var(--text-caption)', fontFamily: 'var(--font-sans)' };

  return (
    <div style={{ minHeight: '100vh', background: 'var(--bg-canvas)' }}>
      <header style={{ background: 'var(--bg-surface)', borderBottom: '1px solid var(--border-subtle)' }}>
        <div style={{ maxWidth: 1280, margin: '0 auto', padding: 'var(--space-4) var(--space-6)', display: 'flex', alignItems: 'center', gap: 'var(--space-3)' }}>
          <img src={logoMark} alt="LogHub" style={{ width: 36, height: 36 }} />
          <div>
            <h1 style={{ color: 'var(--text-primary)', font: 'var(--text-h2)', fontFamily: 'var(--font-sans)' }}>LogHub</h1>
            <p style={caption}>Visualização e diagnóstico de logs</p>
          </div>
          <nav style={{ marginLeft: 'var(--space-6)', display: 'flex', gap: 'var(--space-2)' }}>
            <Button variant={page === 'logs' ? 'secondary' : 'ghost'} size="sm" onClick={() => setPage('logs')}>Logs</Button>
            <Button variant={page === 'applications' ? 'secondary' : 'ghost'} size="sm" onClick={() => setPage('applications')}>Aplicações</Button>
          </nav>
          <div style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: 'var(--space-3)' }}>
            <span style={caption}>{username}</span>
            <Button variant="secondary" size="sm" onClick={logout}>Sair</Button>
          </div>
        </div>
      </header>
      {page === 'logs' ? <LogsPage /> : <ApplicationsPage />}
    </div>
  );
}

export default App;
