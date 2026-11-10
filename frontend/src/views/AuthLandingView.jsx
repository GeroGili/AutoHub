import React, { useState } from 'react';
import {
  Lock, User, Mail, Phone, Eye, EyeOff, Shield,
  Building2, Wrench, Truck, AlertOctagon, CheckCircle2,
  ArrowRight, ShieldCheck, KeyRound, Sparkles, Check
} from 'lucide-react';
import { api } from '../api';
import CambioPasswordModal from '../components/CambioPasswordModal';

const QUICK_USERS = [
  {
    roleId: 'propietario',
    label: 'Propietario de Vehículo',
    username: 'juan_perez',
    email: 'juan.perez@email.com',
    name: 'Juan Carlos Pérez',
    desc: 'Accede a sus 3 autos, historial de services y botón SOS',
    icon: User,
    color: 'border-blue-200 hover:border-blue-500 bg-blue-50/70 text-blue-900'
  },
  {
    roleId: 'admin_taller',
    label: 'Administrador de Taller',
    username: 'admin_martin',
    email: 'martin@tallersanmartin.com.ar',
    name: 'Martín Rodríguez',
    desc: 'Gestiona órdenes de trabajo, inventario y presupuestos de Taller San Martín',
    icon: Building2,
    color: 'border-indigo-200 hover:border-indigo-500 bg-indigo-50/70 text-indigo-900'
  },
  {
    roleId: 'mecanico',
    label: 'Mecánico de Rampa',
    username: 'mecanico_lucas',
    email: 'lucas.mecanica@tallersanmartin.com.ar',
    name: 'Lucas Gómez',
    desc: 'Diagnóstico en rampa, tareas técnicas y descuento de repuestos',
    icon: Wrench,
    color: 'border-amber-200 hover:border-amber-500 bg-amber-50/70 text-amber-900'
  },
  {
    roleId: 'asistencia',
    label: 'Proveedor de Asistencia',
    username: 'auxilio_remolque',
    email: 'operaciones@gruasrapidas24.com',
    name: 'Carlos Méndez',
    desc: 'Despacho de grúas y auxilio vial de emergencia 24hs en vivo',
    icon: Truck,
    color: 'border-red-200 hover:border-red-500 bg-red-50/70 text-red-900'
  },
  {
    roleId: 'super_admin',
    label: 'Super Administrador',
    username: 'super_admin',
    email: 'admin@autohub.com.ar',
    name: 'Lic. Fernando Torres',
    desc: 'Habilitación de talleres mecánicos y auditoría de reseñas de la plataforma',
    icon: Shield,
    color: 'border-purple-200 hover:border-purple-500 bg-purple-50/70 text-purple-900'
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
      setError('Error de conexión con el servidor backend.');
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
      setError('Error al iniciar sesión rápida.');
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleLogin = async () => {
    setError('');
    setLoading(true);
    try {
      const res = await api.loginWithGoogle(null);
      if (res.pending) {
        setError('⚠️ Google Sign-In está en desarrollo. Usá tu email y contraseña por ahora.');
        return;
      }
      if (res.error) { setError(res.error); return; }
      onLoginSuccess(res.user);
    } catch {
      setError('Error al conectar con Google.');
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
      setError('Error al registrar usuario.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="py-6 space-y-12">

      {/* Hero Central con Control de Acceso */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">

        {/* Left Col: Valor del Sistema */}
        <div className="lg:col-span-6 space-y-6">
          <div className="inline-flex items-center gap-2 bg-red-100 border border-red-200 text-red-800 px-3 py-1.5 rounded-full text-xs font-bold">
            <span className="relative flex h-2 w-2">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-red-400 opacity-75"></span>
              <span className="relative inline-flex rounded-full h-2 w-2 bg-red-600"></span>
            </span>
            Control de Acceso por Roles (RBAC)
          </div>

          <h1 className="text-3xl sm:text-4xl lg:text-5xl font-black text-slate-950 tracking-tight leading-tight">
            Plataforma Integral de Mantenimiento y <span className="text-red-600">Auxilio Vehicular</span>
          </h1>

          <p className="text-slate-600 text-sm sm:text-base leading-relaxed">
            Para proteger la privacidad y trazabilidad del automotor, la información está segmentada: iniciá sesión con tu cuenta para acceder a tus vehículos, órdenes de taller o central de emergencias según tu rol asignado.
          </p>

          <div className="space-y-3 pt-2">
            <div className="flex items-center gap-3 text-xs sm:text-sm font-semibold text-slate-700">
              <div className="w-5 h-5 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center flex-shrink-0">
                <Check className="w-3.5 h-3.5" />
              </div>
              <span><strong>Propietarios:</strong> Historial clínico del auto, recordatorios y botón SOS.</span>
            </div>
            <div className="flex items-center gap-3 text-xs sm:text-sm font-semibold text-slate-700">
              <div className="w-5 h-5 rounded-full bg-indigo-100 text-indigo-600 flex items-center justify-center flex-shrink-0">
                <Check className="w-3.5 h-3.5" />
              </div>
              <span><strong>Talleres & Mecánicos:</strong> Órdenes de trabajo, inventario y presupuestos.</span>
            </div>
            <div className="flex items-center gap-3 text-xs sm:text-sm font-semibold text-slate-700">
              <div className="w-5 h-5 rounded-full bg-red-100 text-red-600 flex items-center justify-center flex-shrink-0">
                <Check className="w-3.5 h-3.5" />
              </div>
              <span><strong>Proveedores de Grúa:</strong> Despacho y geolocalización de incidentes viales.</span>
            </div>
          </div>

          <div className="pt-2">
            <button
              onClick={onExploreCompetitors}
              className="text-xs font-bold text-blue-600 hover:text-blue-700 hover:underline flex items-center gap-1.5"
            >
              Consultar propuesta de valor vs Drivvo, ACA y TallerApp →
            </button>
          </div>
        </div>

        {/* Right Col: Card de Login / Registro */}
        <div className="lg:col-span-6">
          <div className="bg-white border border-slate-200/90 rounded-3xl shadow-xl overflow-hidden max-w-md mx-auto">

            {/* Header del Card */}
            <div className="bg-slate-900 text-white p-6 relative">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-red-600 flex items-center justify-center shadow-lg shadow-red-600/30">
                  <AlertOctagon className="w-5 h-5 text-white" />
                </div>
                <div>
                  <h3 className="font-extrabold text-lg">Ingreso al Sistema</h3>
                  <p className="text-xs text-slate-400">Autenticación requerida para ver datos</p>
                </div>
              </div>
            </div>

            {/* Selector Pestañas */}
            <div className="flex border-b border-slate-200 bg-slate-50">
              <button
                type="button"
                onClick={() => { setTab('login'); setError(''); }}
                className={`flex-1 py-3 text-xs font-bold transition-all border-b-2 ${tab === 'login'
                    ? 'border-blue-600 text-blue-600 bg-white'
                    : 'border-transparent text-slate-500 hover:text-slate-800'
                  }`}
              >
                Iniciar Sesión
              </button>
              <button
                type="button"
                onClick={() => { setTab('register'); setError(''); }}
                className={`flex-1 py-3 text-xs font-bold transition-all border-b-2 ${tab === 'register'
                    ? 'border-blue-600 text-blue-600 bg-white'
                    : 'border-transparent text-slate-500 hover:text-slate-800'
                  }`}
              >
                Crear Cuenta Nueva
              </button>
            </div>

            <div className="p-6 space-y-4">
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
                <form onSubmit={handleManualLogin} className="space-y-4">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                      Email
                    </label>
                    <div className="relative">
                      <Mail className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                      <input
                        type="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        placeholder="Ej: juan@autohub.com"
                        className="w-full pl-10 pr-3 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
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
                        placeholder="Tu clave secreta"
                        className="w-full pl-10 pr-10 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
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
                    <div className="flex justify-end mt-1.5">
                      <button
                        type="button"
                        onClick={() => { setError(''); setAviso(''); setShowCambioPassword(true); }}
                        className="text-[11px] font-bold text-blue-600 hover:text-blue-700 hover:underline flex items-center gap-1"
                      >
                        <KeyRound className="w-3 h-3" /> ¿Querés cambiar tu contraseña?
                      </button>
                    </div>
                  </div>

                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full py-3 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow-md transition-all flex items-center justify-center gap-2"
                  >
                    {loading ? (
                      <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
                    ) : (
                      <>Ingresar a Mi Panel <ArrowRight className="w-4 h-4" /></>
                    )}
                  </button>

                  {/* Divisor */}
                  <div className="flex items-center gap-3">
                    <div className="flex-1 h-px bg-slate-200" />
                    <span className="text-xs text-slate-400 font-semibold">o</span>
                    <div className="flex-1 h-px bg-slate-200" />
                  </div>

                  {/* Botón Google */}
                  <button
                    type="button"
                    onClick={handleGoogleLogin}
                    disabled={loading}
                    className="w-full py-2.5 border-2 border-slate-200 hover:border-slate-300 hover:bg-slate-50 text-slate-700 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-2.5"
                  >
                    <svg viewBox="0 0 24 24" className="w-4 h-4 flex-shrink-0" aria-hidden="true">
                      <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                      <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                      <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 12s.43 3.45 1.18 4.93l3.66-2.84z" />
                      <path fill="#EA4335" d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" />
                    </svg>
                    Continuar con Google
                  </button>
                </form>
              ) : (
                <form onSubmit={handleRegister} className="space-y-3">
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Nombre Completo</label>
                    <input
                      type="text"
                      placeholder="Ej: Marcos Bianchi"
                      value={regNombre}
                      onChange={(e) => setRegNombre(e.target.value)}
                      className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                      required
                    />
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    <div>
                      <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Usuario</label>
                      <input
                        type="text"
                        placeholder="mbianchi"
                        value={regUsername}
                        onChange={(e) => setRegUsername(e.target.value)}
                        className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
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
                        <option value="propietario">Propietario</option>
                        <option value="admin_taller">Admin Taller</option>
                        <option value="mecanico">Mecánico</option>
                        <option value="provedor_asistencia">Auxilio/Grúa</option>
                      </select>
                    </div>
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Email</label>
                    <input
                      type="email"
                      placeholder="marcos@email.com"
                      value={regEmail}
                      onChange={(e) => setRegEmail(e.target.value)}
                      className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                      required
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Contraseña</label>
                    <input
                      type="password"
                      placeholder="Mínimo 6 caracteres"
                      value={regPassword}
                      onChange={(e) => setRegPassword(e.target.value)}
                      className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                      required
                    />
                  </div>
                  <button
                    type="submit"
                    disabled={loading}
                    className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow transition-all mt-2"
                  >
                    Registrar Cuenta
                  </button>

                  {/* Divisor */}
                  <div className="flex items-center gap-3 mt-1">
                    <div className="flex-1 h-px bg-slate-200" />
                    <span className="text-xs text-slate-400 font-semibold">o</span>
                    <div className="flex-1 h-px bg-slate-200" />
                  </div>

                  {/* Botón Google */}
                  <button
                    type="button"
                    onClick={handleGoogleLogin}
                    disabled={loading}
                    className="w-full py-2.5 border-2 border-slate-200 hover:border-slate-300 hover:bg-slate-50 text-slate-700 rounded-xl text-xs font-bold transition-all flex items-center justify-center gap-2.5"
                  >
                    <svg viewBox="0 0 24 24" className="w-4 h-4 flex-shrink-0" aria-hidden="true">
                      <path fill="#4285F4" d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" />
                      <path fill="#34A853" d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" />
                      <path fill="#FBBC05" d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 12s.43 3.45 1.18 4.93l3.66-2.84z" />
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

      {/* Cuadro de Credenciales y Accesos Rápidos */}
      <div className="bg-slate-900 text-white rounded-3xl p-6 sm:p-8 shadow-xl space-y-6">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-4 border-b border-slate-800">
          <div>
            <div className="flex items-center gap-2">
              <KeyRound className="w-5 h-5 text-amber-400" />
              <h2 className="text-lg font-black tracking-tight">Accesos Rápidos para Evaluación y Pruebas</h2>
            </div>
            <p className="text-xs text-slate-400 mt-0.5">
              Hacé clic en cualquier perfil para iniciar sesión inmediatamente con su vista correspondiente (Contraseña general: <code>autohub123</code>).
            </p>
          </div>
          <span className="text-[11px] bg-slate-800 text-slate-300 px-3 py-1 rounded-full border border-slate-700 self-start sm:self-center font-mono">
            5 Roles Funcionales
          </span>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3.5">
          {QUICK_USERS.map((preset) => {
            const Icon = preset.icon;
            return (
              <button
                key={preset.roleId}
                onClick={() => handleQuickLogin(preset)}
                className="bg-slate-800/90 border border-slate-700/80 hover:border-blue-500 hover:bg-slate-750 p-4 rounded-2xl text-left flex flex-col justify-between transition-all group hover:scale-[1.02]"
              >
                <div>
                  <div className="flex items-center justify-between mb-2">
                    <div className="p-2 bg-slate-700 rounded-xl text-slate-200 group-hover:text-blue-400 transition-colors">
                      <Icon className="w-4 h-4" />
                    </div>
                    <span className="text-[10px] text-slate-400 font-mono">1 Clic</span>
                  </div>
                  <div className="font-extrabold text-sm text-white group-hover:text-blue-300 transition-colors">
                    {preset.name}
                  </div>
                  <div className="text-[11px] font-bold text-blue-400 uppercase tracking-wider mt-0.5">
                    {preset.label}
                  </div>
                  <div className="text-[10px] text-slate-400 mt-1 leading-snug line-clamp-2">
                    {preset.desc}
                  </div>
                </div>
                <div className="mt-3 pt-2 border-t border-slate-700/60 text-[10px] text-slate-400 flex items-center justify-between">
                  <span>User: <strong className="text-slate-200">{preset.username}</strong></span>
                  <ArrowRight className="w-3 h-3 text-slate-500 group-hover:text-blue-400 transform group-hover:translate-x-1 transition-all" />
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
