import React, { useState, useEffect } from 'react';
import { 
  Shield, Building2, Star, Users, Car, CheckCircle, 
  XCircle, AlertTriangle, Eye, Activity, Sparkles, Filter, Plus, Pencil
} from 'lucide-react';
import { api } from '../api';
import CrearTallerModal from '../components/CrearTallerModal';

export default function SuperAdminView({ currentUser }) {
  const [stats, setStats] = useState(null);
  const [talleres, setTalleres] = useState([]);
  const [calificaciones, setCalificaciones] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCrearTallerModal, setShowCrearTallerModal] = useState(false);
  const [tallerAEditar, setTallerAEditar] = useState(null);
  const [mensajeExito, setMensajeExito] = useState('');

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    try {
      setLoading(true);
      const [sData, tData, cData] = await Promise.all([
        api.getStats(),
        api.getTalleres(),
        api.getCalificaciones()
      ]);
      setStats(sData);
      setTalleres(tData);
      setCalificaciones(cData);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateTallerEstado = async (id, nuevoEstado) => {
    try {
      await api.updateTaller(id, { estado: nuevoEstado });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const handleToggleModeracion = async (id, moderadoActual) => {
    try {
      await api.moderarCalificacion(id, { moderado: !moderadoActual });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  return (
    <div className="space-y-8 pb-12">
      
      {/* Header Super Admin */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-5">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 sm:w-14 sm:h-14 rounded-xl bg-slate-900 flex items-center justify-center text-white flex-shrink-0">
            <Shield className="w-6 h-6" />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="bg-blue-50 text-blue-700 text-xs font-medium px-2 py-0.5 rounded-md border border-blue-200">
                Administración general
              </span>
              <span className="text-xs text-slate-500">Supervisión de AutoHub</span>
            </div>
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight mt-1">
              {currentUser?.nombre_completo || 'Lic. Fernando Torres'}
            </h1>
            <p className="text-xs text-slate-500 mt-0.5">
              Habilitación de talleres, moderación de reseñas y métricas operativas de la red.
            </p>
          </div>
        </div>
      </div>

      {/* Global KPI Cards */}
      {stats && (
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
          <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
            <div className="flex items-center justify-between text-slate-500 mb-2">
              <span className="text-xs font-bold uppercase tracking-wider">Vehículos Activos</span>
              <Car className="w-4 h-4 text-blue-600" />
            </div>
            <div className="text-3xl font-black text-slate-900">{stats.total_vehiculos}</div>
            <span className="text-[11px] text-emerald-600 font-semibold mt-1 block">Trazabilidad online</span>
          </div>

          <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
            <div className="flex items-center justify-between text-slate-500 mb-2">
              <span className="text-xs font-bold uppercase tracking-wider">Red de Talleres</span>
              <Building2 className="w-4 h-4 text-indigo-600" />
            </div>
            <div className="text-3xl font-black text-slate-900">{stats.total_talleres}</div>
            <span className="text-[11px] text-amber-600 font-semibold mt-1 block">
              {stats.talleres_pendientes} pendiente de aprobación
            </span>
          </div>

          <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
            <div className="flex items-center justify-between text-slate-500 mb-2">
              <span className="text-xs font-bold uppercase tracking-wider">Órdenes de Trabajo</span>
              <Activity className="w-4 h-4 text-blue-600" />
            </div>
            <div className="text-3xl font-black text-slate-900">{stats.total_ordenes}</div>
            <span className="text-[11px] text-blue-600 font-semibold mt-1 block">
              {stats.ordenes_activas} en reparación
            </span>
          </div>

          <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm">
            <div className="flex items-center justify-between text-slate-500 mb-2">
              <span className="text-xs font-bold uppercase tracking-wider">Auxilios SOS Totales</span>
              <Shield className="w-4 h-4 text-red-600" />
            </div>
            <div className="text-3xl font-black text-slate-900">{stats.total_asistencias}</div>
            <span className="text-[11px] text-red-600 font-semibold mt-1 block">
              {stats.asistencias_activas} emergencia en curso
            </span>
          </div>
        </div>
      )}

      {/* Caso de Uso: GESTIONAR TALLERES */}
      <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-slate-100">
          <div>
            <h2 className="text-lg font-bold text-slate-900">
              Gestión y habilitación de talleres mecánicos
            </h2>
            <p className="text-xs text-slate-500">
              Autorización, verificación de CUIT y alta de establecimientos con su administrador
            </p>
          </div>
          <div className="flex items-center gap-2.5">
            <span className="text-xs bg-slate-100 text-slate-700 px-3 py-1.5 rounded-xl font-semibold tabular-nums">
              Total talleres: {talleres.length}
            </span>
            <button
              type="button"
              onClick={() => { setMensajeExito(''); setShowCrearTallerModal(true); }}
              className="flex items-center gap-1.5 bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-xl text-xs font-semibold shadow-sm transition-colors"
            >
              <Plus className="w-4 h-4" /> Nuevo taller y admin
            </button>
          </div>
        </div>

        {mensajeExito && (
          <div className="p-3.5 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
            <span>✓ {mensajeExito}</span>
            <button onClick={() => setMensajeExito('')} className="text-emerald-600 hover:text-emerald-900 font-black">✕</button>
          </div>
        )}

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 font-bold uppercase tracking-wider">
              <tr>
                <th className="p-3.5">Nombre del Taller</th>
                <th className="p-3.5">Administrador Asignado</th>
                <th className="p-3.5">CUIT</th>
                <th className="p-3.5">Especialidad</th>
                <th className="p-3.5">Dirección / Teléfono</th>
                <th className="p-3.5 text-center">Calificación</th>
                <th className="p-3.5 text-center">Estado</th>
                <th className="p-3.5 text-center">Acciones Super Admin</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {talleres.map((t) => (
                <tr key={t.id} className="hover:bg-slate-50/70 transition-colors">
                  <td className="p-3.5">
                    <div className="font-bold text-slate-900">{t.nombre}</div>
                    <div className="text-[10px] text-slate-400">{t.horario_atencion}</div>
                  </td>
                  <td className="p-3.5">
                    {t.admin_usuario ? (
                      <div>
                        <div className="font-bold text-indigo-900">{t.admin_usuario.nombre_completo}</div>
                        <div className="text-[10px] text-slate-500 font-mono">
                          @{t.admin_usuario.username} • {t.admin_usuario.email}
                        </div>
                      </div>
                    ) : (
                      <span className="text-[11px] text-slate-400 italic">Sin admin asignado</span>
                    )}
                  </td>
                  <td className="p-3.5 font-mono text-slate-600">{t.cuit || 'N/A'}</td>
                  <td className="p-3.5 text-slate-700">{t.especialidad}</td>
                  <td className="p-3.5 text-slate-500">
                    <div>{t.direccion}</div>
                    <div className="text-[10px] text-slate-400">{t.telefono}</div>
                  </td>
                  <td className="p-3.5 text-center">
                    <span className="font-extrabold text-amber-500">⭐ {t.calificacion_promedio}</span>
                    <span className="text-[10px] text-slate-400 block">({t.total_calificaciones} op.)</span>
                  </td>
                  <td className="p-3.5 text-center">
                    <span className={`text-[10px] font-bold px-2.5 py-0.5 rounded-full uppercase ${
                      t.estado === 'aprobado' ? 'bg-emerald-100 text-emerald-800' :
                      t.estado === 'pendiente' ? 'bg-amber-100 text-amber-800 font-black' :
                      'bg-rose-100 text-rose-800'
                    }`}>
                      {t.estado}
                    </span>
                  </td>
                  <td className="p-3.5 text-center">
                    <div className="flex flex-wrap items-center justify-center gap-1.5">
                      {t.estado === 'aprobado' && (
                        <button
                          onClick={() => handleUpdateTallerEstado(t.id, 'suspendido')}
                          className="px-2.5 py-1 bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 rounded-lg text-[11px] font-bold transition-colors"
                        >
                          Suspender
                        </button>
                      )}
                      {t.estado === 'pendiente' && (
                        <>
                          <button
                            onClick={() => handleUpdateTallerEstado(t.id, 'aprobado')}
                            className="px-2.5 py-1 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-[11px] font-bold transition-colors"
                          >
                            Aprobar
                          </button>
                          <button
                            onClick={() => handleUpdateTallerEstado(t.id, 'suspendido')}
                            className="px-2.5 py-1 bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 rounded-lg text-[11px] font-bold transition-colors"
                          >
                            Suspender
                          </button>
                        </>
                      )}
                      {t.estado === 'suspendido' && (
                        <>
                          <button
                            onClick={() => handleUpdateTallerEstado(t.id, 'aprobado')}
                            className="px-2.5 py-1 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-[11px] font-bold transition-colors"
                          >
                            Reactivar
                          </button>
                          <button
                            onClick={() => handleUpdateTallerEstado(t.id, 'pendiente')}
                            className="px-2.5 py-1 bg-amber-100 hover:bg-amber-200 text-amber-800 border border-amber-300 rounded-lg text-[11px] font-bold transition-colors"
                          >
                            Pendiente
                          </button>
                        </>
                      )}
                      <button
                        type="button"
                        onClick={() => { setMensajeExito(''); setTallerAEditar(t); }}
                        className="px-2.5 py-1 bg-slate-100 hover:bg-slate-200 text-slate-700 border border-slate-300 rounded-lg text-[11px] font-bold transition-colors inline-flex items-center gap-1"
                      >
                        <Pencil className="w-3 h-3" /> Modificar
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Caso de Uso: CALIFICAR SERVICIO / MODERACIÓN */}
      <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm space-y-4">
        <div className="pb-2 border-b border-slate-100">
          <h2 className="text-lg font-bold text-slate-900">
            Auditoría de Calificaciones y Reseñas
          </h2>
          <p className="text-xs text-slate-500">
            Supervisión de comentarios de clientes sobre talleres mecánicos y auxilio vial
          </p>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {calificaciones.map((c) => (
            <div 
              key={c.id}
              className="border border-slate-200 rounded-2xl p-4 bg-slate-50/50 flex flex-col justify-between space-y-3"
            >
              <div>
                <div className="flex items-center justify-between mb-1.5">
                  <span className="text-xs font-bold text-slate-900">{c.usuario_nombre}</span>
                  <div className="flex items-center text-amber-400">
                    {[...Array(c.puntuacion)].map((_, i) => (
                      <Star key={i} className="w-3.5 h-3.5 fill-amber-400" />
                    ))}
                  </div>
                </div>
                <div className="text-[11px] font-semibold text-blue-600 mb-2">
                  Destino: {c.destino_nombre} ({c.tipo_entidad})
                </div>
                <p className="text-xs text-slate-700 italic">"{c.comentario}"</p>
              </div>

              <div className="pt-2 border-t border-slate-200 flex items-center justify-between text-xs text-slate-500">
                <span>{c.fecha}</span>
                <button
                  onClick={() => handleToggleModeracion(c.id, c.moderado)}
                  className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                    c.moderado 
                      ? 'bg-emerald-100 text-emerald-800' 
                      : 'bg-amber-100 text-amber-800'
                  }`}
                >
                  {c.moderado ? '✓ Aprobado' : '⏳ Pendiente'}
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>

      {(showCrearTallerModal || tallerAEditar) && (
        <CrearTallerModal
          tallerEditar={tallerAEditar}
          onClose={() => {
            setShowCrearTallerModal(false);
            setTallerAEditar(null);
          }}
          onSuccess={(tallerGuardado) => {
            const fueEdicion = Boolean(tallerAEditar);
            setShowCrearTallerModal(false);
            setTallerAEditar(null);
            setMensajeExito(
              fueEdicion
                ? `Taller "${tallerGuardado.nombre}" actualizado correctamente.`
                : `Taller "${tallerGuardado.nombre}" creado con éxito junto a su administrador (${tallerGuardado.admin_usuario?.email || 'asignado'}).`
            );
            loadData();
          }}
        />
      )}

    </div>
  );
}
