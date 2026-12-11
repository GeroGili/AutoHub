import { api } from '../api';

function ensureGsiLoaded() {
  if (typeof window === 'undefined') {
    return Promise.reject(new Error('Entorno sin navegador.'));
  }
  if (window.google?.accounts?.oauth2) {
    return Promise.resolve();
  }
  return new Promise((resolve, reject) => {
    let script = document.querySelector('script[src*="accounts.google.com/gsi/client"]');
    if (!script) {
      script = document.createElement('script');
      script.src = 'https://accounts.google.com/gsi/client';
      script.async = true;
      script.defer = true;
      document.head.appendChild(script);
    }
    const deadline = Date.now() + 8000;
    const timer = setInterval(() => {
      if (window.google?.accounts?.oauth2) {
        clearInterval(timer);
        resolve();
      } else if (Date.now() > deadline) {
        clearInterval(timer);
        reject(new Error('No se pudo cargar el servicio de Google. Verificá tu conexión o desactivá bloqueadores.'));
      }
    }, 100);
  });
}

export async function loginWithGooglePopup() {
  const clientId = (import.meta.env.VITE_GOOGLE_CLIENT_ID || '').trim();
  if (!clientId) {
    throw new Error('Falta configurar VITE_GOOGLE_CLIENT_ID en las variables de entorno.');
  }

  await ensureGsiLoaded();

  const accessToken = await new Promise((resolve, reject) => {
    let settled = false;
    const tokenClient = window.google.accounts.oauth2.initTokenClient({
      client_id: clientId,
      scope: 'openid email profile',
      callback: (response) => {
        if (settled) return;
        settled = true;
        if (response?.error) {
          reject(new Error(response.error_description || 'Google rechazó la autorización.'));
          return;
        }
        if (!response?.access_token) {
          reject(new Error('Google no devolvió un token de acceso válido.'));
          return;
        }
        resolve(response.access_token);
      },
      error_callback: (err) => {
        if (settled) return;
        settled = true;
        if (err?.type === 'popup_closed') {
          resolve(null);
          return;
        }
        reject(new Error('No se pudo abrir la ventana de Google. Permití ventanas emergentes e intentá nuevamente.'));
      },
    });
    tokenClient.requestAccessToken({ prompt: 'select_account' });
  });

  if (!accessToken) {
    return { cancelled: true };
  }

  const res = await api.loginWithGoogle({ access_token: accessToken });
  if (res?.error) {
    throw new Error(res.error);
  }
  return res;
}
