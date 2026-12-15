import React, { useState, useEffect } from 'react';
import { 
  Shield, Building2, Star, Users, Car, CheckCircle, 
  XCircle, AlertTriangle, Eye, Activity, Sparkles, Filter, Plus, Pencil, Crown, Search, Calendar, Truck,
  Tags, Trash2, Power, X
} from 'lucide-react';
import { api } from '../api';
import CrearTallerModal from '../components/CrearTallerModal';
import CrearProveedorModal from '../components/CrearProveedorModal';
import SuscripcionesTablero from '../components/SuscripcionesTablero';

const ROL_LABEL = {
  propietario: 'Propietario',
  admin_taller: 'Admin Taller',
  mecanico: 'Mecánico',
  provedor_asistencia: 'Proveedor SOS',
  super_admin: 'Super Admin',
};

const ESTADO_CUPO_BADGE = {
  ilimitado: { label: 'Ilimitado', cls: 'bg-slate-100 text-slate-700 border-slate-200' },
  disponible: { label: 'Disponible', cls: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  cerca_limite: { label: 'Cerca del límite', cls: 'bg-amber-50 text-amber-800 border-amber-200' },
  al_limite: { label: 'Al límite', cls: 'bg-rose-50 text-rose-700 border-rose-200' },
  excedido_sos: { label: 'Excedente SOS', cls: 'bg-red-100 text-red-800 border-red-300' },
};

function currentMonthStr() {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
}

export default function SuperAdminView({ currentUser, activeSection = 'estadisticas' }) {
  const [stats, setStats] = useState(null);
  const [talleres, setTalleres] = useState([]);
  const [rubros, setRubros] = useState([]);
  const [proveedores, setProveedores] = useState([]);
  const [calificaciones, setCalificaciones] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCrearTallerModal, setShowCrearTallerModal] = useState(false);
  const [tallerAEditar, setTallerAEditar] = useState(null);
  const [showCrearProveedorModal, setShowCrearProveedorModal] = useState(false);
  const [proveedorAEditar, setProveedorAEditar] = useState(null);
  const [mensajeExito, setMensajeExito] = useState('');
  const [mensajeProveedor, setMensajeProveedor] = useState('');

  // Clasificador de Rubros (solo Super Admin)
  const [rubroNombre, setRubroNombre] = useState('');
  const [rubroDescripcion, setRubroDescripcion] = useState('');
  const [rubroEditandoId, setRubroEditandoId] = useState(null);
  const [guardandoRubro, setGuardandoRubro] = useState(false);
  const [mensajeRubro, setMensajeRubro] = useState('');
  const [errorRubro, setErrorRubro] = useState('');

  // Suscripciones y consumo mensual
  const [mesFiltro, setMesFiltro] = useState(currentMonthStr);
  const [planFiltro, setPlanFiltro] = useState('');
  const [estadoFiltro, setEstadoFiltro] = useState('');
  const [searchFiltro, setSearchFiltro] = useState('');
  const [catalogoPlanes, setCatalogoPlanes] = useState([]);
  const [usoSuscripciones, setUsoSuscripciones] = useState({ mes: currentMonthStr(), resumen: null, usuarios: [] });
  const [loadingUso, setLoadingUso] = useState(false);
  const [cambiandoUserId, setCambiandoUserId] = useState(null);
  const [mensajeSuscripcion, setMensajeSuscripcion] = useState('');

  useEffect(() => {
    loadData();
  }, []);

  useEffect(() => {
    if (currentUser?.id) {
      loadSuscripcionesUso();
    }
  }, [currentUser?.id, mesFiltro, planFiltro, estadoFiltro]);

  const loadData = async () => {
    try {
      setLoading(true);
      const [sData, tData, rData, pData, cData, planesData] = await Promise.all([
        api.getStats(),
        api.getTalleres(),
        api.getRubros(false).catch(() => []),
        api.getProveedores().catch(() => []),
        api.getCalificaciones(),
        api.getSuscripciones(currentUser?.id).catch(() => []),
      ]);
      setStats(sData);
      setTalleres(tData);
      setRubros(Array.isArray(rData) ? rData : []);
      setProveedores(Array.isArray(pData) ? pData : []);
      setCalificaciones(cData);
      if (Array.isArray(planesData)) setCatalogoPlanes(planesData);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleGuardarRubro = async (e) => {
    e.preventDefault();
    setErrorRubro('');
    setMensajeRubro('');
    const nombreLimpio = rubroNombre.trim();
    if (!nombreLimpio) {
      setErrorRubro('Ingresá un nombre para el rubro.');
      return;
    }
    try {
      setGuardandoRubro(true);
      const payload = {
        admin_user_id: currentUser?.id,
        nombre: nombreLimpio,
        descripcion: rubroDescripcion.trim(),
      };
      const res = rubroEditandoId
        ? await api.updateRubro(rubroEditandoId, payload)
        : await api.addRubro({ ...payload, activo: true });
      if (res?.error) {
        setErrorRubro(res.error);
        return;
      }
      setMensajeRubro(
        res?.message || (rubroEditandoId ? 'Rubro actualizado.' : 'Rubro creado correctamente.')
      );
      setRubroNombre('');
      setRubroDescripcion('');
      setRubroEditandoId(null);
      await loadData();
    } catch (err) {
      console.error(err);
      setErrorRubro('No se pudo guardar el rubro.');
    } finally {
      setGuardandoRubro(false);
    }
  };

  const handleToggleRubroActivo = async (r) => {
    setErrorRubro('');
    setMensajeRubro('');
    try {
      const res = await api.updateRubro(r.id, {
        admin_user_id: currentUser?.id,
        activo: !r.activo,
      });
      if (res?.error) {
        setErrorRubro(res.error);
        return;
      }
      setMensajeRubro(`Rubro "${r.nombre}" ${!r.activo ? 'activado' : 'desactivado'}.`);
      await loadData();
    } catch (err) {
      console.error(err);
      setErrorRubro('No se pudo cambiar el estado del rubro.');
    }
  };

  const handleEliminarRubro = async (r) => {
    setErrorRubro('');
    setMensajeRubro('');
    try {
      const res = await api.deleteRubro(r.id, currentUser?.id);
      if (res?.error) {
        setErrorRubro(res.error);
        return;
      }
      setMensajeRubro(res?.message || `Rubro "${r.nombre}" eliminado.`);
      if (rubroEditandoId === r.id) {
        setRubroEditandoId(null);
        setRubroNombre('');
        setRubroDescripcion('');
      }
      await loadData();
    } catch (err) {
      console.error(err);
      setErrorRubro('No se pudo eliminar el rubro.');
    }
  };

  const loadSuscripcionesUso = async (overrideSearch = searchFiltro) => {
    if (!currentUser?.id) return;
    try {
      setLoadingUso(true);
      const data = await api.getSuperAdminUsoSuscripciones(currentUser.id, {
        mes: mesFiltro,
        plan_codigo: planFiltro,
        estado_cupo: estadoFiltro,
        search: overrideSearch,
      });
      if (data && !data.error) {
        setUsoSuscripciones(data);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoadingUso(false);
    }
  };

  const handleCambiarPlanUsuario = async (targetUserId, nuevoCodigo) => {
    if (!currentUser?.id || !nuevoCodigo) return;
    try {
      setCambiandoUserId(targetUserId);
      setMensajeSuscripcion('');
      const res = await api.updateUserSuscripcion(targetUserId, {
        admin_user_id: currentUser.id,
        codigo: nuevoCodigo,
      });
      if (res?.error) {
        setMensajeSuscripcion(`Error: ${res.error}`);
        return;
      }
      setMensajeSuscripcion(res.message || 'Suscripción actualizada correctamente.');
      await loadSuscripcionesUso();
    } catch (err) {
      console.error(err);
      setMensajeSuscripcion('No se pudo actualizar la suscripción.');
    } finally {
      setCambiandoUserId(null);
    }
  };

  const getPlanesCompatibles = (rol) => {
    return catalogoPlanes.filter((p) => {
      if (p.solo_super_admin) return false;
      if (rol === 'propietario') return p.publico === 'propietario' || p.publico === 'enterprise';
      return p.publico === 'prestador' || p.publico === 'enterprise';
    });
  };

  const handleUpdateTallerEstado = async (id, nuevoEstado) => {
    try {
      await api.updateTaller(id, { estado: nuevoEstado });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const handleUpdateProveedorEstado = async (id, nuevoEstado) => {
    try {
      await api.updateProveedor(id, { admin_user_id: currentUser?.id, estado: nuevoEstado });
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
                {activeSection === 'talleres'
                  ? 'Gestión de talleres y rubros'
                  : activeSection === 'prestadores'
                    ? 'Prestadores de auxilio SOS'
                    : 'Estadísticas y supervisión'}
              </span>
              <span className="text-xs text-slate-500">Supervisión de AutoHub</span>
            </div>
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight mt-1">
              {currentUser?.nombre_completo || 'Lic. Fernando Torres'}
            </h1>
            <p className="text-xs text-slate-500 mt-0.5">
              {activeSection === 'talleres'
                ? 'Clasificador maestro de rubros y habilitación de talleres mecánicos.'
                : activeSection === 'prestadores'
                  ? 'Alta, cobertura y administración exclusiva de centrales de auxilio vial (SOS).'
                  : 'Métricas operativas de la red, consumo por suscripción y auditoría de reseñas.'}
            </p>
          </div>
        </div>
      </div>

      {/* Global KPI Cards */}
      {activeSection === 'estadisticas' && stats && (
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

      {/* SECCIÓN TALLERES Y RUBROS */}
      {activeSection === 'talleres' && (
      <>
      {/* Clasificador de Rubros (Exclusivo Super Admin) */}
      <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-slate-100">
          <div>
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <Tags className="w-5 h-5 text-indigo-600" />
              Clasificador de Rubros de Talleres
            </h2>
            <p className="text-xs text-slate-500">
              Catálogo maestro administrado únicamente por Super Admin. Se selecciona antes de cargar la especialidad en el alta de talleres.
            </p>
          </div>
          <span className="text-xs bg-indigo-50 text-indigo-700 border border-indigo-200 px-3 py-1.5 rounded-xl font-semibold tabular-nums self-start sm:self-auto">
            Activos: {rubros.filter((r) => r.activo).length} / {rubros.length}
          </span>
        </div>

        <form onSubmit={handleGuardarRubro} className="grid grid-cols-1 md:grid-cols-12 gap-3 items-end bg-slate-50 border border-slate-200 rounded-xl p-3.5">
          <div className="md:col-span-4">
            <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
              {rubroEditandoId ? 'Modificar nombre del rubro *' : 'Nuevo rubro *'}
            </label>
            <input
              type="text"
              value={rubroNombre}
              onChange={(e) => setRubroNombre(e.target.value)}
              placeholder="Ej: Inyección Diesel, Estética y Detailing..."
              maxLength={100}
              className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
              required
            />
          </div>
          <div className="md:col-span-5">
            <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
              Descripción breve (opcional)
            </label>
            <input
              type="text"
              value={rubroDescripcion}
              onChange={(e) => setRubroDescripcion(e.target.value)}
              placeholder="Ej: Servicios especializados cubiertos por este rubro"
              maxLength={255}
              className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
            />
          </div>
          <div className="md:col-span-3 flex items-center gap-2">
            <button
              type="submit"
              disabled={guardandoRubro}
              className="flex-1 inline-flex items-center justify-center gap-1.5 bg-indigo-600 hover:bg-indigo-700 disabled:opacity-60 text-white px-3.5 py-2 rounded-xl text-xs font-semibold shadow-sm transition-colors"
            >
              <Plus className="w-3.5 h-3.5" />
              {guardandoRubro ? 'Guardando...' : (rubroEditandoId ? 'Guardar rubro' : 'Agregar rubro')}
            </button>
            {rubroEditandoId && (
              <button
                type="button"
                onClick={() => { setRubroEditandoId(null); setRubroNombre(''); setRubroDescripcion(''); setErrorRubro(''); }}
                className="p-2 bg-white hover:bg-slate-100 text-slate-600 border border-slate-300 rounded-xl"
                title="Cancelar edición"
              >
                <X className="w-4 h-4" />
              </button>
            )}
          </div>
        </form>

        {mensajeRubro && (
          <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
            <span>✓ {mensajeRubro}</span>
            <button onClick={() => setMensajeRubro('')} className="text-emerald-600 hover:text-emerald-900 font-black">✕</button>
          </div>
        )}

        {errorRubro && (
          <div className="p-3 bg-rose-50 border border-rose-200 text-rose-700 text-xs font-bold rounded-xl flex items-center justify-between">
            <span>⚠ {errorRubro}</span>
            <button onClick={() => setErrorRubro('')} className="text-rose-600 hover:text-rose-900 font-black">✕</button>
          </div>
        )}

        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
          {rubros.map((r) => (
            <div
              key={r.id}
              className={`border rounded-xl p-3.5 flex flex-col justify-between gap-2.5 transition-colors ${
                r.activo ? 'bg-white border-slate-200' : 'bg-slate-50 border-slate-200 opacity-75'
              }`}
            >
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div className="font-bold text-slate-900 text-xs">{r.nombre}</div>
                  <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full uppercase shrink-0 ${
                    r.activo ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-200 text-slate-600'
                  }`}>
                    {r.activo ? 'Activo' : 'Inactivo'}
                  </span>
                </div>
                {r.descripcion && (
                  <p className="text-[11px] text-slate-500 mt-1 leading-snug">{r.descripcion}</p>
                )}
              </div>

              <div className="flex items-center justify-between pt-2 border-t border-slate-100 gap-2">
                <span className="text-[11px] text-slate-500 font-semibold tabular-nums">
                  {r.talleres_count || 0} taller{(r.talleres_count || 0) === 1 ? '' : 'es'}
                </span>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={() => {
                      setErrorRubro('');
                      setMensajeRubro('');
                      setRubroEditandoId(r.id);
                      setRubroNombre(r.nombre);
                      setRubroDescripcion(r.descripcion || '');
                    }}
                    className="px-2 py-1 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg text-[11px] font-semibold inline-flex items-center gap-1"
                  >
                    <Pencil className="w-3 h-3" /> Editar
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleRubroActivo(r)}
                    className={`px-2 py-1 rounded-lg text-[11px] font-semibold inline-flex items-center gap-1 ${
                      r.activo
                        ? 'bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200'
                        : 'bg-emerald-50 hover:bg-emerald-100 text-emerald-700 border border-emerald-200'
                    }`}
                  >
                    <Power className="w-3 h-3" /> {r.activo ? 'Desactivar' : 'Activar'}
                  </button>
                  <button
                    type="button"
                    onClick={() => handleEliminarRubro(r)}
                    disabled={(r.talleres_count || 0) > 0}
                    title={(r.talleres_count || 0) > 0 ? 'Tiene talleres asignados; no se puede eliminar' : 'Eliminar rubro'}
                    className={`p-1.5 rounded-lg text-[11px] font-semibold ${
                      (r.talleres_count || 0) > 0
                        ? 'bg-slate-100 text-slate-300 cursor-not-allowed'
                        : 'bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200'
                    }`}
                  >
                    <Trash2 className="w-3 h-3" />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>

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
                <th className="p-3.5">Rubro y Especialidad</th>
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
                  <td className="p-3.5 text-slate-700">
                    {t.rubro_nombre && (
                      <span className="inline-block mb-1 text-[10px] font-bold px-2 py-0.5 rounded-md bg-indigo-50 text-indigo-700 border border-indigo-200">
                        {t.rubro_nombre}
                      </span>
                    )}
                    <div>{t.especialidad}</div>
                  </td>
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
      </>
      )}

      {/* Caso de Uso: GESTIONAR PRESTADORES DE AUXILIO VIAL (SOS) */}
      {activeSection === 'prestadores' && (
      <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-slate-100">
          <div>
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <Truck className="w-5 h-5 text-red-600" />
              Gestión y alta de prestadores de auxilio vial (SOS)
            </h2>
            <p className="text-xs text-slate-500">
              Alta exclusiva de centrales de grúas/auxilio, cobertura operativa y usuario de acceso
            </p>
          </div>
          <div className="flex items-center gap-2.5">
            <span className="text-xs bg-slate-100 text-slate-700 px-3 py-1.5 rounded-xl font-semibold tabular-nums">
              Total prestadores: {proveedores.length}
            </span>
            <button
              type="button"
              onClick={() => { setMensajeProveedor(''); setShowCrearProveedorModal(true); }}
              className="flex items-center gap-1.5 bg-red-600 hover:bg-red-700 text-white px-4 py-2 rounded-xl text-xs font-semibold shadow-sm transition-colors"
            >
              <Plus className="w-4 h-4" /> Nuevo prestador SOS
            </button>
          </div>
        </div>

        {mensajeProveedor && (
          <div className="p-3.5 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
            <span>✓ {mensajeProveedor}</span>
            <button onClick={() => setMensajeProveedor('')} className="text-emerald-600 hover:text-emerald-900 font-black">✕</button>
          </div>
        )}

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 font-bold uppercase tracking-wider">
              <tr>
                <th className="p-3.5">Prestador / Zona</th>
                <th className="p-3.5">Usuario Asignado</th>
                <th className="p-3.5">Servicios</th>
                <th className="p-3.5 text-center">Móviles</th>
                <th className="p-3.5 text-center">Estado</th>
                <th className="p-3.5 text-center">Acciones Super Admin</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {proveedores.map((p) => (
                <tr key={p.id} className="hover:bg-slate-50/70 transition-colors">
                  <td className="p-3.5">
                    <div className="font-bold text-slate-900">{p.nombre}</div>
                    <div className="text-[10px] text-slate-500">{p.cobertura_zona} • {p.telefono}</div>
                  </td>
                  <td className="p-3.5">
                    {p.admin_usuario ? (
                      <div>
                        <div className="font-bold text-indigo-900">{p.admin_usuario.nombre_completo}</div>
                        <div className="text-[10px] text-slate-500 font-mono">
                          @{p.admin_usuario.username} • {p.admin_usuario.email}
                        </div>
                      </div>
                    ) : (
                      <span className="text-[11px] text-slate-400 italic">Sin usuario asignado</span>
                    )}
                  </td>
                  <td className="p-3.5 text-slate-700 max-w-[220px] truncate" title={p.tipos_servicio}>
                    {p.tipos_servicio}
                  </td>
                  <td className="p-3.5 text-center font-bold text-slate-800 tabular-nums">
                    {p.unidades_disponibles}
                  </td>
                  <td className="p-3.5 text-center">
                    <span className={`text-[10px] font-bold px-2.5 py-0.5 rounded-full uppercase ${
                      p.estado === 'disponible' ? 'bg-emerald-100 text-emerald-800' :
                      p.estado === 'ocupado' ? 'bg-amber-100 text-amber-800' :
                      'bg-rose-100 text-rose-800'
                    }`}>
                      {p.estado}
                    </span>
                  </td>
                  <td className="p-3.5 text-center">
                    <div className="flex flex-wrap items-center justify-center gap-1.5">
                      {p.estado !== 'disponible' && (
                        <button
                          onClick={() => handleUpdateProveedorEstado(p.id, 'disponible')}
                          className="px-2.5 py-1 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-[11px] font-bold transition-colors"
                        >
                          Habilitar
                        </button>
                      )}
                      {p.estado === 'disponible' && (
                        <button
                          onClick={() => handleUpdateProveedorEstado(p.id, 'inactivo')}
                          className="px-2.5 py-1 bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 rounded-lg text-[11px] font-bold transition-colors"
                        >
                          Desactivar
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => { setMensajeProveedor(''); setProveedorAEditar(p); }}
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
      )}

      {/* SECCIÓN ESTADÍSTICAS: SUSCRIPCIONES Y AUDITORÍA */}
      {activeSection === 'estadisticas' && (
      <>
      {/* Caso de Uso: SUSCRIPCIONES Y CONSUMO MENSUAL */}
      <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-5">
        <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 pb-3 border-b border-slate-100">
          <div>
            <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <Crown className="w-5 h-5 text-amber-500" />
              Suscripciones y Consumo Mensual
            </h2>
            <p className="text-xs text-slate-500 mt-0.5">
              Seguimiento de eventos mensuales (presupuestos + SOS), cupos por plan y cambios de suscripción
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <div className="flex items-center gap-1.5 bg-slate-50 border border-slate-200 rounded-xl px-2.5 py-1.5">
              <Calendar className="w-3.5 h-3.5 text-slate-500" />
              <input
                type="month"
                value={mesFiltro}
                onChange={(e) => setMesFiltro(e.target.value || currentMonthStr())}
                className="bg-transparent text-xs font-semibold text-slate-700 focus:outline-none"
                aria-label="Mes a consultar"
              />
            </div>

            <select
              value={planFiltro}
              onChange={(e) => setPlanFiltro(e.target.value)}
              className="px-3 py-1.5 bg-slate-50 border border-slate-200 rounded-xl text-xs font-medium text-slate-700"
            >
              <option value="">Todos los planes</option>
              {catalogoPlanes
                .filter((p) => !p.solo_super_admin)
                .map((p) => (
                  <option key={p.id} value={p.codigo}>
                    {p.publico === 'prestador' ? `Prestador ${p.nombre}` : p.publico === 'propietario' ? `Propietario ${p.nombre}` : p.nombre}
                  </option>
                ))}
            </select>

            <select
              value={estadoFiltro}
              onChange={(e) => setEstadoFiltro(e.target.value)}
              className="px-3 py-1.5 bg-slate-50 border border-slate-200 rounded-xl text-xs font-medium text-slate-700"
            >
              <option value="">Todos los estados</option>
              <option value="disponible">Disponible</option>
              <option value="cerca_limite">Cerca del límite</option>
              <option value="al_limite">Al límite</option>
              <option value="excedido_sos">Con excedente SOS</option>
              <option value="ilimitado">Ilimitado</option>
            </select>

            <div className="flex items-center gap-1.5 bg-slate-50 border border-slate-200 rounded-xl px-2.5 py-1.5">
              <Search className="w-3.5 h-3.5 text-slate-400" />
              <input
                type="text"
                value={searchFiltro}
                onChange={(e) => setSearchFiltro(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') loadSuscripcionesUso(e.target.value);
                }}
                placeholder="Buscar usuario..."
                className="bg-transparent text-xs text-slate-700 w-32 focus:outline-none"
              />
              <button
                type="button"
                onClick={() => loadSuscripcionesUso(searchFiltro)}
                className="text-[11px] font-semibold text-blue-600 hover:text-blue-700"
              >
                Filtrar
              </button>
            </div>
          </div>
        </div>

        {usoSuscripciones?.resumen && (
          <div className="space-y-4">
            <SuscripcionesTablero
              resumen={usoSuscripciones.resumen}
              mes={usoSuscripciones.mes}
              planActivoFiltro={planFiltro}
              onSelectPlanFiltro={(codigo) => setPlanFiltro(codigo)}
            />

            <div className="flex flex-wrap items-center gap-2 text-[11px] font-semibold">
              <span className="bg-blue-50 border border-blue-200 text-blue-800 px-2.5 py-1 rounded-lg tabular-nums">
                Eventos del mes ({usoSuscripciones.mes}): {usoSuscripciones.resumen.total_eventos_mes}
              </span>
              <span className="bg-amber-50 border border-amber-200 text-amber-800 px-2.5 py-1 rounded-lg tabular-nums">
                Cuentas al límite / cerca: {usoSuscripciones.resumen.al_limite} / {usoSuscripciones.resumen.cerca_limite}
              </span>
              <span className="bg-red-50 border border-red-200 text-red-700 px-2.5 py-1 rounded-lg tabular-nums">
                Excedentes SOS: {usoSuscripciones.resumen.con_excedente_sos}
              </span>
            </div>
          </div>
        )}

        {mensajeSuscripcion && (
          <div className={`p-3 rounded-xl border text-xs font-semibold flex items-center justify-between ${
            mensajeSuscripcion.startsWith('Error')
              ? 'bg-red-50 border-red-200 text-red-700'
              : 'bg-emerald-50 border-emerald-200 text-emerald-800'
          }`}>
            <span>{mensajeSuscripcion}</span>
            <button type="button" onClick={() => setMensajeSuscripcion('')} className="font-bold ml-3">✕</button>
          </div>
        )}

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 font-bold uppercase tracking-wider">
              <tr>
                <th className="p-3">Usuario / Rol</th>
                <th className="p-3">Plan Actual</th>
                <th className="p-3 text-center">Vehículos</th>
                <th className="p-3 text-center">Eventos del Mes</th>
                <th className="p-3 text-center">Estado de Cupo</th>
                <th className="p-3 text-right">Cambiar Plan</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {loadingUso ? (
                <tr>
                  <td colSpan={6} className="p-6 text-center text-slate-400">
                    Cargando consumo mensual...
                  </td>
                </tr>
              ) : (usoSuscripciones?.usuarios || []).length === 0 ? (
                <tr>
                  <td colSpan={6} className="p-6 text-center text-slate-400">
                    No se encontraron usuarios con los filtros seleccionados.
                  </td>
                </tr>
              ) : (
                usoSuscripciones.usuarios.map((item) => {
                  const u = item.usuario;
                  const plan = item.plan;
                  const badge = ESTADO_CUPO_BADGE[item.estado_cupo] || ESTADO_CUPO_BADGE.disponible;
                  const compatibles = getPlanesCompatibles(u.rol);
                  const esPropietario = u.rol === 'propietario';
                  return (
                    <tr key={u.id} className="hover:bg-slate-50/70 transition-colors">
                      <td className="p-3">
                        <div className="font-bold text-slate-900">{u.nombre_completo}</div>
                        <div className="text-[11px] text-slate-500">
                          @{u.username} • <span className="font-medium text-slate-700">{ROL_LABEL[u.rol] || u.rol}</span>
                        </div>
                      </td>
                      <td className="p-3">
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-md bg-blue-50 text-blue-700 border border-blue-200 font-semibold">
                          {plan.publico === 'prestador' ? `Prestador ${plan.nombre}` : plan.nombre}
                        </span>
                      </td>
                      <td className="p-3 text-center tabular-nums">
                        {esPropietario ? (
                          <span className="font-semibold text-slate-800">
                            {item.vehiculos_actuales} / {plan.limite_vehiculos ?? 'Ilim.'}
                          </span>
                        ) : (
                          <span className="text-slate-400">—</span>
                        )}
                      </td>
                      <td className="p-3 text-center tabular-nums">
                        {esPropietario ? (
                          <div>
                            <span className="font-bold text-slate-900">
                              {item.eventos_mes} / {plan.limite_eventos_mes ?? 'Ilim.'}
                            </span>
                            <div className="text-[10px] text-slate-500">
                              {item.presupuestos_mes} pres. + {item.asistencias_mes} SOS
                            </div>
                          </div>
                        ) : (
                          <span className="text-[11px] text-slate-600">
                            {plan.limite_servicios ? `Hasta ${plan.limite_servicios} serv.` : 'Servicios ilim.'}
                          </span>
                        )}
                      </td>
                      <td className="p-3 text-center">
                        <span className={`inline-block text-[10px] font-bold px-2.5 py-0.5 rounded-full border ${badge.cls}`}>
                          {badge.label}
                          {item.excedente_sos > 0 ? ` (+${item.excedente_sos})` : ''}
                        </span>
                      </td>
                      <td className="p-3 text-right">
                        <select
                          value={plan.codigo}
                          disabled={cambiandoUserId === u.id || compatibles.length === 0}
                          onChange={(e) => handleCambiarPlanUsuario(u.id, e.target.value)}
                          className="px-2.5 py-1.5 bg-white border border-slate-300 rounded-lg text-xs font-medium text-slate-800 disabled:opacity-50"
                          aria-label={`Cambiar suscripción de ${u.nombre_completo}`}
                        >
                          {compatibles.map((p) => (
                            <option key={p.id} value={p.codigo}>
                              {p.publico === 'prestador' ? `Prestador ${p.nombre}` : p.publico === 'propietario' ? `Propietario ${p.nombre}` : p.nombre}
                            </option>
                          ))}
                        </select>
                      </td>
                    </tr>
                  );
                })
              )}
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
      </>
      )}

      {(showCrearTallerModal || tallerAEditar) && (
        <CrearTallerModal
          tallerEditar={tallerAEditar}
          rubrosIniciales={rubros}
          onClose={() => {
            setShowCrearTallerModal(false);
            setTallerAEditar(null);
          }}
          onSuccess={(res) => {
            const saved = res?.taller || res;
            const fueEdicion = Boolean(tallerAEditar);
            setShowCrearTallerModal(false);
            setTallerAEditar(null);
            setMensajeExito(
              fueEdicion
                ? `Taller "${saved?.nombre || ''}" actualizado correctamente.`
                : `Taller "${saved?.nombre || ''}" creado con éxito junto a su administrador (${saved?.admin_usuario?.email || 'asignado'}).`
            );
            loadData();
          }}
        />
      )}

      {(showCrearProveedorModal || proveedorAEditar) && (
        <CrearProveedorModal
          currentUser={currentUser}
          proveedorEditar={proveedorAEditar}
          onClose={() => {
            setShowCrearProveedorModal(false);
            setProveedorAEditar(null);
          }}
          onSuccess={(provGuardado) => {
            const fueEdicion = Boolean(proveedorAEditar);
            setShowCrearProveedorModal(false);
            setProveedorAEditar(null);
            setMensajeProveedor(
              fueEdicion
                ? `Prestador "${provGuardado.nombre}" actualizado correctamente.`
                : `Prestador "${provGuardado.nombre}" creado con éxito junto a su usuario (${provGuardado.admin_usuario?.email || 'asignado'}).`
            );
            loadData();
            loadSuscripcionesUso();
          }}
        />
      )}

    </div>
  );
}
