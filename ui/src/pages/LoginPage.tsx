import { useState, type FormEvent } from 'react';
import { isAxiosError } from 'axios';
import { loghubApi } from '../api/loghubApi';
import { Button } from '../components/ui/Button';
import { Input } from '../components/ui/Input';
import logoMark from '../assets/logo-mark.svg';

interface LoginPageProps {
  onLogin: (username: string) => void;
}

export function LoginPage({ onLogin }: LoginPageProps) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setIsLoading(true);
    setError(null);
    try {
      onLogin(await loghubApi.login(username, password));
    } catch (err) {
      const status = isAxiosError(err) ? err.response?.status : undefined;
      setError(status === 429 ? 'Muitas tentativas. Aguarde alguns minutos.'
        : status === 401 ? 'Usuário ou senha inválidos.'
        : 'Erro ao entrar. Tente novamente.');
    } finally {
      setIsLoading(false);
    }
  };

  const label = { display: 'block', marginBottom: 6, color: 'var(--text-secondary)', font: 'var(--text-caption)', fontFamily: 'var(--font-sans)' };

  return (
    <div style={{ minHeight: '100vh', background: 'var(--bg-canvas)', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 'var(--space-6)' }}>
      <form onSubmit={handleSubmit} style={{
        width: '100%', maxWidth: 360, background: 'var(--bg-surface)', border: '1px solid var(--border-subtle)',
        borderRadius: 'var(--radius-lg)', padding: 'var(--space-6)', display: 'flex', flexDirection: 'column', gap: 'var(--space-4)',
      }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 'var(--space-3)' }}>
          <img src={logoMark} alt="" style={{ width: 36, height: 36 }} />
          <h1 style={{ color: 'var(--text-primary)', font: 'var(--text-h2)', fontFamily: 'var(--font-sans)' }}>LogHub</h1>
        </div>
        <div>
          <label htmlFor="username" style={label}>Usuário</label>
          <Input id="username" value={username} onChange={(e) => setUsername(e.target.value)} error={!!error} />
        </div>
        <div>
          <label htmlFor="password" style={label}>Senha</label>
          <Input id="password" type="password" value={password} onChange={(e) => setPassword(e.target.value)} error={!!error} />
        </div>
        {error && <p role="alert" style={{ color: 'var(--state-danger)', font: 'var(--text-body)', fontFamily: 'var(--font-sans)' }}>{error}</p>}
        <Button type="submit" disabled={isLoading || !username || !password}>{isLoading ? 'Entrando…' : 'Entrar'}</Button>
      </form>
    </div>
  );
}
