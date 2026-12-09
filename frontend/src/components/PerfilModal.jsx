import React, { useState, useEffect } from 'react';
import { X, User, Mail, Phone, AtSign, Pencil, CheckCircle2, KeyRound, Calendar, ShieldCheck, Crown } from 'lucide-react';
import { api } from '../api';
import CambioPasswordModal from './CambioPasswordModal';

const ROLE_LABELS = {
  propietario: 'Propietario de vehículo',
  admin_taller: 'Administrador de taller',
  mecanico: 'Mecánico',
  provedor_asistencia: 'Proveedor de asistencia',
  proveedor_asistencia: 'Proveedor de asistencia',
  super_admin: 'Administrador general',
};

function getInitials(name = '') {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'AU';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export default function PerfilModal({ currentUser, onClose, onProfileUpdated }) {
  const [perfil, setPerfil] = useState(currentUser);
  const [editMode, setEditMode] = useState(false);
  const [nombreCompleto, setNombreCompleto] = useState(currentUser?.nombre_completo || '');
  const [username, setUsername] = useState(currentUser?.username || '');
  const [email, setEmail] = useState(currentUser?.email || '');
  const [telefono, setTelefono] = useState(currentUser?.telefono || '');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [mensajeExito, setMensajeExito] = useState('');
  const [showCambioPassword, setShowCambioPassword] = useState(false);
  const [consumo, setConsumo] = useState(null);

  useEffect(() => {
    let active = true;
    const syncProfile = async () => {
      if (!currentUser?.id) return;
      try {
        const [fresh, consumoData] = await Promise.all([
          api.getUser(currentUser.id),
          api.getConsumoUsuario(currentUser.id).catch(() => null),
        ]);
        if (active && fresh && !fresh.error && fresh.id) {
          setPerfil(fresh);
          setNombreCompleto(fresh.nombre_completo || '');
          setUsername(fresh.username || '');
          setEmail(fresh.email || '');
          setTelefono(fresh.telefono || '');
        }
        if (active && consumoData && !consumoData.error) {
          setConsumo(consumoData);
        }
      } catch {
        // Mantiene datos locales actuales si falla la red
      }
    };
    syncProfile();
    return () => { active = false; };
  }, [currentUser?.id]);

  const handleStartEdit = () => {
    setNombreCompleto(perfil?.nombre_completo || '');
    setUsername(perfil?.username || '');
    setEmail(perfil?.email || '');
    setTelefono(perfil?.telefono || '');
    setError('');
    setMensajeExito('');
    setEditMode(true);
  };

  const handleCancelEdit = () => {
    setEditMode(false);
    setError('');
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!perfil?.id) return;
    setError('');
    setMensajeExito('');

    try {
      setLoading(true);
      const res = await api.updateUser(perfil.id, {
        nombre_completo: nombreCompleto,
        username,
        email,
        telefono,
      });
      if (res.error) {
        setError(res.error);
        return;
      }
      const updated = res.user || {
        ...perfil,
        nombre_completo: nombreCompleto,
        username,
        email,
        telefono: telefono.trim() || null,
      };
      setPerfil(updated);
      setEditMode(false);
      setMensajeExito('Tus datos se actualizaron correctamente.');
      if (onProfileUpdated) onProfileUpdated(updated);
    } catch {
      setError('No pudimos guardar los cambios. Intentá nuevamente.');
    } finally {
      setLoading(false);
    }
  };

  if (!perfil) return null;

  return (
    <>
      <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4 overflow-y-auto">
        <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-lg w-full overflow-hidden my-auto">

          {/* Header limpio */}
          <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
            <div>
              <h2 className="text-lg font-bold text-slate-900">
                {editMode ? 'Modificar mi información' : 'Mi perfil'}
              </h2>
              <p className="text-xs text-slate-500 mt-0.5">
                {editMode
                  ? 'Actualizá tus datos personales y de contacto'
                  : 'Información de tu cuenta en AutoHub'}
              </p>
            </div>
            <button
              type="button"
              onClick={onClose}
              className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors"
              aria-label="Cerrar"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          <div className="p-6 space-y-5">
            {/* Cabecera de usuario */}
            <div className="flex items-center gap-4 p-4 rounded-xl bg-slate-50 border border-slate-200/80">
              <div className="w-12 h-12 rounded-xl bg-slate-900 text-white font-bold text-base flex items-center justify-center flex-shrink-0">
                {getInitials(perfil.nombre_completo)}
              </div>
              <div className="min-w-0 flex-1">
                <div className="text-base font-bold text-slate-900 truncate">
                  {perfil.nombre_completo}
                </div>
                <div className="flex flex-wrap items-center gap-2 mt-0.5">
                  <span className="inline-flex items-center gap-1 text-xs font-medium text-blue-700 bg-blue-50 border border-blue-200 px-2 py-0.5 rounded-md">
                    <ShieldCheck className="w-3.5 h-3.5" />
                    {ROLE_LABELS[perfil.rol] || perfil.rol}
                  </span>
                  {perfil.fecha_creacion && (
                    <span className="inline-flex items-center gap-1 text-[11px] text-slate-500 tabular-nums">
                      <Calendar className="w-3 h-3" />
                      Alta: {String(perfil.fecha_creacion).slice(0, 10)}
                    </span>
                  )}
                </div>
              </div>
            </div>

            {error && (
              <div className="p-3 rounded-xl bg-red-50 border border-red-200 text-red-700 text-xs font-medium">
                {error}
              </div>
            )}

            {mensajeExito && (
              <div className="p-3 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-700 text-xs font-medium flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
                <span>{mensajeExito}</span>
              </div>
            )}

            {!editMode ? (
              /* Vista de lectura */
              <div className="space-y-4">
                <div className="divide-y divide-slate-100 border border-slate-200 rounded-xl bg-white">
                  <div className="px-4 py-3 flex items-center justify-between gap-4">
                    <span className="text-xs font-medium text-slate-500 flex items-center gap-2">
                      <User className="w-4 h-4 text-slate-400" />
                      Nombre completo
                    </span>
                    <span className="text-sm font-semibold text-slate-900 text-right">
                      {perfil.nombre_completo}
                    </span>
                  </div>
                  <div className="px-4 py-3 flex items-center justify-between gap-4">
                    <span className="text-xs font-medium text-slate-500 flex items-center gap-2">
                      <AtSign className="w-4 h-4 text-slate-400" />
                      Usuario
                    </span>
                    <span className="text-sm font-medium text-slate-800 text-right">
                      @{perfil.username}
                    </span>
                  </div>
                  <div className="px-4 py-3 flex items-center justify-between gap-4">
                    <span className="text-xs font-medium text-slate-500 flex items-center gap-2">
                      <Mail className="w-4 h-4 text-slate-400" />
                      Email
                    </span>
                    <span className="text-sm font-medium text-slate-800 text-right break-all">
                      {perfil.email}
                    </span>
                  </div>
                  <div className="px-4 py-3 flex items-center justify-between gap-4">
                    <span className="text-xs font-medium text-slate-500 flex items-center gap-2">
                      <Phone className="w-4 h-4 text-slate-400" />
                      Teléfono
                    </span>
                    <span className="text-sm font-medium text-slate-800 text-right tabular-nums">
                      {perfil.telefono || <span className="text-slate-400 font-normal">Sin teléfono cargado</span>}
                    </span>
                  </div>
                </div>

                {/* Resumen de Suscripción */}
                {(consumo?.plan || perfil?.suscripcion) && (() => {
                  const plan = consumo?.plan || perfil.suscripcion;
                  const esSuperAdmin = perfil.rol === 'super_admin' || plan.solo_super_admin;
                  const esPropietario = perfil.rol === 'propietario';
                  return (
                    <div className="p-4 rounded-xl bg-slate-50 border border-slate-200/80 space-y-2">
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-semibold text-slate-600 flex items-center gap-1.5">
                          <Crown className="w-4 h-4 text-amber-500" />
                          Suscripción vigente
                        </span>
                        <span className={`text-xs font-bold px-2.5 py-0.5 rounded-md border ${
                          esSuperAdmin
                            ? 'bg-slate-900 text-white border-slate-900'
                            : 'bg-blue-50 text-blue-700 border-blue-200'
                        }`}>
                          {plan.nombre}
                        </span>
                      </div>
                      {esSuperAdmin ? (
                        <p className="text-xs text-slate-600">
                          Acceso exclusivo de Administración General con recursos, estadísticas, sucursales e integraciones ilimitadas.
                        </p>
                      ) : esPropietario && consumo ? (
                        <div className="grid grid-cols-2 gap-2 pt-1 text-xs">
                          <div className="bg-white border border-slate-200 rounded-lg px-3 py-2">
                            <span className="text-slate-500 block text-[11px]">Vehículos</span>
                            <strong className="text-slate-900 tabular-nums">
                              {consumo.vehiculos_actuales} / {plan.limite_vehiculos ?? 'Ilimitados'}
                            </strong>
                          </div>
                          <div className="bg-white border border-slate-200 rounded-lg px-3 py-2">
                            <span className="text-slate-500 block text-[11px]">Eventos del mes</span>
                            <strong className="text-slate-900 tabular-nums">
                              {consumo.eventos_mes} / {plan.limite_eventos_mes ?? 'Ilimitados'}
                            </strong>
                          </div>
                        </div>
                      ) : (
                        <div className="flex flex-wrap gap-1.5 pt-1 text-[11px]">
                          <span className="bg-white border border-slate-200 text-slate-700 px-2 py-0.5 rounded-md font-medium">
                            Servicios: {plan.limite_servicios ? `Hasta ${plan.limite_servicios}` : 'Ilimitados'}
                          </span>
                          {plan.incluye_estadisticas && (
                            <span className="bg-emerald-50 border border-emerald-200 text-emerald-700 px-2 py-0.5 rounded-md font-medium">
                              Estadísticas
                            </span>
                          )}
                          {plan.incluye_sucursales && (
                            <span className="bg-emerald-50 border border-emerald-200 text-emerald-700 px-2 py-0.5 rounded-md font-medium">
                              Sucursales
                            </span>
                          )}
                          {plan.incluye_integraciones && (
                            <span className="bg-indigo-50 border border-indigo-200 text-indigo-700 px-2 py-0.5 rounded-md font-medium">
                              Integraciones
                            </span>
                          )}
                        </div>
                      )}
                    </div>
                  );
                })()}

                <div className="flex flex-col sm:flex-row items-stretch sm:items-center justify-between gap-2.5 pt-1">
                  <button
                    type="button"
                    onClick={() => setShowCambioPassword(true)}
                    className="inline-flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-700 transition-colors"
                  >
                    <KeyRound className="w-3.5 h-3.5 text-slate-500" />
                    Cambiar contraseña
                  </button>

                  <button
                    type="button"
                    onClick={handleStartEdit}
                    className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold shadow-sm transition-colors"
                  >
                    <Pencil className="w-3.5 h-3.5" />
                    Modificar información
                  </button>
                </div>
              </div>
            ) : (
              /* Formulario de edición */
              <form onSubmit={handleSubmit} className="space-y-3.5">
                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Nombre completo
                  </label>
                  <input
                    type="text"
                    value={nombreCompleto}
                    onChange={(e) => setNombreCompleto(e.target.value)}
                    className="w-full px-3.5 py-2.5 bg-white border border-slate-300 rounded-xl text-sm text-slate-900 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
                    required
                  />
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">
                      Usuario
                    </label>
                    <input
                      type="text"
                      value={username}
                      onChange={(e) => setUsername(e.target.value)}
                      className="w-full px-3.5 py-2.5 bg-white border border-slate-300 rounded-xl text-sm text-slate-900 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
                      required
                    />
                  </div>
                  <div>
                    <label className="block text-xs font-semibold text-slate-700 mb-1">
                      Teléfono
                    </label>
                    <input
                      type="text"
                      value={telefono}
                      onChange={(e) => setTelefono(e.target.value)}
                      placeholder="Ej: +54 11 5555-1234"
                      className="w-full px-3.5 py-2.5 bg-white border border-slate-300 rounded-xl text-sm text-slate-900 tabular-nums focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-semibold text-slate-700 mb-1">
                    Email
                  </label>
                  <input
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="w-full px-3.5 py-2.5 bg-white border border-slate-300 rounded-xl text-sm text-slate-900 focus:outline-none focus:border-blue-500 focus:ring-2 focus:ring-blue-500/20"
                    required
                  />
                </div>

                <div className="flex items-center justify-end gap-2.5 pt-2">
                  <button
                    type="button"
                    onClick={handleCancelEdit}
                    disabled={loading}
                    className="px-4 py-2.5 rounded-xl border border-slate-200 hover:bg-slate-50 text-xs font-semibold text-slate-700 transition-colors"
                  >
                    Cancelar
                  </button>
                  <button
                    type="submit"
                    disabled={loading}
                    className="px-5 py-2.5 rounded-xl bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white text-xs font-semibold shadow-sm transition-colors flex items-center gap-2"
                  >
                    {loading && (
                      <span className="w-3.5 h-3.5 border-2 border-white border-t-transparent rounded-full animate-spin" />
                    )}
                    Guardar cambios
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      </div>

      {showCambioPassword && (
        <CambioPasswordModal
          emailInicial={perfil.email}
          onClose={() => setShowCambioPassword(false)}
          onSuccess={() => {
            setShowCambioPassword(false);
            setMensajeExito('Contraseña actualizada con éxito.');
          }}
        />
      )}
    </>
  );
}
