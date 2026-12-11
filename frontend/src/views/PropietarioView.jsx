import React, { useState, useEffect } from 'react';
import { 
  Car, Wrench, AlertTriangle, Shield, Plus, Clock, FileText, 
  MapPin, CheckCircle, XCircle, Star, Phone, Gauge, Sparkles, AlertCircle, ArrowRight, User, Navigation, Pencil, Crown
} from 'lucide-react';
import { api } from '../api';
import HistorialModal from '../components/HistorialModal';
import MaintenanceModal from '../components/MaintenanceModal';
import QuoteModal from '../components/QuoteModal';
import VehiclesModal from '../components/VehiclesModal';
import RateModal from '../components/RateModal';
import SosTrackingModal from '../components/SosTrackingModal';
import MapaEstablecimientos from '../components/MapaEstablecimientos';

export default function PropietarioView({ currentUser, sosRefreshKey = 0, onOpenSos, onOpenProfile, onOpenPlanes }) {
  const [vehiculos, setVehiculos] = useState([]);
  const [presupuestos, setPresupuestos] = useState([]);
  const [asistencias, setAsistencias] = useState([]);
  const [talleres, setTalleres] = useState([]);
  const [consumo, setConsumo] = useState(null);
  const [loading, setLoading] = useState(true);
  const [notificaciones, setNotificaciones] = useState([]);
  const [confirmandoVehiculoId, setConfirmandoVehiculoId] = useState(null);
  const [errorNotificaciones, setErrorNotificaciones] = useState('');
  const [errorCarga, setErrorCarga] = useState('');

  // Modals state
  const [selectedHistorialId, setSelectedHistorialId] = useState(null);
  const [selectedMaintVehiculo, setSelectedMaintVehiculo] = useState(null);
  const [showAddVehicle, setShowAddVehicle] = useState(false);
  const [showQuoteModal, setShowQuoteModal] = useState(false);
  const [rateTarget, setRateTarget] = useState(null);
  const [trackingSos, setTrackingSos] = useState(null);

  // Quick edit KM
  const [editingKmId, setEditingKmId] = useState(null);
  const [newKmValue, setNewKmValue] = useState('');

  useEffect(() => {
    loadData();
  }, [currentUser, sosRefreshKey]);

  // Polling liviano de asistencias para que el banner SOS se actualice solo
  useEffect(() => {
    const timer = setInterval(refreshAsistencias, 8000);
    return () => clearInterval(timer);
  }, [currentUser]);

  const refreshAsistencias = async () => {
    try {
   const aData = currentUser?.id ? await api.getAsistencias(null, currentUser.id) : [];
      if (Array.isArray(aData)) setAsistencias(aData);
    } catch (err) {
      console.error(err);
    }
  };

  const loadData = async () => {
    if (!currentUser?.id) {
      setVehiculos([]);
      setPresupuestos([]);
      setAsistencias([]);
      setNotificaciones([]);
      setErrorNotificaciones('');
      setLoading(false);
      return;
    }
    try {
      setLoading(true);
      setErrorCarga('');
      const ownerId = currentUser.id;
      const [vData, pData, aData, tData, cData] = await Promise.all([
        api.getVehiculos(ownerId),
        api.getPresupuestos(null, ownerId),
        api.getAsistencias(null, ownerId),
        api.getTalleres(),
        api.getConsumoUsuario(ownerId).catch(() => null),
      ]);
      if (!Array.isArray(vData)) {
        throw new Error(vData?.error || 'Respuesta inválida del servidor al obtener vehículos.');
      }
      setVehiculos(vData);
      setPresupuestos(Array.isArray(pData) ? pData : []);
      setAsistencias(Array.isArray(aData) ? aData : []);
      setTalleres(Array.isArray(tData) ? tData : []);
      if (cData && !cData.error) setConsumo(cData);
      try {
        const nData = await api.getNotificacionesMantenimiento(ownerId);
        setNotificaciones(Array.isArray(nData) ? nData : []);
        setErrorNotificaciones('');
      } catch (err) {
        console.error('Error al cargar notificaciones:', err);
        setErrorNotificaciones('No se pudieron cargar los recordatorios de mantenimiento.');
      }
    } catch (err) {
      console.error(err);
      setErrorCarga(err?.message || 'No se pudo conectar con el servidor para cargar tus vehículos.');
    } finally {
      setLoading(false);
    }
  };

  const handleRealizado = async (notificacion) => {
  if (!currentUser?.id || confirmandoVehiculoId !== null) return;
  setConfirmandoVehiculoId(notificacion.vehiculo_id);
  setErrorNotificaciones('');
  try {
    const ids = notificacion.mantenimientos.map(m => m.mantenimiento_id);
    await api.confirmarNotificacionesMantenimiento(currentUser.id, notificacion.vehiculo_id, ids);
    setNotificaciones(prev => prev.filter(n => n.vehiculo_id !== notificacion.vehiculo_id));
  } catch (err) {
    console.error('Error al confirmar mantenimiento:', err);
    setErrorNotificaciones('No se pudo guardar la confirmación. Intentá nuevamente.');
  } finally {
    setConfirmandoVehiculoId(null);
  }
};



  const handleUpdateKm = async (id) => {
    if (!newKmValue) return;
    try {
      await api.updateVehiculo(id, { kilometraje: parseInt(newKmValue) });
      setEditingKmId(null);
      setNewKmValue('');
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const handleUpdatePresupuesto = async (id, estado) => {
    try {
      await api.updatePresupuesto(id, { estado });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  // Find active SOS
  const activeSos = asistencias.find(a => ['solicitada', 'asignada', 'en_camino', 'en_lugar'].includes(a.estado));

  return (
    <div className="space-y-8 pb-12">
      
      {/* Cabecera Propietario */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-5">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 sm:w-14 sm:h-14 rounded-xl bg-slate-900 text-white font-bold text-lg flex items-center justify-center flex-shrink-0">
            <User className="w-6 h-6" />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
                Hola, {currentUser?.nombre_completo || 'Juan Carlos Pérez'}
              </h1>
              <span className="text-xs font-medium text-emerald-700 bg-emerald-50 border border-emerald-200 px-2 py-0.5 rounded-md">
                Cuenta activa
              </span>
              {consumo?.plan && (
                <>
                  <span className="inline-flex items-center gap-1 text-xs font-semibold text-blue-700 bg-blue-50 border border-blue-200 px-2.5 py-0.5 rounded-md">
                    <Crown className="w-3.5 h-3.5 text-amber-500" />
                    Plan {consumo.plan.nombre}
                  </span>
                  {onOpenPlanes && consumo.plan.codigo !== 'propietario_full' && (
                    <button
                      type="button"
                      onClick={onOpenPlanes}
                      className="text-xs font-semibold text-slate-900 bg-cyan-100 hover:bg-cyan-200 border border-cyan-300 px-2.5 py-0.5 rounded-md transition-colors"
                    >
                      Mejorar plan
                    </button>
                  )}
                </>
              )}
            </div>
            <p className="text-xs sm:text-sm text-slate-500 mt-0.5 tabular-nums">
              Tenés <strong className="font-semibold text-slate-800">{vehiculos.length} {vehiculos.length === 1 ? 'vehículo' : 'vehículos'}</strong> registrados con historial y alertas al día.
            </p>
            {consumo?.plan && (
              <div className="flex flex-wrap items-center gap-2 mt-2 text-[11px] tabular-nums">
                <span className={`px-2 py-0.5 rounded-md border font-medium ${
                  consumo.vehiculos_en_limite
                    ? 'bg-amber-50 border-amber-200 text-amber-800'
                    : 'bg-slate-50 border-slate-200 text-slate-700'
                }`}>
                  Vehículos: <strong>{consumo.vehiculos_actuales}</strong> / {consumo.plan.limite_vehiculos ?? 'Ilimitados'}
                </span>
                <span className={`px-2 py-0.5 rounded-md border font-medium ${
                  consumo.estado_cupo === 'excedido_sos'
                    ? 'bg-red-50 border-red-200 text-red-700'
                    : consumo.eventos_en_limite
                    ? 'bg-amber-50 border-amber-200 text-amber-800'
                    : 'bg-slate-50 border-slate-200 text-slate-700'
                }`}>
                  Eventos del mes: <strong>{consumo.eventos_mes}</strong> / {consumo.plan.limite_eventos_mes ?? 'Ilimitados'}
                  {consumo.excedente_sos > 0 && ` (+${consumo.excedente_sos} SOS fuera de plan)`}
                </span>
              </div>
            )}
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          {onOpenProfile && (
            <button
              type="button"
              onClick={onOpenProfile}
              className="flex items-center gap-1.5 bg-white hover:bg-slate-50 text-slate-700 border border-slate-200 px-3.5 py-2 rounded-xl font-medium text-xs sm:text-sm transition-colors"
            >
              <User className="w-4 h-4 text-slate-500" /> Mi perfil
            </button>
          )}
          <button
            type="button"
            onClick={() => setShowQuoteModal(true)}
            className="flex items-center gap-1.5 bg-slate-100 hover:bg-slate-200/80 text-slate-800 px-3.5 py-2 rounded-xl font-semibold text-xs sm:text-sm transition-colors"
          >
            <FileText className="w-4 h-4 text-blue-600" /> Pedir presupuesto
          </button>
          <button
            type="button"
            onClick={() => setShowAddVehicle(true)}
            className="flex items-center gap-1.5 bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-xl font-semibold text-xs sm:text-sm shadow-sm transition-colors"
          >
            <Plus className="w-4 h-4" /> Agregar vehículo
          </button>
        </div>
      </div>

      {/* Alerta de Asistencia Activa (Si hay un SOS en curso) */}
      {activeSos && (
        <div className={`rounded-2xl p-5 text-white shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4 border ${
          activeSos.estado === 'solicitada'
            ? 'bg-red-600 border-red-700'
            : 'bg-red-700 border-red-800'
        }`}>
          <div className="flex items-center gap-3">
            <div className="p-2.5 bg-white/15 rounded-xl flex-shrink-0">
              <AlertCircle className="w-5 h-5 text-white" />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-xs font-semibold bg-white/20 px-2 py-0.5 rounded-md">
                  Auxilio activo ({activeSos.tipo_asistencia})
                </span>
                <span className={`text-xs px-2 py-0.5 rounded-md font-semibold ${
                  activeSos.estado === 'solicitada'
                    ? 'bg-amber-200 text-amber-950'
                    : 'bg-white/15 text-white'
                }`}>
                  {activeSos.estado === 'solicitada' ? 'Pendiente de confirmación' : activeSos.estado.replace('_', ' ')}
                </span>
              </div>
              <h3 className="text-base sm:text-lg font-bold mt-1">
                {activeSos.estado === 'solicitada'
                  ? 'Solicitud enviada, aguardando confirmación del móvil...'
                  : `${activeSos.proveedor_nombre} aceptó tu solicitud de auxilio`}
              </h3>
              <p className="text-xs text-red-100 tabular-nums">
                {activeSos.estado === 'solicitada'
                  ? `Lugar: ${activeSos.direccion_incidente} • Aguardando salida del prestador`
                  : `Lugar: ${activeSos.direccion_incidente} • Llegada estimada: ${activeSos.tiempo_estimado_min} min`}
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setTrackingSos(activeSos)}
              className="flex items-center gap-2 bg-white text-red-700 font-semibold px-4 py-2 rounded-xl text-xs shadow-sm hover:bg-red-50 transition-colors"
            >
              <Navigation className="w-4 h-4" /> Seguir en el mapa
            </button>
            {activeSos.estado !== 'solicitada' && activeSos.proveedor_telefono && (
              <a
                href={`tel:${activeSos.proveedor_telefono}`}
                className="w-9 h-9 flex items-center justify-center bg-white/15 hover:bg-white/25 text-white rounded-xl border border-white/25 transition-colors"
                title="Llamar al proveedor"
              >
                <Phone className="w-4 h-4" />
              </a>
            )}
          </div>
        </div>
      )}


      {/* Error de conexión con backend */}
      {errorCarga && (
        <div role="alert" className="bg-red-50 border border-red-200 rounded-xl p-4 text-sm text-red-700 flex items-center justify-between gap-3">
          <span>{errorCarga}</span>
          <button
            type="button"
            onClick={loadData}
            className="text-xs font-semibold bg-white border border-red-200 hover:bg-red-100 px-3 py-1.5 rounded-lg text-red-700 flex-shrink-0"
          >
            Reintentar
          </button>
        </div>
      )}

      {/* Notificaciones dinámicas de mantenimiento */}
      {errorNotificaciones && (
        <div role="alert" className="bg-red-50 border border-red-200 rounded-xl p-3 text-sm text-red-700">
          {errorNotificaciones}
        </div>
      )}
      {notificaciones.map((n) => (
        <div key={n.vehiculo_id} className="bg-amber-50 border border-amber-200 rounded-2xl p-4 flex flex-col sm:flex-row sm:items-start gap-3">
          <AlertTriangle className="w-5 h-5 text-amber-600 flex-shrink-0 mt-0.5" />
          <div className="flex-1 text-sm text-amber-900">
            <span className="font-bold">
              Recordatorio de mantenimiento: {n.vehiculo} ({n.patente})
            </span>
            <p className="text-xs text-amber-800 mt-1">
              Kilometraje registrado: {Number(n.kilometraje_actual || 0).toLocaleString('es-AR')} km.
            </p>
            <div className="mt-2 space-y-1">
              {n.mantenimientos.map((m) => (
                <p key={m.mantenimiento_id} className="text-xs text-amber-900">
                  <span className="font-semibold">• {m.tipo_servicio}:</span>{' '}
                  {m.kilometros_restantes <= 0
                    ? `Service vencido por ${Math.abs(m.kilometros_restantes).toLocaleString('es-AR')} km.`
                    : `Próximo a los ${Number(m.proximo_kilometraje).toLocaleString('es-AR')} km. Restan ${m.kilometros_restantes.toLocaleString('es-AR')} km.`}
                </p>
              ))}
            </div>
            <p className="text-[11px] text-amber-700 mt-2">
              Recordatorio basado en el último kilometraje registrado en AutoHub.
            </p>
          </div>
          <div className="flex flex-wrap gap-2">
            <button
              type="button"
              onClick={() => setShowQuoteModal(true)}
              className="text-xs bg-white border border-amber-300 text-amber-800 font-bold px-3 py-2 rounded-lg hover:bg-amber-100 transition-colors"
            >
              Pedir Presupuesto
            </button>
            <button
              type="button"
              onClick={() => handleRealizado(n)}
              disabled={confirmandoVehiculoId !== null}
              className="text-xs bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white font-bold px-3 py-2 rounded-lg flex items-center gap-1.5 transition-colors"
            >
              <CheckCircle className="w-4 h-4" />
              {confirmandoVehiculoId === n.vehiculo_id ? 'Guardando...' : 'Realizado'}
            </button>
          </div>
        </div>
      ))}


      {/* Sección 1: Tus Vehículos */}
      <div>
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-xl font-extrabold text-slate-900">Tus Vehículos</h2>
            <p className="text-xs text-slate-500">Administrá las unidades, seguros y alertas de mantenimiento</p>
          </div>
          <button
            onClick={() => setShowAddVehicle(true)}
            className="text-xs font-bold text-blue-600 hover:text-blue-700 flex items-center gap-1"
          >
            <Plus className="w-4 h-4" /> Nuevo Auto
          </button>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5">
          {vehiculos.map((v) => (
            <div 
              key={v.id} 
              className="bg-white border border-slate-200/90 rounded-2xl p-5 shadow-sm hover:shadow-md transition-all flex flex-col justify-between"
            >
              <div>
                {/* Header de la Card */}
                <div className="flex items-start justify-between mb-3">
                  <div>
                    <span className="text-[11px] font-bold tracking-wider uppercase text-blue-600 bg-blue-50 px-2 py-0.5 rounded-md">
                      {v.combustible} • {v.anio}
                    </span>
                    <h3 className="text-lg font-bold text-slate-900 mt-1">
                      {v.marca} {v.modelo}
                    </h3>
                  </div>
                  <span className="font-mono text-xs font-bold bg-slate-900 text-white px-2.5 py-1 rounded-md tracking-wider whitespace-nowrap flex-shrink-0">
                    {v.patente}
                  </span>
                </div>

                {/* Métricas del auto */}
                <div className="space-y-2 py-3 border-y border-slate-100 text-xs">
                  <div className="flex justify-between items-center">
                    <span className="text-slate-500 font-medium flex items-center gap-1.5">
                      <Gauge className="w-3.5 h-3.5 text-slate-400" /> Odómetro:
                    </span>
                    {editingKmId === v.id ? (
                      <div className="flex items-center gap-1">
                        <input
                          type="number"
                          value={newKmValue}
                          onChange={(e) => setNewKmValue(e.target.value)}
                          placeholder={v.kilometraje}
                          className="w-20 px-1.5 py-0.5 text-xs border border-blue-400 rounded focus:outline-none"
                        />
                        <button
                          onClick={() => handleUpdateKm(v.id)}
                          className="text-[10px] bg-blue-600 text-white px-2 py-0.5 rounded font-bold"
                        >
                          OK
                        </button>
                        <button
                          onClick={() => setEditingKmId(null)}
                          className="text-[10px] text-slate-500 px-1"
                        >
                          ✕
                        </button>
                      </div>
                    ) : (
                      <button
                        type="button"
                        onClick={() => { setEditingKmId(v.id); setNewKmValue(v.kilometraje); }}
                        className="font-semibold text-slate-900 hover:text-blue-600 inline-flex items-center gap-1.5 tabular-nums"
                        title="Hacé clic para actualizar el kilometraje"
                      >
                        <span>{v.kilometraje.toLocaleString('es-AR')} km</span>
                        <Pencil className="w-3 h-3 text-slate-400" />
                      </button>
                    )}
                  </div>

                  <div className="flex justify-between items-center">
                    <span className="text-slate-500 font-medium flex items-center gap-1.5">
                      <Shield className="w-3.5 h-3.5 text-slate-400" /> Seguro:
                    </span>
                    <span className="font-semibold text-slate-700 truncate max-w-[170px]" title={v.poliza_seguro}>
                      {v.poliza_seguro}
                    </span>
                  </div>
                </div>
              </div>

              {/* Botones de Acción */}
              <div className="mt-4 pt-3 flex flex-col gap-2">
                <button
                  onClick={() => setSelectedHistorialId(v.id)}
                  className="w-full py-2 bg-slate-900 hover:bg-slate-800 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-2 shadow-sm transition-colors"
                >
                  <Clock className="w-3.5 h-3.5" /> Ver Historial Completo
                </button>
                <div className="grid grid-cols-2 gap-2">
                  <button
                    onClick={() => setSelectedMaintVehiculo(v)}
                    className="py-1.5 bg-blue-50 hover:bg-blue-100 text-blue-700 border border-blue-200 rounded-xl text-[11px] font-bold flex items-center justify-center gap-1 transition-colors"
                  >
                    <Wrench className="w-3 h-3" /> Cargar Service
                  </button>
                  <button
                    onClick={() => {
                      onOpenSos();
                    }}
                    className="py-1.5 bg-red-50 hover:bg-red-100 text-red-700 border border-red-200 rounded-xl text-[11px] font-bold flex items-center justify-center gap-1 transition-colors"
                  >
                    <AlertCircle className="w-3 h-3 text-red-600" /> Pedir Auxilio
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      </div>

      {/* Sección 2: Presupuestos Solicitados */}
      <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Tus Presupuestos Solicitados</h2>
            <p className="text-xs text-slate-500">Cotizaciones de talleres para reparaciones y mantenimiento</p>
          </div>
          <button
            onClick={() => setShowQuoteModal(true)}
            className="text-xs bg-slate-900 text-white font-bold px-3 py-1.5 rounded-xl hover:bg-slate-800 transition-colors"
          >
            + Nueva Consulta
          </button>
        </div>

        {presupuestos.length === 0 ? (
          <p className="text-xs text-slate-400 py-4">No tenés solicitudes de presupuesto pendientes.</p>
        ) : (
          <div className="space-y-3">
            {presupuestos.map((p) => (
              <div 
                key={p.id}
                className="border border-slate-200 rounded-xl p-4 flex flex-col md:flex-row md:items-center justify-between gap-4 bg-slate-50/50 hover:bg-white transition-colors"
              >
                <div className="space-y-1">
                  <div className="flex items-center gap-2">
                    <span className="font-bold text-slate-900 text-sm">{p.taller_nombre}</span>
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full uppercase ${
                      p.estado === 'cotizado' ? 'bg-amber-100 text-amber-800 border border-amber-300' :
                      p.estado === 'aceptado' ? 'bg-emerald-100 text-emerald-800 border border-emerald-300' :
                      p.estado === 'rechazado' ? 'bg-rose-100 text-rose-800 border border-rose-300' :
                      'bg-slate-200 text-slate-700'
                    }`}>
                      {p.estado}
                    </span>
                    <span className="text-[11px] text-slate-400">• {p.vehiculo_info}</span>
                  </div>
                  <p className="text-xs text-slate-600">{p.descripcion_problema}</p>
                  {p.detalle_items && (
                    <div className="text-xs bg-white p-2 rounded-lg border border-slate-200 text-slate-700 whitespace-pre-line mt-1">
                      {p.detalle_items}
                    </div>
                  )}
                </div>

                <div className="flex items-center justify-between md:flex-col md:items-end gap-2">
                  {p.monto_estimado > 0 && (
                    <div className="text-right">
                      <div className="text-[10px] text-slate-400 font-semibold uppercase">Cotización</div>
                      <div className="text-lg font-bold text-slate-900 tabular-nums">
                        ${p.monto_estimado.toLocaleString('es-AR')}
                      </div>
                    </div>
                  )}
                  {p.estado === 'cotizado' && (
                    <div className="flex items-center gap-2">
                      <button
                        onClick={() => handleUpdatePresupuesto(p.id, 'aceptado')}
                        className="px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg text-xs font-bold shadow-sm"
                      >
                        Aceptar
                      </button>
                      <button
                        onClick={() => handleUpdatePresupuesto(p.id, 'rechazado')}
                        className="px-3 py-1 bg-slate-200 hover:bg-slate-300 text-slate-700 rounded-lg text-xs font-semibold"
                      >
                        Rechazar
                      </button>
                    </div>
                  )}
                </div>
              </div>
            ))}
          </div>
        )}
      </div>

      {/* Mapa de establecimientos aprobados */}
      <MapaEstablecimientos talleres={talleres} onPedirPresupuesto={() => setShowQuoteModal(true)} />

      {/* Sección 3: Calificar Talleres y Asistencias */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-start gap-3">
          <div className="w-10 h-10 rounded-xl bg-amber-50 border border-amber-200 flex items-center justify-center flex-shrink-0">
            <Star className="w-5 h-5 text-amber-500 fill-amber-400" />
          </div>
          <div>
            <h3 className="font-bold text-base text-slate-900">
              ¿Usaste recientemente un taller o servicio de auxilio?
            </h3>
            <p className="text-xs text-slate-500 mt-0.5">
              Dejá tu calificación para ayudar a otros conductores a elegir el mejor servicio.
            </p>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setRateTarget({ tipo: 'taller', id: talleres[0]?.id || 1, nombre: talleres[0]?.nombre || 'Taller Mecánico San Martín' })}
          className="bg-slate-900 hover:bg-slate-800 text-white font-semibold text-xs px-4 py-2.5 rounded-xl transition-colors whitespace-nowrap self-start sm:self-center"
        >
          Dejar calificación
        </button>
      </div>

      {/* Modals */}
      {selectedHistorialId && (
        <HistorialModal
          vehiculoId={selectedHistorialId}
          onClose={() => setSelectedHistorialId(null)}
        />
      )}

      {selectedMaintVehiculo && (
        <MaintenanceModal
          vehiculo={selectedMaintVehiculo}
          talleres={talleres}
          onClose={() => setSelectedMaintVehiculo(null)}
          onSuccess={() => {
            loadData();
            setSelectedMaintVehiculo(null);
          }}
        />
      )}

      {showAddVehicle && (
          <VehiclesModal
              currentUser={currentUser}
              consumo={consumo}
              onOpenPlanes={() => {
                  setShowAddVehicle(false);
                  if (onOpenPlanes) onOpenPlanes();
              }}
              onClose={() => setShowAddVehicle(false)}
              onSuccess={() => {
                  loadData();
                  setShowAddVehicle(false);
              }}
          />
      )}

      {showQuoteModal && (
        <QuoteModal
          vehiculos={vehiculos}
          talleres={talleres}
          currentUser={currentUser}
          consumo={consumo}
          onOpenPlanes={() => {
            setShowQuoteModal(false);
            if (onOpenPlanes) onOpenPlanes();
          }}
          onClose={() => setShowQuoteModal(false)}
          onSuccess={() => {
            loadData();
            setShowQuoteModal(false);
          }}
        />
      )}

      {rateTarget && (
        <RateModal
          target={rateTarget}
          onClose={() => setRateTarget(null)}
          onSuccess={() => {
            setRateTarget(null);
            alert('¡Gracias por tu calificación!');
          }}
        />
      )}

      {trackingSos && (
        <SosTrackingModal
          asistencia={trackingSos}
          vista="propietario"
          onClose={() => {
            setTrackingSos(null);
            refreshAsistencias();
          }}
        />
      )}

    </div>
  );
}