import React, { useState, useEffect } from 'react';
import { Wrench, CheckCircle2, Clock, Package, AlertCircle, Save, CheckSquare } from 'lucide-react';
import { api } from '../api';

export default function MecanicoView({ currentUser }) {
  const [ordenes, setOrdenes] = useState([]);
  const [inventario, setInventario] = useState([]);
  const [loading, setLoading] = useState(true);
  const [selectedOrden, setSelectedOrden] = useState(null);

  // Form states for selected order
  const [diagnostico, setDiagnostico] = useState('');
  const [repuestosUsados, setRepuestosUsados] = useState('');
  const [estado, setEstado] = useState('');
  const [tallerActual, setTallerActual] = useState(null);

  const tallerId = currentUser?.taller_id || 1;

  useEffect(() => {
    loadData();
  }, [currentUser]);

  const loadData = async () => {
    try {
      setLoading(true);
      const [oData, iData, tData] = await Promise.all([
        api.getOrdenes(tallerId),
        api.getInventario(tallerId),
        api.getTalleres()
      ]);
      setOrdenes(oData);
      setInventario(iData);
      if (Array.isArray(tData)) {
        setTallerActual(tData.find((t) => t.id === tallerId) || tData[0] || null);
      }
      if (oData.length > 0 && !selectedOrden) {
        selectOrder(oData[0]);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const selectOrder = (orden) => {
    setSelectedOrden(orden);
    setDiagnostico(orden.diagnostico || '');
    setRepuestosUsados(orden.repuestos_usados || '');
    setEstado(orden.estado);
  };

  const handleUpdateOrder = async (e) => {
    e.preventDefault();
    if (!selectedOrden) return;

    try {
      await api.updateOrden(selectedOrden.id, {
        diagnostico,
        repuestos_usados: repuestosUsados,
        estado
      });
      alert('¡Orden de trabajo actualizada con éxito!');
      loadData();
    } catch (err) {
      console.error(err);
      alert('Error al actualizar orden.');
    }
  };

  const handleUseRepuesto = async (item) => {
    if (item.stock_actual <= 0) {
      alert('Sin stock disponible para este repuesto.');
      return;
    }
    try {
      // Deduct 1 from inventory
      await api.updateInventario(item.id, { stock_actual: item.stock_actual - 1 });
      // Append to repuestos usados in current order
      const addedText = repuestosUsados ? `${repuestosUsados}, ${item.nombre}` : item.nombre;
      setRepuestosUsados(addedText);
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  return (
    <div className="space-y-6 pb-12">
      
      {/* Header Mecánico */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-4">
          <div className="w-12 h-12 sm:w-14 sm:h-14 rounded-xl bg-amber-50 border border-amber-200 flex items-center justify-center text-amber-600 flex-shrink-0">
            <Wrench className="w-6 h-6" />
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="bg-amber-50 text-amber-800 text-xs font-medium px-2 py-0.5 rounded-md border border-amber-200">
                Puesto en rampa
              </span>
              <span className="text-xs text-slate-500">
                {tallerActual?.nombre || `Taller #${tallerId}`}
              </span>
            </div>
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight mt-1">
              {currentUser?.nombre_completo || 'Mecánico'}
            </h1>
            <p className="text-xs text-slate-500 mt-0.5">
              Diagnóstico técnico, seguimiento de reparaciones e imputación de repuestos del taller.
            </p>
          </div>
        </div>
      </div>

      {/* Main Grid: Orders list vs Active Diagnostic Ramp */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        
        {/* Left: Assigned Orders */}
        <div className="lg:col-span-1 space-y-3">
          <h2 className="text-sm font-bold text-slate-900 uppercase tracking-wider">
            Órdenes en Taller ({ordenes.length})
          </h2>

          <div className="space-y-2.5">
            {ordenes.map((o) => {
              const isSelected = selectedOrden?.id === o.id;
              return (
                <div
                  key={o.id}
                  onClick={() => selectOrder(o)}
                  className={`p-4 rounded-2xl border cursor-pointer transition-all ${
                    isSelected
                      ? 'bg-blue-50/80 border-blue-500 shadow-md ring-2 ring-blue-500/20'
                      : 'bg-white border-slate-200 hover:border-slate-300'
                  }`}
                >
                  <div className="flex justify-between items-start mb-1.5">
                    <span className="font-mono text-xs font-black bg-slate-900 text-white px-2 py-0.5 rounded">
                      {o.numero_orden}
                    </span>
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full uppercase ${
                      o.estado === 'Finalizado' ? 'bg-emerald-100 text-emerald-800' :
                      o.estado === 'En Reparacion' ? 'bg-blue-100 text-blue-800' :
                      'bg-amber-100 text-amber-800'
                    }`}>
                      {o.estado}
                    </span>
                  </div>

                  <h3 className="font-bold text-slate-900 text-sm">{o.vehiculo_info}</h3>
                  <p className="text-xs text-slate-500 line-clamp-2 mt-1">{o.descripcion_problema}</p>

                  <div className="mt-3 pt-2 border-t border-slate-100 text-[11px] text-slate-500 flex justify-between">
                    <span>Mecánico: {o.mecanico_nombre}</span>
                    <span className="font-semibold text-blue-600">Ver Ficha →</span>
                  </div>
                </div>
              );
            })}
          </div>
        </div>

        {/* Right: Technical Diagnostic & Parts Ramp */}
        <div className="lg:col-span-2 space-y-6">
          {selectedOrden ? (
            <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm space-y-6">
              <div className="flex flex-wrap items-center justify-between gap-2 pb-4 border-b border-slate-100">
                <div>
                  <span className="text-xs font-bold text-slate-400 uppercase">Vehículo en Reparación</span>
                  <h2 className="text-xl font-black text-slate-900">{selectedOrden.vehiculo_info}</h2>
                  <p className="text-xs text-slate-600">
                    Cliente: <strong>{selectedOrden.propietario_nombre}</strong> • Orden: <strong>{selectedOrden.numero_orden}</strong>
                  </p>
                </div>

                <div className="flex items-center gap-2">
                  <span className="text-xs font-bold text-slate-600">Estado:</span>
                  <select
                    value={estado}
                    onChange={(e) => setEstado(e.target.value)}
                    className="text-xs font-bold px-3 py-1.5 rounded-xl border border-slate-300 bg-slate-50 focus:ring-2 focus:ring-blue-500"
                  >
                    <option value="Ingresado">Ingresado</option>
                    <option value="En Diagnostico">En Diagnóstico</option>
                    <option value="En Reparacion">En Reparación</option>
                    <option value="Esperando Repuestos">Esperando Repuestos</option>
                    <option value="Finalizado">Finalizado</option>
                    <option value="Entregado">Entregado</option>
                  </select>
                </div>
              </div>

              {/* Falla original */}
              <div className="bg-slate-50 p-4 rounded-2xl border border-slate-200 text-xs">
                <span className="font-bold text-slate-800 block mb-1 uppercase tracking-wide">
                  Síntoma o Queja del Cliente:
                </span>
                <p className="text-slate-700">{selectedOrden.descripcion_problema}</p>
              </div>

              {/* Formulario Técnico del Mecánico */}
              <form onSubmit={handleUpdateOrder} className="space-y-4">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Diagnóstico Técnico & Tareas Realizadas
                  </label>
                  <textarea
                    rows={4}
                    value={diagnostico}
                    onChange={(e) => setDiagnostico(e.target.value)}
                    placeholder="Detallá los hallazgos en la rampa, códigos de falla leídos con escáner, ajustes mecánicos..."
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    required
                  />
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Repuestos / Materiales Imputados a esta Orden
                  </label>
                  <input
                    type="text"
                    value={repuestosUsados}
                    onChange={(e) => setRepuestosUsados(e.target.value)}
                    placeholder="Ej: Pastillas de freno cerámicas, 4L aceite 5W30..."
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  />
                  <p className="text-[11px] text-slate-400 mt-1">
                    Podés escribir directamente o hacer clic en los repuestos rápidos del inventario abajo.
                  </p>
                </div>

                {/* Repuestos rápidos del inventario para imputar */}
                <div className="pt-2">
                  <span className="text-xs font-bold text-slate-700 uppercase tracking-wider block mb-2">
                    Imputar Repuesto desde Inventario (Descuenta Stock):
                  </span>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    {inventario.slice(0, 4).map((item) => (
                      <div
                        key={item.id}
                        className="p-2.5 rounded-xl border border-slate-200 bg-slate-50 flex items-center justify-between text-xs"
                      >
                        <div>
                          <div className="font-semibold text-slate-800">{item.nombre}</div>
                          <div className="text-[10px] text-slate-500">Stock: {item.stock_actual} un. (${item.precio_unitario.toLocaleString()})</div>
                        </div>
                        <button
                          type="button"
                          onClick={() => handleUseRepuesto(item)}
                          className="px-2 py-1 bg-slate-800 hover:bg-slate-900 text-white rounded-lg text-[10px] font-bold"
                        >
                          + Usar
                        </button>
                      </div>
                    ))}
                  </div>
                </div>

                <div className="pt-4 flex justify-end">
                  <button
                    type="submit"
                    className="px-5 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow-md flex items-center gap-2 transition-colors"
                  >
                    <Save className="w-4 h-4" /> Guardar Informe Técnico
                  </button>
                </div>
              </form>

            </div>
          ) : (
            <div className="p-12 text-center bg-white rounded-3xl border border-slate-200 text-slate-400 text-sm">
              Seleccioná una orden de trabajo de la lista para ver el diagnóstico y cargar tareas.
            </div>
          )}
        </div>

      </div>

    </div>
  );
}
