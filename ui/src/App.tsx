import { useEffect, useState } from 'react';
import { loghubApi } from './api/loghubApi';
import { LoginPage } from './pages/LoginPage';
import { LogsPage } from './pages/LogsPage';

function App() {
  // undefined: ainda verificando a sessão; null: sem sessão.
  const [email, setEmail] = useState<string | null | undefined>(undefined);

  useEffect(() => {
    loghubApi.me().then(setEmail);
  }, []);

  if (email === undefined) return null;
  if (email === null) return <LoginPage onLogin={setEmail} />;

  const logout = async () => {
    await loghubApi.logout();
    setEmail(null);
  };
  return <LogsPage email={email} onLogout={logout} />;
}

export default App;
