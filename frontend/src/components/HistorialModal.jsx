import React, { useState, useEffect } from 'react';
import { X, Wrench, AlertTriangle, Shield, CheckCircle, Clock, Calendar, DollarSign, Award, ChevronRight } from 'lucide-react';
import { api } from '../api';

export default function HistorialModal({ vehiculoId, onClose }) {
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (vehiculoId) {
      loadHistorial();
    }
  }, [vehiculoId]);

  const loadHistorial = async () => {
    try {
      setLoading(true);
      const res = await api.getHistorial(vehiculoId);
      setData(res);
    } catch (err) {
      console.error('Error cargando historial:', err);
    } finally {
      setLoading(false);
    }
  };

  if (!vehiculoId) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-2xl max-w-3xl w-full max-h-[90vh] flex flex-col overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        
        {/* Header */}
        <div className="bg-gradient-to-r from-slate-900 to-slate-800 text-white p-6 flex items-start justify-between">
          <div>
            <div className="flex items-center gap-2 mb-1">
              <span className="bg-blue-500/20 text-blue-300 border border-blue-400/30 text-xs font-bold px-2.5 py-0.5 rounded-full uppercase tracking-wider">
                Historial Digital Centralizado
              </span>
            </div>
            {data?.vehiculo ? (
              <div>
                <h2 className="text-2xl font-bold tracking-tight">
                  {data.vehiculo.marca} {data.vehiculo.modelo} ({data.vehiculo.anio})
                </h2>
                <div className="flex items-center gap-4 text-slate-300 text-sm mt-1">
                  <span className="font-mono bg-slate-700/80 px-2 py-0.5 rounded text-white font-semibold">
                    {data.vehiculo.patente}
                  </span>
                  <span>• {data.vehiculo.kilometraje.toLocaleString()} KM</span>
                  <span>• Combustible: {data.vehiculo.combustible}</span>
                </div>
              </div>
            ) : (
              <h2 className="text-2xl font-bold">Cargando Historial...</h2>
            )}
          </div>
          <button 
            onClick={onClose}
            className="p-2 text-slate-400 hover:text-white rounded-full hover:bg-slate-700/50 transition-colors"
          >
            <X className="w-6 h-6" />
          </button>
        </div>

        {/* Content */}
        <div className="p-6 overflow-y-auto flex-1 space-y-6">
          {loading ? (
            <div className="text-center py-12">
              <div className="w-10 h-10 border-4 border-blue-600 border-t-transparent rounded-full animate-spin mx-auto mb-3"></div>
              <p className="text-slate-500 font-medium">Recuperando registros y trazabilidad del vehículo...</p>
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
                  <div className="text-2xl font-extrabold text-blue-600">{data.resumen.total_servicios}</div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Services Preventivos</div>
                </div>
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-2xl font-extrabold text-indigo-600">{data.resumen.total_reparaciones}</div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Órdenes de Taller</div>
                </div>
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-2xl font-extrabold text-red-600">{data.resumen.total_asistencias}</div>
                  <div className="text-xs text-slate-500 font-medium mt-0.5">Asistencias SOS</div>
                </div>
                <div className="bg-slate-50 border border-slate-100 p-3 rounded-xl text-center">
                  <div className="text-xl font-extrabold text-emerald-600 truncate">
                    ${data.resumen.gasto_total_acumulado.toLocaleString()}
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

                          <div className="mt-3 pt-3 border-t border-slate-100 flex flex-wrap items-center justify-between text-xs text-slate-500">
                            <div className="flex items-center gap-3">
                              {item.kilometraje && (
                                <span className="font-medium text-slate-700">
                                  🚗 {item.kilometraje.toLocaleString()} KM
                                </span>
                              )}
                              <span>🏢 {item.entidad}</span>
                            </div>
                            {item.costo > 0 && (
                              <span className="font-bold text-slate-900 text-sm">
                                ${item.costo.toLocaleString()}
                              </span>
                            )}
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
    </div>
  );
}
