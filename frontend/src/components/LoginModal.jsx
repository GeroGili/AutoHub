import React, { useState } from 'react';
import {
  Lock, User, Mail, Phone, Eye, EyeOff, Shield,
  Building2, Wrench, Truck, AlertOctagon, CheckCircle2, ArrowRight, X, KeyRound
} from 'lucide-react';
import { api } from '../api';
import { loginWithGooglePopup } from '../utils/googleAuth';
import CambioPasswordModal from './CambioPasswordModal';
import autohubIsotipo from '../assets/autohub-isotipo.png';
import autohubWordmark from '../assets/autohub-wordmark.png';

const QUICK_USERS = [
  {
    roleId: 'propietario',
    label: 'Propietario',
    username: 'juan_perez',
    email: 'juan.perez@email.com',
    name: 'Juan Carlos Pérez',
    desc: '3 autos registrados, alertas de service',
    icon: User,
    color: 'border-blue-200 hover:border-blue-500 bg-blue-50/50'
  },
  {
    roleId: 'admin_taller',
    label: 'Admin Taller',
    username: 'admin_martin',
    email: 'martin@tallersanmartin.com.ar',
    name: 'Martín Rodríguez',
    desc: 'Taller San Martín, gestión de OTs',
    icon: Building2,
    color: 'border-indigo-200 hover:border-indigo-500 bg-indigo-50/50'
  },
  {
    roleId: 'mecanico',
    label: 'Mecánico',
    username: 'mecanico_lucas',
    email: 'lucas.mecanica@tallersanmartin.com.ar',
    name: 'Lucas Gómez',
    desc: 'Diagnóstico en rampa y stock',
    icon: Wrench,
    color: 'border-amber-200 hover:border-amber-500 bg-amber-50/50'
  },
  {
    roleId: 'asistencia',
    label: 'Proveedor Asistencia',
    username: 'auxilio_remolque',
    email: 'operaciones@gruasrapidas24.com',
    name: 'Carlos Méndez',
    desc: 'Grúas 24hs, despacho SOS',
    icon: Truck,
    color: 'border-red-200 hover:border-red-500 bg-red-50/50'
  },
  {
    roleId: 'super_admin',
    label: 'Super Admin',
    username: 'super_admin',
    email: 'admin@autohub.com.ar',
    name: 'Lic. Fernando Torres',
    desc: 'Habilitación de talleres y métricas',
    icon: Shield,
    color: 'border-purple-200 hover:border-purple-500 bg-purple-50/50'
  }
];

export default function LoginModal({ isOpen, onClose, onLoginSuccess }) {
  const [tab, setTab] = useState('login'); // 'login' | 'register'
  const [email, setEmail] = useState('juan.perez@email.com');
  const [password, setPassword] = useState('autohub123');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [showCambioPassword, setShowCambioPassword] = useState(false);
  const [aviso, setAviso] = useState('');

  // Register fields
  const [regNombre, setRegNombre] = useState('');
  const [regUsername, setRegUsername] = useState('');
  const [regEmail, setRegEmail] = useState('');
  const [regPassword, setRegPassword] = useState('');
  const [regRol, setRegRol] = useState('propietario');
  const [regTelefono, setRegTelefono] = useState('');

  if (!isOpen) return null;

  const handleManualLogin = async (e) => {
    e.preventDefault();
    setError('');
    try {
      setLoading(true);
      const res = await api.login({ email, password });
      if (res.error) {
        setError(res.error);
        return;
      }
      onLoginSuccess(res.user);
      onClose();
    } catch (err) {
      console.error(err);
      setError('Error al conectar con el servidor.');
    } finally {
      setLoading(false);
    }
  };

  const handleQuickLogin = async (userPreset) => {
    setError('');
    try {
      setLoading(true);
      const res = await api.login({ email: userPreset.email, password: 'autohub123' });
      if (res.error) {
        setError(res.error);
        return;
      }
      onLoginSuccess(res.user);
      onClose();
    } catch (err) {
      console.error(err);
      setError('Error en el acceso rápido.');
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = async () => {
    setError('');
    try {
      setLoading(true);
      const res = await loginWithGooglePopup();
      if (res?.cancelled) return;
      if (res?.user) {
        onLoginSuccess(res.user);
        onClose();
      }
    } catch (err) {
      setError(err?.message || 'Error al conectar con Google.');
    } finally {
      setLoading(false);
    }
  };

  const handleRegister = async (e) => {
    e.preventDefault();
    setError('');
    try {
      setLoading(true);
      const res = await api.register({
        nombre_completo: regNombre,
        username: regUsername,
        email: regEmail,
        password: regPassword,
        rol: regRol,
        telefono: regTelefono
      });
      if (res.error) {
        setError(res.error);
        return;
      }
      onLoginSuccess(res.user);
      onClose();
    } catch (err) {
      console.error(err);
      setError('Error al registrar usuario.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-xl w-full overflow-hidden">

        {/* Header */}
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <img
              src={autohubIsotipo}
              alt="AutoHub"
              className="w-9 h-9 object-contain flex-shrink-0"
            />
            <div>
              <img
                src={autohubWordmark}
                alt="AutoHub"
                className="h-5 w-auto object-contain object-left"
              />
              <p className="text-xs text-slate-500 mt-0.5">
                Ingresá a tu cuenta o registrate en segundos
              </p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="text-slate-400 hover:text-slate-700 p-1.5 rounded-lg hover:bg-slate-100 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Tab Switcher */}
        <div className="flex border-b border-slate-200 bg-slate-50/50">
          <button
            onClick={() => { setTab('login'); setError(''); }}
            className={`flex-1 py-3 text-xs font-bold transition-colors border-b-2 ${tab === 'login'
              ? 'border-blue-600 text-blue-600 bg-white'
              : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
          >
            Iniciar Sesión
          </button>
          <button
            onClick={() => { setTab('register'); setError(''); }}
            className={`flex-1 py-3 text-xs font-bold transition-colors border-b-2 ${tab === 'register'
              ? 'border-blue-600 text-blue-600 bg-white'
              : 'border-transparent text-slate-500 hover:text-slate-800'
              }`}
          >
            Crear Cuenta Nueva
          </button>
        </div>

        <div className="p-6 space-y-5">
          {error && (
            <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-semibold rounded-xl">
              {error}
            </div>
          )}

          {aviso && tab === 'login' && (
            <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-700 text-xs font-semibold rounded-xl flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 flex-shrink-0" /> {aviso}
            </div>
          )}

          {tab === 'login' ? (
            <>
              {/* Formulario Login */}
              <form onSubmit={handleManualLogin} className="space-y-4">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Correo Electrónico
                  </label>
                  <div className="relative">
                    <User className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                    <input
                      type="email"
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      placeholder="Ej: juan.perez@email.com"
                      className="w-full pl-10 pr-3 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-sm font-medium focus:ring-2 focus:ring-blue-500 focus:outline-none"
                      required
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Contraseña
                  </label>
                  <div className="relative">
                    <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                    <input
                      type={showPassword ? 'text' : 'password'}
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                      placeholder="Tu contraseña secreta"
                      className="w-full pl-10 pr-10 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-sm font-medium focus:ring-2 focus:ring-blue-500 focus:outline-none"
                      required
                    />
                    <button
                      type="button"
                      onClick={() => setShowPassword(!showPassword)}
                      className="absolute right-3.5 top-3 text-slate-400 hover:text-slate-600"
                    >
                      {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                    </button>
                  </div>
                  <div className="flex items-center justify-between gap-2 mt-1">
                    <span className="text-[11px] text-slate-400">
                      (Contraseña demo general: <strong className="text-slate-700">autohub123</strong>)
                    </span>
                    <button
                      type="button"
                      onClick={() => { setError(''); setAviso(''); setShowCambioPassword(true); }}
                      className="text-[11px] font-bold text-blue-600 hover:text-blue-700 hover:underline flex items-center gap-1 whitespace-nowrap"
                    >
                      <KeyRound className="w-3 h-3" /> ¿Querés cambiar tu contraseña?
                    </button>
                  </div>
                </div>

                <button
                  type="submit"
                  disabled={loading}
                  className="w-full py-3 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-bold shadow-md transition-all flex items-center justify-center gap-2"
                >
                  {loading ? (
                    <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                  ) : (
                    <>Ingresar a la Plataforma <ArrowRight className="w-4 h-4" /></>
                  )}
                </button>

                <button
                  type="button"
                  onClick={handleGoogleLogin}
                  disabled={loading}
                  className="w-full py-2.5 border border-slate-300 hover:bg-slate-50 text-slate-700 rounded-xl text-xs font-semibold transition-colors flex items-center justify-center gap-2.5"
                >
                  <svg viewBox="0 0 24 24" className="w-4 h-4 flex-shrink-0" aria-hidden="true">
                    <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                    <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                    <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" />
                    <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
                  </svg>
                  Continuar con Google
                </button>
              </form>

              {/* Botones de Acceso Rápido por Rol */}
              <div className="pt-2 border-t border-slate-200">
                <span className="text-[11px] font-extrabold text-slate-400 uppercase tracking-wider block mb-2 text-center">
                  O accedé con 1 clic a cualquier rol de prueba:
                </span>
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                  {QUICK_USERS.map((preset) => {
                    const Icon = preset.icon;
                    return (
                      <button
                        key={preset.roleId}
                        type="button"
                        onClick={() => handleQuickLogin(preset)}
                        className={`p-2.5 rounded-xl border text-left flex items-center gap-3 transition-all hover:shadow-sm ${preset.color}`}
                      >
                        <div className="p-2 bg-white rounded-lg shadow-xs text-slate-800">
                          <Icon className="w-4 h-4" />
                        </div>
                        <div className="truncate">
                          <div className="text-xs font-bold text-slate-900">{preset.name}</div>
                          <div className="text-[10px] text-slate-500 truncate">{preset.label}</div>
                        </div>
                      </button>
                    );
                  })}
                </div>
              </div>
            </>
          ) : (
            /* Formulario Registro */
            <form onSubmit={handleRegister} className="space-y-3.5">
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Nombre Completo</label>
                <input
                  type="text"
                  placeholder="Ej: Marcos Bianchi"
                  value={regNombre}
                  onChange={(e) => setRegNombre(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Nombre de Usuario</label>
                  <input
                    type="text"
                    placeholder="Ej: mbianchi"
                    value={regUsername}
                    onChange={(e) => setRegUsername(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Rol</label>
                  <select
                    value={regRol}
                    onChange={(e) => setRegRol(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold"
                  >
                    <option value="propietario">Propietario de Vehículo</option>
                    <option value="provedor_asistencia">Auxilio / Grúa</option>
                  </select>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Correo Electrónico</label>
                  <input
                    type="email"
                    placeholder="marcos@email.com"
                    value={regEmail}
                    onChange={(e) => setRegEmail(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Teléfono</label>
                  <input
                    type="text"
                    placeholder="+54 11 ..."
                    value={regTelefono}
                    onChange={(e) => setRegTelefono(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium"
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Contraseña</label>
                <input
                  type="password"
                  placeholder="Mínimo 6 caracteres"
                  value={regPassword}
                  onChange={(e) => setRegPassword(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium"
                  required
                />
              </div>

              <button
                type="submit"
                disabled={loading}
                className="w-full py-3 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-bold shadow-md transition-all flex items-center justify-center gap-2 mt-2"
              >
                {loading ? (
                  <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                ) : (
                  'Registrarse en AutoHub'
                )}
              </button>
            </form>
          )}
        </div>

      </div>

      {showCambioPassword && (
        <CambioPasswordModal
          emailInicial={email}
          onClose={() => setShowCambioPassword(false)}
          onSuccess={({ email: nuevoEmail, password: nuevaPassword }) => {
            setShowCambioPassword(false);
            setEmail(nuevoEmail);
            setPassword(nuevaPassword);
            setError('');
            setAviso('Contraseña actualizada. Ya podés ingresar con la nueva.');
          }}
        />
      )}
    </div>
  );
}
