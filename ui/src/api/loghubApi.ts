import axios from 'axios';
import type { LogEvent, LogFilters, PageResponse } from '../types/LogEvent';

export interface Application {
  id: number;
  name: string;
  createdAt: string;
  revokedAt: string | null;
}

// Autenticação pelo cookie de sessão (HttpOnly), que o navegador envia sozinho: mesma origem.
const apiClient = axios.create({
  baseURL: '/api',
  headers: { 'Content-Type': 'application/json' },
});

// Sessão expirou no meio do uso: recarrega, e o App mostra o login.
apiClient.interceptors.response.use(undefined, (error) => {
  if (error.response?.status === 401 && !error.config?.url?.startsWith('/auth/')) {
    window.location.reload();
  }
  return Promise.reject(error);
});

// Converte datetime-local para ISO Instant string
function toInstant(dateTimeLocal: string): string {
  if (!dateTimeLocal) return '';
  const date = new Date(dateTimeLocal);
  return date.toISOString();
}

export const loghubApi = {
  /** Usuário do admin logado, ou null sem sessão. */
  async me(): Promise<string | null> {
    try {
      const response = await apiClient.get<{ username: string }>('/auth/me');
      return response.data.username;
    } catch {
      return null;
    }
  },

  async login(username: string, password: string): Promise<string> {
    const response = await apiClient.post<{ username: string }>('/auth/login', { username, password });
    return response.data.username;
  },

  async logout(): Promise<void> {
    await apiClient.post('/auth/logout');
  },

  async getApplications(): Promise<Application[]> {
    return (await apiClient.get<Application[]>('/applications')).data;
  },

  /** Devolve a chave de ingestão, que o servidor não mostra de novo. */
  async createApplication(name: string): Promise<string> {
    return (await apiClient.post<{ key: string }>('/applications', { name })).data.key;
  },

  async revokeApplication(id: number): Promise<void> {
    await apiClient.post(`/applications/${id}/revoke`);
  },

  async getLogs(filters?: LogFilters, page = 0, size = 20): Promise<PageResponse<LogEvent>> {
    const params = new URLSearchParams();

    if (filters?.application) {
      params.append('application', filters.application);
    }
    if (filters?.environment) {
      params.append('environment', filters.environment);
    }
    if (filters?.level) {
      params.append('level', filters.level);
    }
    if (filters?.from) {
      params.append('from', toInstant(filters.from));
    }
    if (filters?.to) {
      params.append('to', toInstant(filters.to));
    }
    
    params.append('page', page.toString());
    params.append('size', size.toString());

    const response = await apiClient.get<PageResponse<LogEvent>>('/logs', { params });
    return { ...response.data, content: response.data.content ?? [] };
  },
};

export default apiClient;
