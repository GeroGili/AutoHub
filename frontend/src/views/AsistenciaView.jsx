import React, { useState, useEffect } from 'react';
import { 
  Truck, AlertCircle, Phone, Navigation, Clock, CheckCircle2, 
  MapPin, Shield, Check, XCircle, User, BatteryCharging, Fuel, Disc, Wrench
} from 'lucide-react';
import { api } from '../api';
import SosTrackingModal from '../components/SosTrackingModal';

const ESTADOS_ASISTENCIA = [
  { id: 'solicitada', label: 'Solicitada', color: 'bg-red-100 text-red-800' },
  { id: 'asignada', label: 'Asignada', color: 'bg-amber-100 text-amber-800' },
  { id: 'en_camino', label: 'En Camino', color: 'bg-blue-100 text-blue-800' },
  { id: 'en_lugar', label: 'En el Lugar', color: 'bg-indigo-100 text-indigo-800' },
  { id: 'finalizada', label: 'Finalizada', color: 'bg-emerald-100 text-emerald-800' },
];

export default function AsistenciaView({ currentUser }) {
  const [asistencias, setAsistencias] = useState([]);
  const [proveedor, setProveedor] = useState(null);
  const [loading, setLoading] = useState(true);
  const [trackingSos, setTrackingSos] = useState(null);

  const provId = currentUser?.proveedor_id || 1;

  useEffect(() => {
    loadData();
    // Poll every 8s for live emergency tickets
    const timer = setInterval(loadData, 8000);
    return () => clearInterval(timer);
  }, [currentUser]);

  const loadData = async () => {
    try {
      const [aData, pData] = await Promise.all([
        api.getAsistencias(provId),
        api.getProveedores()
      ]);
      setAsistencias(aData);
      if (pData.length > 0) setProveedor(pData[0]);
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateStatus = async (id, nuevoEstado) => {
    try {
      await api.updateAsistencia(id, { 
        estado: nuevoEstado,
        proveedor_id: provId
      });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const handleAdjustEta = async (id, min) => {
    try {
      await api.updateAsistencia(id, { tiempo_estimado_min: min });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const activas = asistencias.filter(a => ['solicitada', 'asignada', 'en_camino', 'en_lugar'].includes(a.estado));
  const historicas = asistencias.filter(a => a.estado === 'finalizada' || a.estado === 'cancelada');

  return (
    <div className="space-y-6 pb-12">
      
      {/* Header Central de Auxilio */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-5">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 sm:w-14 sm:h-14 rounded-xl bg-red-50 border border-red-200 flex items-center justify-center text-red-600 relative flex-shrink-0">
            <Truck className="w-6 h-6" />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="bg-red-50 text-red-700 text-xs font-medium px-2 py-0.5 rounded-md border border-red-200">
                Central de despacho 24 hs
              </span>
              {proveedor?.rubro_nombre && (
                <span className="bg-slate-100 text-slate-700 text-[11px] font-semibold px-2 py-0.5 rounded-md border border-slate-200">
                  {proveedor.rubro_nombre}
                </span>
              )}
              <span className="text-xs text-slate-500">{proveedor?.cobertura_zona || 'CABA y AMBA'}</span>
            </div>
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight mt-1">
              {proveedor?.nombre || 'Grúas & Auxilio Rápido 24hs'}
            </h1>
            <p className="text-xs text-slate-500 mt-0.5 tabular-nums">
              Operador: <strong className="font-semibold text-slate-700">{currentUser?.nombre_completo || 'Carlos Méndez'}</strong> • Unidades disponibles: {proveedor?.unidades_disponibles ?? 5} • Tel: {proveedor?.telefono || '+54 11 3344-9988'}
            </p>
          </div>
        </div>

        <div className="flex items-center gap-3">
          <div className="bg-red-50 border border-red-200 rounded-xl px-5 py-2.5 text-center">
            <div className="text-xl font-bold text-red-600 tabular-nums">{activas.length}</div>
            <div className="text-[11px] text-red-800 font-medium">
              Emergencias activas
            </div>
          </div>
        </div>
      </div>

      {/* Radar de Incidentes en Curso */}
      <div className="space-y-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            {activas.length > 0 && (
              <span className="relative flex h-2.5 w-2.5">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-red-400 opacity-75"></span>
                <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-red-600"></span>
              </span>
            )}
            <h2 className="text-base sm:text-lg font-bold text-slate-900">
              Incidentes viales en curso
            </h2>
          </div>
          <span className="text-xs text-slate-500">Actualización automática cada 8 s</span>
        </div>

        {activas.length === 0 ? (
          <div className="bg-white border border-slate-200 rounded-3xl p-12 text-center text-slate-500">
            <CheckCircle2 className="w-12 h-12 text-emerald-500 mx-auto mb-2" />
            <h3 className="font-bold text-slate-800 text-base">Sin emergencias activas en este momento</h3>
            <p className="text-xs text-slate-400 mt-1">
              Todos los pedidos de auxilio han sido completados o se encuentran en espera de nuevas llamadas.
            </p>
          </div>
        ) : (
          <div className="grid grid-cols-1 gap-4">
            {activas.map((a) => (
              <div
                key={a.id}
                className="bg-white border-2 border-red-200 rounded-3xl p-6 shadow-md hover:shadow-lg transition-all flex flex-col lg:flex-row lg:items-center justify-between gap-6"
              >
                {/* Info del incidente */}
                <div className="space-y-3 flex-1">
                  <div className="flex flex-wrap items-center gap-2.5">
                    <span className="bg-red-600 text-white text-xs font-black px-3 py-1 rounded-xl uppercase tracking-wider flex items-center gap-1.5 shadow-sm">
                      <AlertCircle className="w-3.5 h-3.5" />
                      {a.tipo_asistencia}
                    </span>
                    <span className={`text-xs font-bold px-2.5 py-0.5 rounded-full uppercase ${
                      a.estado === 'solicitada' ? 'bg-red-100 text-red-700 animate-pulse font-extrabold ring-1 ring-red-400' :
                      a.estado === 'en_camino' ? 'bg-blue-100 text-blue-800' :
                      a.estado === 'en_lugar' ? 'bg-indigo-100 text-indigo-800' :
                      'bg-amber-100 text-amber-800'
                    }`}>
                      {a.estado === 'solicitada' ? 'NUEVA SOLICITUD (PENDIENTE)' : a.estado.replace('_', ' ')}
                    </span>
                    <span className="text-xs text-slate-400 font-medium">
                      Pedido a las: {a.fecha_solicitud}
                    </span>
                  </div>

                  <div>
                    <h3 className="text-lg font-black text-slate-900">{a.vehiculo_info}</h3>
                    <div className="flex items-center gap-2 text-xs text-slate-600 mt-0.5">
                      <MapPin className="w-3.5 h-3.5 text-red-500 flex-shrink-0" />
                      <strong className="text-slate-800">{a.direccion_incidente}</strong>
                    </div>
                  </div>

                  <p className="text-xs text-slate-600 bg-slate-50 p-2.5 rounded-xl border border-slate-200">
                    <strong className="text-slate-800">Detalle de la falla:</strong> {a.descripcion}
                  </p>

                  <div className="flex flex-wrap items-center gap-4 text-xs text-slate-600">
                    <div className="flex items-center gap-1.5">
                      <User className="w-3.5 h-3.5 text-slate-400" />
                      <span>Conductor: <strong className="text-slate-800">{a.usuario_nombre}</strong></span>
                    </div>
                    <div className="flex items-center gap-1.5">
                      <Phone className="w-3.5 h-3.5 text-slate-400" />
                      <span>Teléfono: <strong className="text-slate-800">{a.telefono_contacto}</strong></span>
                    </div>
                  </div>
                </div>

                {/* Status & Actions Box */}
                <div className="bg-slate-50 border border-slate-200 p-5 rounded-2xl flex flex-col gap-3 min-w-[280px]">
                  <div className="flex items-center justify-between pb-2 border-b border-slate-200 text-xs">
                    <span className="text-slate-500 font-semibold">ETA Estimado:</span>
                    <div className="flex items-center gap-1">
                      <input
                        type="number"
                        defaultValue={a.tiempo_estimado_min}
                        onBlur={(e) => handleAdjustEta(a.id, parseInt(e.target.value || 15))}
                        className="w-14 px-1.5 py-0.5 text-center font-bold text-xs bg-white border border-slate-300 rounded"
                      />
                      <span className="font-bold text-slate-700">min</span>
                    </div>
                  </div>

                  {/* Pasos de Estado */}
                  <div className="flex flex-col gap-1.5">
                    {a.estado === 'solicitada' && (
                      <button
                        onClick={() => handleUpdateStatus(a.id, 'asignada')}
                        className="w-full py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-black shadow-md shadow-emerald-600/30 transition-all flex items-center justify-center gap-1.5"
                      >
                        <Check className="w-4 h-4" /> Aceptar Emergencia
                      </button>
                    )}

                    {a.estado === 'asignada' && (
                      <button
                        onClick={() => handleUpdateStatus(a.id, 'en_camino')}
                        className="w-full py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-bold shadow transition-colors flex items-center justify-center gap-1.5"
                      >
                        <Navigation className="w-4 h-4" /> Despachar Móvil / En Camino
                      </button>
                    )}

                    {a.estado === 'en_camino' && (
                      <button
                        onClick={() => handleUpdateStatus(a.id, 'en_lugar')}
                        className="w-full py-2.5 bg-amber-600 hover:bg-amber-700 text-white rounded-xl text-xs font-bold shadow transition-colors flex items-center justify-center gap-1.5"
                      >
                        <MapPin className="w-4 h-4" /> Arribo al Lugar
                      </button>
                    )}

                    {a.estado === 'en_lugar' && (
                      <button
                        onClick={() => handleUpdateStatus(a.id, 'finalizada')}
                        className="w-full py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-xl text-xs font-bold shadow transition-colors flex items-center justify-center gap-1.5"
                      >
                        <CheckCircle2 className="w-4 h-4" /> Finalizar Auxilio
                      </button>
                    )}

                    <div className="grid grid-cols-2 gap-1.5">
                      <button
                        type="button"
                        onClick={() => setTrackingSos(a)}
                        className="w-full py-2 border border-slate-300 hover:bg-slate-100 text-slate-700 rounded-xl text-xs font-bold transition-colors flex items-center justify-center gap-1.5"
                      >
                        <MapPin className="w-3.5 h-3.5 text-red-600" /> Ver en mapa
                      </button>
                      <a
                        href={`tel:${a.telefono_contacto}`}
                        className="w-full py-2 border border-slate-300 hover:bg-slate-100 text-slate-700 rounded-xl text-xs font-bold transition-colors flex items-center justify-center gap-1.5"
                      >
                        <Phone className="w-3.5 h-3.5 text-blue-600" /> Llamar
                      </a>
                    </div>
                  </div>
                </div>

              </div>
            ))}
          </div>
        )}
      </div>

      {/* Historial de Asistencias Completadas */}
      <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm space-y-4">
        <h3 className="font-bold text-base text-slate-900">Historial de Auxilios Concluidos</h3>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 text-slate-500 font-bold uppercase border-b border-slate-200">
              <tr>
                <th className="p-3">Fecha</th>
                <th className="p-3">Vehículo</th>
                <th className="p-3">Tipo Auxilio</th>
                <th className="p-3">Ubicación</th>
                <th className="p-3">Estado</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {historicas.map((h) => (
                <tr key={h.id}>
                  <td className="p-3 text-slate-500">{h.fecha_solicitud}</td>
                  <td className="p-3 font-bold text-slate-900">{h.vehiculo_info}</td>
                  <td className="p-3">{h.tipo_asistencia}</td>
                  <td className="p-3 text-slate-600 truncate max-w-[200px]">{h.direccion_incidente}</td>
                  <td className="p-3">
                    <span className="bg-emerald-100 text-emerald-800 font-bold px-2 py-0.5 rounded-full text-[10px] uppercase">
                      {h.estado}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {trackingSos && (
        <SosTrackingModal
          asistencia={trackingSos}
          vista="proveedor"
          onClose={() => {
            setTrackingSos(null);
            loadData();
          }}
        />
      )}

    </div>
  );
}
