import React, { useState, useEffect } from 'react';
import {
  X, Wrench, AlertTriangle, Shield, CheckCircle, Clock, Calendar,
  DollarSign, Award, ChevronRight, User, Building2, FileText, Package, Eye, Phone, Mail
} from 'lucide-react';
import { api } from '../api';

export default function HistorialModal({ vehiculoId, onClose }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [detalleSeleccionado, setDetalleSeleccionado] = useState(null);

  useEffect(() => {
    if (vehiculoId) {
      loadHistorial();
    }
  }, [vehiculoId]);

  const loadHistorial = async () => {
    try {
      setLoading(true);
      setError('');
      const res = await api.getHistorial(vehiculoId);
      if (!res || res.error || !Array.isArray(res.timeline)) {
        setError(res?.error || 'No se pudo cargar el historial del vehículo.');
        setData(null);
        return;
      }
      setData(res);
    } catch (err) {
      console.error('Error cargando historial:', err);
      setError('Error al conectar con el servidor para cargar el historial.');
    } finally {
      setLoading(false);
    }
  };

  if (!vehiculoId) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-3xl w-full max-h-[90vh] flex flex-col overflow-hidden">
        
        {/* Header */}
        <div className="px-6 py-5 border-b border-slate-200 flex items-start justify-between">
          <div>
            <div className="flex items-center gap-2 mb-1.5">
              <span className="bg-blue-50 text-blue-700 border border-blue-200 text-xs font-medium px-2.5 py-0.5 rounded-md">
                Historial del vehículo
              </span>
            </div>
            {data?.vehiculo ? (
              <div>
                <h2 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
                  {data.vehiculo.marca} {data.vehiculo.modelo} ({data.vehiculo.anio})
                </h2>
                <div className="flex flex-wrap items-center gap-3 text-slate-500 text-xs sm:text-sm mt-1 tabular-nums">
                  <span className="font-mono bg-slate-900 px-2 py-0.5 rounded text-white text-xs font-semibold">
                    {data.vehiculo.patente}
                  </span>
                  <span>• {data.vehiculo.kilometraje.toLocaleString('es-AR')} km</span>
                  <span>• {data.vehiculo.combustible}</span>
                </div>
              </div>
            ) : (
              <h2 className="text-xl font-bold text-slate-900">Cargando historial...</h2>
            )}
          </div>
          <button 
            onClick={onClose}
            className="p-1.5 text-slate-400 hover:text-slate-700 rounded-lg hover:bg-slate-100 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 overflow-y-auto flex-1 space-y-6">
          {loading ? (
            <div className="text-center py-12">
              <div className="w-10 h-10 border-4 border-blue-600 border-t-transparent rounded-full animate-spin mx-auto mb-3"></div>
              <p className="text-slate-500 font-medium">Recuperando registros y trazabilidad del vehículo...</p>
            </div>
          ) : error ? (
            <div className="p-4 bg-red-50 border border-red-200 text-red-700 text-sm rounded-xl">
              {error}
            </div>
          ) : data ? (
            <>
              {/* Alertas de Service Preventivo */}
              {data.alertas && data.alertas.length > 0 && (
                <div className="bg-amber-50 border border-amber-200 rounded-xl p-4 flex items-start gap-3 text-amber-900">
                  <AlertTriangle className="w-5 h-5 text-amber-600 flex-shrink-0 mt-0.5" />
                  <div>
                    <h4 className="font-semibold text-amber-800 text-sm">Alerta Preventiva de Mantenimiento</h4>
                    {data.alertas.map((alerta, idx) => (
                      <p key={idx} className="text-xs text-amber-700 mt-0.5">{alerta.mensaje}</p>
                    ))}
                  </div>
                </div>
              )}

              {/* Resumen Stats */}
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-2xl font-bold text-blue-600 tabular-nums">{data.resumen?.total_servicios ?? 0}</div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Services Preventivos</div>
                </div>
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-2xl font-bold text-indigo-600 tabular-nums">{data.resumen?.total_reparaciones ?? 0}</div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Órdenes de Taller</div>
                </div>
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-2xl font-bold text-red-600 tabular-nums">{data.resumen?.total_asistencias ?? 0}</div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Asistencias SOS</div>
                </div>
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-xl font-bold text-emerald-600 truncate tabular-nums">
                    ${Number(data.resumen?.gasto_total_acumulado ?? 0).toLocaleString('es-AR')}
                  </div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Inversión Total ($)</div>
                </div>
              </div>

              {/* Trazabilidad / Timeline */}
              <div>
                <h3 className="text-sm font-bold text-slate-800 uppercase tracking-wider mb-4 flex items-center gap-2">
                  <Clock className="w-4 h-4 text-blue-600" />
                  Línea de Vida y Trazabilidad (Timeline)
                </h3>

                {data.timeline.length === 0 ? (
                  <div className="text-center py-8 bg-slate-50 rounded-xl text-slate-500 text-sm">
                    Aún no hay registros cargados para este vehículo.
                  </div>
                ) : (
                  <div className="relative border-l-2 border-slate-200 ml-4 space-y-6">
                    {data.timeline.map((item, idx) => (
                      <div key={item.id} className="relative pl-6">
                        {/* Dot */}
                        <div className={`absolute -left-[9px] top-1.5 w-4 h-4 rounded-full border-2 border-white shadow-sm flex items-center justify-center ${
                          item.tipo.includes('Preventivo') ? 'bg-blue-600' :
                          item.tipo.includes('Taller') ? 'bg-indigo-600' : 'bg-red-500'
                        }`}></div>

                        <div className="bg-white border border-slate-200/80 rounded-xl p-4 shadow-sm hover:shadow transition-shadow">
                          <div className="flex flex-wrap items-center justify-between gap-2 mb-1">
                            <span className={`text-[11px] font-bold px-2 py-0.5 rounded-full uppercase tracking-wider ${
                              item.tipo.includes('Preventivo') ? 'bg-blue-50 text-blue-700 border border-blue-200' :
                              item.tipo.includes('Taller') ? 'bg-indigo-50 text-indigo-700 border border-indigo-200' :
                              'bg-red-50 text-red-700 border border-red-200'
                            }`}>
                              {item.tipo}
                            </span>
                            <div className="text-xs text-slate-400 flex items-center gap-1 font-medium">
                              <Calendar className="w-3.5 h-3.5" />
                              {item.fecha}
                            </div>
                          </div>

                          <h4 className="font-bold text-slate-900 text-base">{item.titulo}</h4>
                          <p className="text-slate-600 text-sm mt-1 leading-relaxed">{item.descripcion}</p>

                          {item.repuestos && (
                            <div className="mt-2 text-xs bg-slate-50 border border-slate-100 rounded-lg p-2 text-slate-600">
                              <span className="font-semibold text-slate-700">Repuestos/Insumos:</span> {item.repuestos}
                            </div>
                          )}

                          <div className="mt-3 pt-3 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-500">
                            <div className="flex flex-wrap items-center gap-3">
                              {item.kilometraje && (
                                <span className="font-medium text-slate-700">
                                  🚗 {item.kilometraje.toLocaleString()} KM
                                </span>
                              )}
                              <span>🏢 {item.entidad}</span>
                              {item.mecanico_nombre && (
                                <span className="text-slate-600 font-medium">
                                  👨‍🔧 Mecánico: <strong className="text-slate-800">{item.mecanico_nombre}</strong>
                                </span>
                              )}
                            </div>
                            <div className="flex items-center gap-2.5 ml-auto">
                              {item.costo > 0 && (
                                <span className="font-bold text-slate-900 text-sm">
                                  ${item.costo.toLocaleString()}
                                </span>
                              )}
                              {item.detalles && (
                                <button
                                  type="button"
                                  onClick={() => setDetalleSeleccionado(item)}
                                  className="px-3 py-1.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 border border-indigo-200 rounded-lg text-xs font-bold transition-colors flex items-center gap-1.5 shadow-sm"
                                >
                                  <Eye className="w-3.5 h-3.5" />
                                  Ver detalles
                                </button>
                              )}
                            </div>
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </>
          ) : null}
        </div>

        {/* Footer */}
        <div className="bg-slate-50 p-4 border-t border-slate-200 flex justify-between items-center text-xs text-slate-500">
          <span>Este historial acompaña al vehículo y puede ser compartido con talleres autorizados.</span>
          <button 
            onClick={onClose}
            className="px-4 py-2 bg-slate-800 text-white rounded-xl hover:bg-slate-900 font-medium transition-colors"
          >
            Cerrar
          </button>
        </div>
      </div>

      {/* Sub-Modal: Informe Técnico Completo de la Reparación (Opción A) */}
      {detalleSeleccionado && detalleSeleccionado.detalles && (
        <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/70 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl shadow-2xl max-w-2xl w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200">
            
            {/* Header Ficha Técnica */}
            <div className="bg-slate-900 text-white p-5 flex items-start justify-between border-b border-slate-800">
              <div className="flex items-center gap-3">
                <div className="w-11 h-11 rounded-xl bg-indigo-600 flex items-center justify-center text-white shadow-lg shadow-indigo-600/30">
                  <Wrench className="w-5 h-5" />
                </div>
                <div>
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="text-[10px] font-extrabold uppercase tracking-wider bg-indigo-500/20 text-indigo-300 border border-indigo-400/30 px-2 py-0.5 rounded-full">
                      {detalleSeleccionado.tipo}
                    </span>
                    <span className="font-mono text-xs font-bold text-slate-300">
                      {detalleSeleccionado.detalles.codigo_referencia}
                    </span>
                    <span className="text-[10px] font-bold uppercase px-2 py-0.5 rounded-full bg-emerald-500/20 text-emerald-300 border border-emerald-400/30">
                      {detalleSeleccionado.detalles.estado}
                    </span>
                  </div>
                  <h3 className="text-lg font-black mt-1">
                    Informe Técnico de Reparación
                  </h3>
                  {data?.vehiculo && (
                    <p className="text-xs text-slate-400">
                      {data.vehiculo.marca} {data.vehiculo.modelo} ({data.vehiculo.patente}) • Fecha: {detalleSeleccionado.fecha}
                    </p>
                  )}
                </div>
              </div>
              <button
                type="button"
                onClick={() => setDetalleSeleccionado(null)}
                className="text-slate-400 hover:text-white p-1.5 rounded-lg hover:bg-slate-800 transition-colors"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Cuerpo de la Ficha Técnica */}
            <div className="p-6 space-y-5 max-h-[75vh] overflow-y-auto">
              
              {/* Bloque 1: Mecánico que intervino y Taller */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div className="bg-indigo-50/70 border border-indigo-200/80 rounded-xl p-4 space-y-1.5">
                  <div className="flex items-center gap-2 text-indigo-700 font-bold text-xs uppercase tracking-wider">
                    <User className="w-4 h-4" />
                    Mecánico que Intervino
                  </div>
                  <div className="text-base font-black text-slate-900">
                    {detalleSeleccionado.detalles.mecanico_nombre}
                  </div>
                  {detalleSeleccionado.detalles.mecanico_username && (
                    <div className="text-xs font-mono text-indigo-700 font-semibold">
                      Usuario: @{detalleSeleccionado.detalles.mecanico_username}
                    </div>
                  )}
                  {detalleSeleccionado.detalles.mecanico_email && (
                    <div className="text-xs text-slate-600 flex items-center gap-1.5">
                      <Mail className="w-3.5 h-3.5 text-slate-400" />
                      {detalleSeleccionado.detalles.mecanico_email}
                    </div>
                  )}
                  {detalleSeleccionado.detalles.mecanico_telefono && (
                    <div className="text-xs text-slate-600 flex items-center gap-1.5">
                      <Phone className="w-3.5 h-3.5 text-slate-400" />
                      {detalleSeleccionado.detalles.mecanico_telefono}
                    </div>
                  )}
                </div>

                <div className="bg-slate-50 border border-slate-200 rounded-xl p-4 space-y-1.5">
                  <div className="flex items-center gap-2 text-slate-700 font-bold text-xs uppercase tracking-wider">
                    <Building2 className="w-4 h-4 text-blue-600" />
                    Establecimiento / Taller
                  </div>
                  <div className="text-base font-black text-slate-900">
                    {detalleSeleccionado.detalles.taller_nombre}
                  </div>
                  {detalleSeleccionado.detalles.taller_cuit && (
                    <div className="text-xs font-mono text-slate-500">
                      CUIT: {detalleSeleccionado.detalles.taller_cuit}
                    </div>
                  )}
                  {detalleSeleccionado.detalles.taller_direccion && (
                    <div className="text-xs text-slate-600">
                      📍 {detalleSeleccionado.detalles.taller_direccion}
                    </div>
                  )}
                  {detalleSeleccionado.detalles.taller_telefono && (
                    <div className="text-xs text-slate-600">
                      📞 {detalleSeleccionado.detalles.taller_telefono}
                    </div>
                  )}
                </div>
              </div>

              {/* Bloque 2: Qué se le hizo al auto */}
              <div className="space-y-3">
                <h4 className="text-xs font-black uppercase tracking-wider text-slate-800 flex items-center gap-2">
                  <FileText className="w-4 h-4 text-blue-600" />
                  Detalle de la Intervención al Vehículo
                </h4>

                <div className="bg-slate-50 border border-slate-200 rounded-xl p-3.5 space-y-1">
                  <span className="text-[11px] font-bold uppercase text-slate-500 block">
                    Motivo de Ingreso / Problema Reportado
                  </span>
                  <p className="text-xs text-slate-800 font-medium leading-relaxed">
                    {detalleSeleccionado.detalles.problema_reportado}
                  </p>
                </div>

                <div className="bg-blue-50/50 border border-blue-200 rounded-xl p-3.5 space-y-1">
                  <span className="text-[11px] font-bold uppercase text-blue-800 block">
                    Diagnóstico Técnico y Trabajo Realizado al Auto
                  </span>
                  <p className="text-sm text-slate-900 font-semibold leading-relaxed">
                    {detalleSeleccionado.detalles.trabajo_realizado}
                  </p>
                </div>

                <div className="bg-slate-50 border border-slate-200 rounded-xl p-3.5 space-y-1">
                  <span className="text-[11px] font-bold uppercase text-slate-600 flex items-center gap-1.5">
                    <Package className="w-3.5 h-3.5 text-amber-600" />
                    Repuestos e Insumos Utilizados
                  </span>
                  <p className="text-xs text-slate-800 font-semibold">
                    {detalleSeleccionado.detalles.repuestos_usados}
                  </p>
                </div>

                {(detalleSeleccionado.detalles.kilometraje || detalleSeleccionado.detalles.proximo_kilometraje) && (
                  <div className="flex flex-wrap gap-3 text-xs">
                    {detalleSeleccionado.detalles.kilometraje && (
                      <div className="bg-slate-100 px-3 py-1.5 rounded-lg text-slate-700 font-semibold">
                        Kilometraje registrado: <strong>{detalleSeleccionado.detalles.kilometraje.toLocaleString()} KM</strong>
                      </div>
                    )}
                    {detalleSeleccionado.detalles.proximo_kilometraje && (
                      <div className="bg-amber-50 border border-amber-200 px-3 py-1.5 rounded-lg text-amber-900 font-semibold">
                        Próximo service sugerido: <strong>{detalleSeleccionado.detalles.proximo_kilometraje.toLocaleString()} KM</strong>
                      </div>
                    )}
                  </div>
                )}
              </div>

              {/* Bloque 3: Desglose de Costos */}
              <div className="bg-slate-900 text-white rounded-xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1 text-xs text-slate-300">
                  <div className="font-bold text-white uppercase tracking-wider text-[11px]">
                    Resumen Económico de la Reparación
                  </div>
                  {detalleSeleccionado.detalles.costo_mano_obra != null && detalleSeleccionado.detalles.costo_repuestos != null ? (
                    <div className="flex flex-wrap gap-4">
                      <span>Mano de obra: <strong className="text-white">${detalleSeleccionado.detalles.costo_mano_obra.toLocaleString()}</strong></span>
                      <span>Repuestos: <strong className="text-white">${detalleSeleccionado.detalles.costo_repuestos.toLocaleString()}</strong></span>
                    </div>
                  ) : (
                    <span>Servicio integral con insumos incluidos</span>
                  )}
                </div>
                <div className="text-right">
                  <span className="text-[10px] uppercase font-bold text-slate-400 block">Costo Total</span>
                  <span className="text-2xl font-black text-emerald-400">
                    ${(detalleSeleccionado.detalles.costo_total || 0).toLocaleString()}
                  </span>
                </div>
              </div>
            </div>

            {/* Footer Sub-modal */}
            <div className="bg-slate-50 px-6 py-3.5 border-t border-slate-200 flex justify-end">
              <button
                type="button"
                onClick={() => setDetalleSeleccionado(null)}
                className="px-5 py-2 bg-slate-900 hover:bg-slate-800 text-white rounded-xl text-xs font-bold transition-colors"
              >
                Cerrar Informe
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
