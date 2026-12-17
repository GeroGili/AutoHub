import React, { useState } from 'react';
import {
  Lock, User, Mail, Eye, EyeOff, Shield,
  Building2, Wrench, Truck, CheckCircle2,
  ArrowRight, KeyRound, Check
} from 'lucide-react';
import { api } from '../api';
import { loginWithGooglePopup } from '../utils/googleAuth';
import CambioPasswordModal from '../components/CambioPasswordModal';
import autohubIsotipo from '../assets/autohub-isotipo.png';

const QUICK_USERS = [
  {
    roleId: 'propietario',
    label: 'Propietario',
    username: 'juan_perez',
    email: 'juan.perez@email.com',
    name: 'Juan Carlos Pérez',
    desc: 'Vehículos, historial y solicitud SOS',
    icon: User,
  },
  {
    roleId: 'admin_taller',
    label: 'Admin de taller',
    username: 'admin_martin',
    email: 'martin@tallersanmartin.com.ar',
    name: 'Martín Rodríguez',
    desc: 'Órdenes, presupuestos e inventario',
    icon: Building2,
  },
  {
    roleId: 'mecanico',
    label: 'Mecánico',
    username: 'mecanico_lucas',
    email: 'lucas.mecanica@tallersanmartin.com.ar',
    name: 'Lucas Gómez',
    desc: 'Diagnósticos en rampa y repuestos',
    icon: Wrench,
  },
  {
    roleId: 'asistencia',
    label: 'Auxilio vial',
    username: 'auxilio_remolque',
    email: 'operaciones@gruasrapidas24.com',
    name: 'Carlos Méndez',
    desc: 'Despacho de grúas y asistencia 24 hs',
    icon: Truck,
  },
  {
    roleId: 'super_admin',
    label: 'Administración',
    username: 'super_admin',
    email: 'admin@autohub.com.ar',
    name: 'Lic. Fernando Torres',
    desc: 'Habilitación de talleres y prestadores',
    icon: Shield,
  }
];

export default function AuthLandingView({ onLoginSuccess, onExploreCompetitors }) {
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
    } catch (err) {
      console.error(err);
      setError('No pudimos conectarnos con el servidor. Intentá nuevamente.');
    } finally {
      setLoading(false);
    }
  };

  const handleQuickLogin = async (preset) => {
    setError('');
    try {
      setLoading(true);
      const res = await api.login({ email: preset.email, password: 'autohub123' });
      if (res.error) {
        setError(res.error);
        return;
      }
      onLoginSuccess(res.user);
    } catch (err) {
      console.error(err);
      setError('No se pudo iniciar sesión con este perfil.');
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = async () => {
    setError('');
    setLoading(true);
    try {
      const res = await loginWithGooglePopup();
      if (res?.cancelled) return;
      if (res?.user) {
        onLoginSuccess(res.user);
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
    } catch (err) {
      console.error(err);
      setError('No pudimos crear la cuenta en este momento.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="py-4 sm:py-8 space-y-10">

      {/* Hero principal + Acceso */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-12 items-center">

        {/* Columna izquierda: Propuesta humana */}
        <div className="lg:col-span-6 space-y-6">
          <div className="inline-flex items-center gap-2 text-xs font-semibold text-blue-700 bg-blue-50 border border-blue-200/80 px-3 py-1 rounded-full">
            <span>Plataforma vehicular • CABA y AMBA</span>
          </div>

          <h1 className="text-3xl sm:text-4xl lg:text-[42px] font-bold text-slate-900 tracking-tight leading-[1.15]">
            Todo el cuidado de tu vehículo,{' '}
            <span className="text-blue-600">en un solo lugar</span>
          </h1>

          <p className="text-slate-600 text-sm sm:text-base leading-relaxed max-w-xl">
            Llevá el historial de reparaciones y services al día, pedí presupuestos a talleres verificados de tu zona y solicitá auxilio en ruta con seguimiento en el mapa.
          </p>

          <div className="space-y-3 pt-1">
            <div className="flex items-start gap-3 text-sm text-slate-700">
              <div className="w-5 h-5 rounded-full bg-blue-50 text-blue-600 border border-blue-200 flex items-center justify-center flex-shrink-0 mt-0.5">
                <Check className="w-3.5 h-3.5" />
              </div>
              <span>
                <strong className="font-semibold text-slate-900">Para propietarios:</strong> historial completo de tus autos, recordatorios por kilometraje y auxilio SOS.
              </span>
            </div>
            <div className="flex items-start gap-3 text-sm text-slate-700">
              <div className="w-5 h-5 rounded-full bg-blue-50 text-blue-600 border border-blue-200 flex items-center justify-center flex-shrink-0 mt-0.5">
                <Check className="w-3.5 h-3.5" />
              </div>
              <span>
                <strong className="font-semibold text-slate-900">Para talleres y mecánicos:</strong> órdenes de trabajo digitales, cotizaciones e inventario de repuestos.
              </span>
            </div>
            <div className="flex items-start gap-3 text-sm text-slate-700">
              <div className="w-5 h-5 rounded-full bg-blue-50 text-blue-600 border border-blue-200 flex items-center justify-center flex-shrink-0 mt-0.5">
                <Check className="w-3.5 h-3.5" />
              </div>
              <span>
                <strong className="font-semibold text-slate-900">Para empresas de auxilio:</strong> recepción de emergencias geolocalizadas y despacho en tiempo real.
              </span>
            </div>
          </div>

          <div className="pt-1">
            <button
              type="button"
              onClick={onExploreCompetitors}
              className="text-xs sm:text-sm font-semibold text-blue-600 hover:text-blue-700 hover:underline inline-flex items-center gap-1.5"
            >
              <span>Ver qué diferencia a AutoHub de otras aplicaciones</span>
              <ArrowRight className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Columna derecha: Card de Ingreso / Registro */}
        <div className="lg:col-span-6">
          <div className="bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden max-w-md mx-auto">

            {/* Cabecera limpia de la tarjeta */}
            <div className="px-6 pt-6 pb-4 border-b border-slate-100 flex items-center gap-3">
              <img
                src={autohubIsotipo}
                alt="AutoHub"
                className="w-10 h-10 object-contain flex-shrink-0"
              />
              <div>
                <h2 className="font-bold text-lg text-slate-900 leading-tight">
                  {tab === 'login' ? 'Ingresá a tu cuenta' : 'Creá tu cuenta'}
                </h2>
                <p className="text-xs text-slate-500 mt-0.5">
                  Accedé según tu perfil de propietario, taller o auxilio
                </p>
              </div>
            </div>

            {/* Pestañas */}
            <div className="flex border-b border-slate-200 bg-slate-50/70">
              <button
                type="button"
                onClick={() => { setTab('login'); setError(''); }}
                className={`flex-1 py-3 text-xs font-semibold transition-colors border-b-2 ${
                  tab === 'login'
                    ? 'border-blue-600 text-blue-700 bg-white'
                    : 'border-transparent text-slate-500 hover:text-slate-800'
                }`}
              >
                Iniciar sesión
              </button>
              <button
                type="button"
                onClick={() => { setTab('register'); setError(''); }}
                className={`flex-1 py-3 text-xs font-semibold transition-colors border-b-2 ${
                  tab === 'register'
                    ? 'border-blue-600 text-blue-700 bg-white'
                    : 'border-transparent text-slate-500 hover:text-slate-800'
                }`}
              >
                Registrarme
              </button>
            </div>

            <div className="p-6 space-y-4">
              {error && (
                <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-medium rounded-xl">
                  {error}
                </div>
              )}

              {aviso && tab === 'login' && (
                <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-700 text-xs font-medium rounded-xl flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 flex-shrink-0" /> {aviso}
                </div>
              )}

              {tab === 'login' ? (
                <form onSubmit={handleManualLogin} className="space-y-4">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1.5">
                      Correo electrónico
                    </label>
                    <div className="relative">
                      <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                      <input
                        type="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        placeholder="tu@email.com"
                        className="w-full pl-10 pr-3.5 py-2.5 bg-white border border-slate-300 rounded-xl text-sm text-slate-900 focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                        required
                      />
                    </div>
                  </div>

                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1.5">
                      Contraseña
                    </label>
                    <div className="relative">
                      <Lock className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                      <input
                        type={showPassword ? 'text' : 'password'}
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="Ingresá tu contraseña"
                        className="w-full pl-10 pr-10 py-2.5 bg-white border border-slate-300 rounded-xl text-sm text-slate-900 focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                        required
                      />
                      <button
                        type="button"
                        onClick={() => setShowPassword(!showPassword)}
                        className="absolute right-3.5 top-3 text-slate-400 hover:text-slate-600"
                        aria-label="Mostrar u ocultar contraseña"
                      >
                        {showPassword ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                      </button>
                    </div>
                    <div className="flex justify-end mt-1.5">
                      <button
                        type="button"
                        onClick={() => { setError(''); setAviso(''); setShowCambioPassword(true); }}
                        className="text-xs font-medium text-blue-600 hover:text-blue-700 hover:underline inline-flex items-center gap-1"
                      >
                        <KeyRound className="w-3 h-3" /> Cambiar contraseña
                      </button>
                    </div>
                  </div>

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-semibold shadow-sm transition-colors flex items-center justify-center gap-2"
                  >
                    {loading ? (
                      <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                    ) : (
                      <>Ingresar <ArrowRight className="w-4 h-4" /></>
                    )}
                  </button>

                  <div className="flex items-center gap-3">
                    <div className="flex-1 h-px bg-slate-200" />
                    <span className="text-xs text-slate-400">o</span>
                    <div className="flex-1 h-px bg-slate-200" />
                  </div>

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
              ) : (
                <form onSubmit={handleRegister} className="space-y-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Nombre completo</label>
                    <input
                      type="text"
                      placeholder="Ej: Marcos Bianchi"
                      value={regNombre}
                      onChange={(e) => setRegNombre(e.target.value)}
                      className="w-full px-3.5 py-2 bg-white border border-slate-300 rounded-xl text-sm focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                      required
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2.5">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Usuario</label>
                      <input
                        type="text"
                        placeholder="mbianchi"
                        value={regUsername}
                        onChange={(e) => setRegUsername(e.target.value)}
                        className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-sm focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                        required
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Perfil</label>
                      <select
                        value={regRol}
                        onChange={(e) => setRegRol(e.target.value)}
                        className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-sm font-medium focus:border-blue-500 focus:outline-none"
                      >
                        <option value="propietario">Propietario</option>
                      </select>
                    </div>
                  </div>
                  <p className="text-[11px] text-slate-500">
                    Talleres, mecánicos y prestadores de auxilio vial son dados de alta por la administración.
                  </p>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Email</label>
                      <input
                        type="email"
                        placeholder="marcos@email.com"
                        value={regEmail}
                        onChange={(e) => setRegEmail(e.target.value)}
                        className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-sm focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                        required
                      />
                    </div>
                    <div>
                      <label className="block text-xs font-semibold text-slate-700 mb-1">Teléfono</label>
                      <input
                        type="text"
                        placeholder="+54 11 5555-0000"
                        value={regTelefono}
                        onChange={(e) => setRegTelefono(e.target.value)}
                        className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-sm tabular-nums focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                      />
                    </div>
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">Contraseña</label>
                    <input
                      type="password"
                      placeholder="Mínimo 6 caracteres"
                      value={regPassword}
                      onChange={(e) => setRegPassword(e.target.value)}
                      className="w-full px-3.5 py-2 bg-white border border-slate-300 rounded-xl text-sm focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20 focus:outline-none"
                      required
                    />
                  </div>
                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-sm font-semibold shadow-sm transition-colors"
                  >
                    Crear cuenta
                  </button>

                  <div className="flex items-center gap-3">
                    <div className="flex-1 h-px bg-slate-200" />
                    <span className="text-xs text-slate-400">o</span>
                    <div className="flex-1 h-px bg-slate-200" />
                  </div>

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
              )}
            </div>

          </div>
        </div>
      </div>

      {/* Accesos rápidos de demostración en formato limpio y discreto */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 border-b border-slate-100">
          <div>
            <h2 className="text-sm font-bold text-slate-900">Perfiles de prueba rápida</h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Elegí un rol para explorar la plataforma sin completar el formulario (clave general: <code className="bg-slate-100 px-1.5 py-0.5 rounded text-slate-700">autohub123</code>).
            </p>
          </div>
          <span className="text-xs text-slate-500 font-medium self-start sm:self-center">
            5 roles disponibles
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3">
          {QUICK_USERS.map((preset) => {
            const Icon = preset.icon;
            return (
              <button
                key={preset.roleId}
                type="button"
                onClick={() => handleQuickLogin(preset)}
                className="bg-slate-50/70 hover:bg-blue-50/50 border border-slate-200 hover:border-blue-300 p-3.5 rounded-xl text-left flex flex-col justify-between transition-colors group"
              >
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <div className="w-8 h-8 rounded-lg bg-white border border-slate-200 flex items-center justify-center text-slate-600 group-hover:text-blue-600 group-hover:border-blue-200 transition-colors">
                      <Icon className="w-4 h-4" />
                    </div>
                    <ArrowRight className="w-3.5 h-3.5 text-slate-400 group-hover:text-blue-600 transition-colors" />
                  </div>
                  <div className="font-semibold text-sm text-slate-900 group-hover:text-blue-700 transition-colors">
                    {preset.name}
                  </div>
                  <div className="text-xs font-medium text-blue-600 mt-0.5">
                    {preset.label}
                  </div>
                  <p className="text-[11px] text-slate-500 mt-1 leading-snug">
                    {preset.desc}
                  </p>
                </div>
                <div className="mt-2.5 pt-2 border-t border-slate-200/70 text-[11px] text-slate-500">
                  @{preset.username}
                </div>
              </button>
            );
          })}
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
