import React, { useState, useEffect } from 'react';
import { 
  Car, Wrench, AlertTriangle, Shield, Plus, Clock, FileText, 
  MapPin, CheckCircle, XCircle, Star, Phone, Gauge, Sparkles, AlertCircle, ArrowRight, User, Navigation
} from 'lucide-react';
import { api } from '../api';
import HistorialModal from '../components/HistorialModal';
import MaintenanceModal from '../components/MaintenanceModal';
import QuoteModal from '../components/QuoteModal';
import VehiclesModal from '../components/VehiclesModal';
import RateModal from '../components/RateModal';
import SosTrackingModal from '../components/SosTrackingModal';
import MapaEstablecimientos from '../components/MapaEstablecimientos';

export default function PropietarioView({ currentUser, onOpenSos }) {
  const [vehiculos, setVehiculos] = useState([]);
  const [presupuestos, setPresupuestos] = useState([]);
  const [asistencias, setAsistencias] = useState([]);
  const [talleres, setTalleres] = useState([]);
  const [loading, setLoading] = useState(true);
  const [notificaciones, setNotificaciones] = useState([]);
  const [confirmandoVehiculoId, setConfirmandoVehiculoId] = useState(null);
  const [errorNotificaciones, setErrorNotificaciones] = useState('');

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
  }, [currentUser]);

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
      const ownerId = currentUser.id;
      const [vData, pData, aData, tData] = await Promise.all([
        api.getVehiculos(ownerId),
        api.getPresupuestos(null, ownerId),
        api.getAsistencias(null, ownerId),
        api.getTalleres()
      ]);
      setVehiculos(vData);
      setPresupuestos(pData);
      setAsistencias(aData);
      setTalleres(tData);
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
      
      {/* Banner Bienvenida & Perfil Propietario */}
      <div className="bg-gradient-to-r from-slate-900 via-slate-800 to-blue-950 rounded-3xl p-6 sm:p-8 text-white shadow-xl relative overflow-hidden">
        <div className="absolute right-0 top-0 bottom-0 w-1/3 bg-blue-600/10 rounded-full blur-3xl pointer-events-none"></div>
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-6">
          <div className="flex items-center gap-4">
            <div className="w-16 h-16 rounded-2xl bg-blue-600/30 border border-blue-400/30 shadow-inner flex items-center justify-center text-blue-400">
              <User className="w-8 h-8" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="bg-emerald-500/20 text-emerald-400 text-xs font-bold px-2 py-0.5 rounded-full border border-emerald-500/30">
                  Plan Gratuito Activo
                </span>
                <span className="text-xs text-slate-400">ID Usuario: #{currentUser?.id || '101'}</span>
              </div>
              <h1 className="text-2xl sm:text-3xl font-black mt-1">
                {currentUser?.nombre_completo || 'Juan Carlos Pérez'}
              </h1>
              <p className="text-sm text-slate-300">
                Tu cochera digital cuenta con <strong className="text-white">{vehiculos.length} vehículos</strong> registrados y trazabilidad en tiempo real.
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-3">
            <button
              onClick={() => setShowAddVehicle(true)}
              className="flex items-center gap-2 bg-blue-600 hover:bg-blue-500 text-white px-4 py-2.5 rounded-xl font-bold text-sm shadow-md transition-all active:scale-95"
            >
              <Plus className="w-4 h-4" /> Agregar Vehículo
            </button>
            <button
              onClick={() => setShowQuoteModal(true)}
              className="flex items-center gap-2 bg-slate-800 hover:bg-slate-700 text-slate-200 border border-slate-700 px-4 py-2.5 rounded-xl font-semibold text-sm transition-all"
            >
              <FileText className="w-4 h-4 text-blue-400" /> Pedir Presupuesto
            </button>
          </div>
        </div>
      </div>

      {/* Alerta de Asistencia Activa (Si hay un SOS en curso) */}
      {activeSos && (
        <div className={`rounded-2xl p-5 text-white shadow-xl flex flex-col md:flex-row md:items-center justify-between gap-4 ${
          activeSos.estado === 'solicitada'
            ? 'bg-gradient-to-r from-amber-600 via-rose-700 to-red-700 animate-pulse'
            : 'bg-gradient-to-r from-red-600 to-rose-700'
        }`}>
          <div className="flex items-center gap-3">
            <div className="p-3 bg-white/20 rounded-xl">
              <AlertCircle className="w-6 h-6 text-white" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <span className="text-xs font-extrabold uppercase bg-white/20 px-2 py-0.5 rounded">
                  Emergencia Activa ({activeSos.tipo_asistencia})
                </span>
                <span className={`text-xs px-2.5 py-0.5 rounded font-mono font-bold ${
                  activeSos.estado === 'solicitada'
                    ? 'bg-amber-300 text-amber-950 font-black'
                    : 'bg-red-950/60 text-white'
                }`}>
                  {activeSos.estado === 'solicitada' ? 'PENDIENTE DE CONFIRMACIÓN' : activeSos.estado.toUpperCase().replace('_', ' ')}
                </span>
              </div>
              <h3 className="text-lg font-bold mt-1">
                {activeSos.estado === 'solicitada'
                  ? 'Solicitud enviada • Aguardando confirmación del proveedor...'
                  : `${activeSos.proveedor_nombre} aceptó tu solicitud de auxilio`}
              </h3>
              <p className="text-xs text-red-100">
                {activeSos.estado === 'solicitada'
                  ? `Lugar: ${activeSos.direccion_incidente} • En espera de que el móvil confirme la salida`
                  : `Lugar: ${activeSos.direccion_incidente} • Arribo estimado: ${activeSos.tiempo_estimado_min} min`}
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => setTrackingSos(activeSos)}
              className="flex items-center gap-2 bg-white text-red-600 font-extrabold px-4 py-2 rounded-xl text-xs shadow hover:bg-red-50 transition-colors"
            >
              <Navigation className="w-4 h-4" /> Seguir en el mapa
            </button>
            {activeSos.estado !== 'solicitada' && activeSos.proveedor_telefono && (
              <a
                href={`tel:${activeSos.proveedor_telefono}`}
                className="w-9 h-9 flex items-center justify-center bg-white/20 hover:bg-white/30 text-white rounded-xl border border-white/30 transition-colors"
                title="Llamar al proveedor"
              >
                <Phone className="w-4 h-4" />
              </a>
            )}
          </div>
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
                  <span className="font-mono text-xs font-black bg-slate-900 text-white px-2.5 py-1 rounded-md border border-slate-700 tracking-wider">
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
                      <span 
                        onClick={() => { setEditingKmId(v.id); setNewKmValue(v.kilometraje); }}
                        className="font-bold text-slate-900 cursor-pointer hover:text-blue-600 hover:underline flex items-center gap-1"
                        title="Hacé clic para actualizar kilometraje"
                      >
                        {v.kilometraje.toLocaleString()} KM ✏️
                      </span>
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
                      <div className="text-lg font-black text-slate-900">
                        ${p.monto_estimado.toLocaleString()}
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
      <div className="bg-slate-900 text-white rounded-2xl p-6 shadow-md flex flex-col sm:flex-row items-center justify-between gap-4">
        <div>
          <h3 className="font-bold text-base flex items-center gap-2">
            <Star className="w-5 h-5 text-amber-400 fill-amber-400" />
            ¿Utilizaste recientemente un taller o grúa?
          </h3>
          <p className="text-xs text-slate-400 mt-0.5">
            Calificá la atención y ayudá a la comunidad AutoHub a mantener estándares de excelencia.
          </p>
        </div>
        <button
          onClick={() => setRateTarget({ tipo: 'taller', id: talleres[0]?.id || 1, nombre: talleres[0]?.nombre || 'Taller Mecánico San Martín' })}
          className="bg-amber-500 hover:bg-amber-600 text-slate-950 font-black text-xs px-4 py-2.5 rounded-xl shadow transition-colors whitespace-nowrap"
        >
          Dejar Calificación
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