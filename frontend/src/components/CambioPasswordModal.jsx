import React, { useState } from 'react';
import { KeyRound, Mail, Lock, Eye, EyeOff, Check, X } from 'lucide-react';
import { api } from '../api';

// Ventana para cambiar la contraseña desde el login: email + contraseña actual + nueva.

const MIN_LARGO = 8;

const evaluarFortaleza = (pwd) => {
  let puntos = 0;
  if (pwd.length >= MIN_LARGO) puntos++;
  if (pwd.length >= 12) puntos++;
  if (/[A-Z]/.test(pwd) && /[a-z]/.test(pwd)) puntos++;
  if (/\d/.test(pwd)) puntos++;
  if (/[^A-Za-z0-9]/.test(pwd)) puntos++;
  if (puntos <= 2) return { nivel: 1, texto: 'Débil', color: 'bg-red-500', textoColor: 'text-red-600' };
  if (puntos <= 3) return { nivel: 2, texto: 'Media', color: 'bg-amber-500', textoColor: 'text-amber-600' };
  return { nivel: 3, texto: 'Fuerte', color: 'bg-emerald-500', textoColor: 'text-emerald-600' };
};

function CampoPassword({ label, value, onChange, placeholder, autoComplete }) {
  const [visible, setVisible] = useState(false);
  return (
    <div>
      <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">{label}</label>
      <div className="relative">
        <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
        <input
          type={visible ? 'text' : 'password'}
          value={value}
          onChange={(e) => onChange(e.target.value)}
          placeholder={placeholder}
          autoComplete={autoComplete}
          className="w-full pl-10 pr-10 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
          required
        />
        <button
          type="button"
          onClick={() => setVisible(!visible)}
          className="absolute right-3.5 top-3 text-slate-400 hover:text-slate-600"
          aria-label={visible ? 'Ocultar contraseña' : 'Mostrar contraseña'}
        >
          {visible ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
        </button>
      </div>
    </div>
  );
}

function Requisito({ ok, texto }) {
  return (
    <li className={`flex items-center gap-1.5 ${ok ? 'text-emerald-600' : 'text-slate-400'}`}>
      {ok ? <Check className="w-3 h-3" /> : <X className="w-3 h-3" />}
      {texto}
    </li>
  );
}

export default function CambioPasswordModal({ emailInicial = '', onClose, onSuccess }) {
  const [email, setEmail] = useState(emailInicial);
  const [actual, setActual] = useState('');
  const [nueva, setNueva] = useState('');
  const [repetir, setRepetir] = useState('');
  const [error, setError] = useState('');
  const [guardando, setGuardando] = useState(false);

  const largoOk = nueva.length >= MIN_LARGO;
  const distintaOk = nueva.length > 0 && nueva !== actual;
  const coincideOk = repetir.length > 0 && nueva === repetir;
  const valido = email.trim() && actual && largoOk && distintaOk && coincideOk;
  const fortaleza = nueva ? evaluarFortaleza(nueva) : null;

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!valido) return;
    setError('');
    try {
      setGuardando(true);
      const res = await api.cambiarPassword({
        email: email.trim(),
        password_actual: actual,
        password_nueva: nueva,
      });
      if (res.error) {
        setError(res.error);
        return;
      }
      onSuccess?.({ email: email.trim(), password: nueva });
    } catch (err) {
      console.error(err);
      setError('Error de conexión con el servidor backend.');
    } finally {
      setGuardando(false);
    }
  };

  return (
    <div className="fixed inset-0 z-[70] flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4">
      <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-md w-full overflow-hidden">
        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-blue-50 border border-blue-200 flex items-center justify-center text-blue-600">
              <KeyRound className="w-5 h-5" />
            </div>
            <div>
              <h3 className="font-bold text-lg text-slate-900 leading-tight">Cambiar contraseña</h3>
              <p className="text-xs text-slate-500">Ingresá tu clave actual para confirmarlo</p>
            </div>
          </div>
          <button type="button" onClick={onClose} className="text-slate-400 hover:text-white text-xl font-bold" aria-label="Cerrar">
            ✕
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {error && (
            <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-semibold rounded-xl">{error}</div>
          )}

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">Email</label>
            <div className="relative">
              <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
              <input
                type="email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="Ej: juan@autohub.com"
                autoComplete="username"
                className="w-full pl-10 pr-3 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
                required
              />
            </div>
          </div>

          <CampoPassword label="Contraseña actual" value={actual} onChange={setActual} placeholder="Tu contraseña de hoy" autoComplete="current-password" />

          <div className="space-y-2">
            <CampoPassword label="Nueva contraseña" value={nueva} onChange={setNueva} placeholder={`Mínimo ${MIN_LARGO} caracteres`} autoComplete="new-password" />
            {fortaleza && (
              <div className="flex items-center gap-2">
                <div className="flex-1 flex gap-1">
                  {[1, 2, 3].map((n) => (
                    <div key={n} className={`h-1.5 flex-1 rounded-full ${n <= fortaleza.nivel ? fortaleza.color : 'bg-slate-200'}`} />
                  ))}
                </div>
                <span className={`text-[11px] font-bold ${fortaleza.textoColor}`}>Seguridad: {fortaleza.texto}</span>
              </div>
            )}
          </div>

          <CampoPassword label="Repetir nueva contraseña" value={repetir} onChange={setRepetir} placeholder="Escribila de nuevo" autoComplete="new-password" />

          <ul className="text-[11px] font-semibold space-y-1">
            <Requisito ok={largoOk} texto={`Al menos ${MIN_LARGO} caracteres`} />
            <Requisito ok={distintaOk} texto="Distinta de la contraseña actual" />
            <Requisito ok={coincideOk} texto="Las dos contraseñas nuevas coinciden" />
          </ul>

          <div className="flex gap-3 pt-1">
            <button
              type="button"
              onClick={onClose}
              className="w-1/3 py-3 border border-slate-300 rounded-xl text-xs font-bold text-slate-700 hover:bg-slate-100 transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={!valido || guardando}
              className="w-2/3 py-3 bg-blue-600 hover:bg-blue-700 disabled:bg-slate-300 disabled:cursor-not-allowed text-white rounded-xl text-xs font-bold shadow-md transition-all flex items-center justify-center gap-2"
            >
              {guardando ? (
                <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
              ) : (
                'Guardar nueva contraseña'
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}

