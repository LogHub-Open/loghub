import { useEffect, useState, type FormEvent } from 'react';
import { isAxiosError } from 'axios';
import { loghubApi, type Application } from '../api/loghubApi';
import { Button } from '../components/ui/Button';
import { Input } from '../components/ui/Input';

const text = { color: 'var(--text-primary)', font: 'var(--text-body)', fontFamily: 'var(--font-sans)' };
const muted = { ...text, color: 'var(--text-secondary)' };
const card = { background: 'var(--bg-surface)', border: '1px solid var(--border-subtle)', borderRadius: 'var(--radius-lg)', padding: 'var(--space-4)', marginBottom: 'var(--space-6)' };
const cell = { padding: 'var(--space-3)', borderBottom: '1px solid var(--border-subtle)', textAlign: 'left' as const };

export function ApplicationsPage() {
  const [apps, setApps] = useState<Application[]>([]);
  const [name, setName] = useState('');
  const [created, setCreated] = useState<{ name: string; key: string } | null>(null);
  const [error, setError] = useState<string | null>(null);

  const load = () =>
    loghubApi.getApplications().then(setApps, () => setError('Erro ao carregar as aplicações.'));

  useEffect(() => {
    load();
  }, []);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    setError(null);
    try {
      const key = await loghubApi.createApplication(name.trim());
      setCreated({ name: name.trim(), key });
      setName('');
      load();
    } catch (err) {
      setError(isAxiosError(err) && err.response?.status === 409
        ? 'Já existe uma aplicação com esse nome.'
        : 'Erro ao criar a aplicação.');
    }
  };

  const handleRevoke = async (app: Application) => {
    if (!window.confirm(`Revogar a chave de "${app.name}"? Os envios com ela passam a ser recusados.`)) return;
    setError(null);
    try {
      await loghubApi.revokeApplication(app.id);
      load();
    } catch {
      setError('Erro ao revogar a chave.');
    }
  };

  return (
    <main style={{ maxWidth: 1280, margin: '0 auto', padding: 'var(--space-6)' }}>
      <form onSubmit={handleCreate} style={{ ...card, display: 'flex', gap: 'var(--space-3)', alignItems: 'flex-end' }}>
        <div style={{ flex: 1, maxWidth: 360 }}>
          <label htmlFor="app-name" style={{ ...muted, display: 'block', marginBottom: 6 }}>Nova aplicação</label>
          <Input id="app-name" placeholder="Ex.: billing" value={name} onChange={(e) => setName(e.target.value)} />
        </div>
        <Button type="submit" disabled={!name.trim()}>Criar</Button>
      </form>

      {created && (
        <div role="status" style={{ ...card, borderColor: 'var(--primary-400)' }}>
          <p style={text}>Chave de ingestão de <strong>{created.name}</strong>. Copie agora: ela não será mostrada de novo.</p>
          <code style={{ ...text, display: 'block', margin: 'var(--space-3) 0', fontFamily: 'var(--font-mono)', wordBreak: 'break-all', userSelect: 'all' }}>{created.key}</code>
          <div style={{ display: 'flex', gap: 'var(--space-2)' }}>
            <Button size="sm" onClick={() => navigator.clipboard?.writeText(created.key)}>Copiar</Button>
            <Button size="sm" variant="ghost" onClick={() => setCreated(null)}>Fechar</Button>
          </div>
        </div>
      )}

      {error && <p role="alert" style={{ ...text, color: 'var(--state-danger)', marginBottom: 'var(--space-4)' }}>{error}</p>}

      <table style={{ ...card, width: '100%', borderCollapse: 'collapse', padding: 0 }}>
        <thead>
          <tr>
            <th style={{ ...cell, ...muted }}>Aplicação</th>
            <th style={{ ...cell, ...muted }}>Criada em</th>
            <th style={{ ...cell, ...muted }}>Chave</th>
            <th style={cell} />
          </tr>
        </thead>
        <tbody>
          {apps.map((app) => (
            <tr key={app.id}>
              <td style={{ ...cell, ...text }}>{app.name}</td>
              <td style={{ ...cell, ...muted }}>{new Date(app.createdAt).toLocaleString('pt-BR')}</td>
              <td style={{ ...cell, ...muted }}>{app.revokedAt ? `Revogada em ${new Date(app.revokedAt).toLocaleString('pt-BR')}` : 'Ativa'}</td>
              <td style={{ ...cell, textAlign: 'right' }}>
                {!app.revokedAt && <Button size="sm" variant="danger" onClick={() => handleRevoke(app)}>Revogar</Button>}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </main>
  );
}
