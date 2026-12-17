import React, { useState } from 'react';
import { FileText, Building2, Send, X, AlertCircle } from 'lucide-react';
import { api } from '../api';

export default function QuoteModal({ vehiculos, talleres, currentUser, consumo = null, onOpenPlanes = null, onClose, onSuccess }) {
  const [vehiculoId, setVehiculoId] = useState(vehiculos[0]?.id || '');
  const [tallerId, setTallerId] = useState(talleres[0]?.id || '');
  const [descripcion, setDescripcion] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const limiteEventosAlcanzado = Boolean(consumo?.eventos_en_limite);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!vehiculoId || !tallerId) return;
    setError('');

    try {
      setLoading(true);
      const res = await api.addPresupuesto({
        propietario_id: currentUser?.id,
        vehiculo_id: parseInt(vehiculoId),
        taller_id: parseInt(tallerId),
        descripcion_problema: descripcion
      });
      if (res?.error) {
        setError(res.error);
        return;
      }
      if (onSuccess) onSuccess();
      onClose();
    } catch (err) {
      console.error(err);
      setError('Error al solicitar presupuesto.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-md w-full overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="p-2 bg-blue-50 border border-blue-200 rounded-xl">
              <FileText className="w-5 h-5 text-blue-600" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900">Solicitar presupuesto</h2>
              <p className="text-xs text-slate-500">Cotización con un taller verificado</p>
            </div>
          </div>
          <button onClick={onClose} className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {limiteEventosAlcanzado && !error && (
            <div className="p-3 bg-amber-50 border border-amber-200 text-amber-800 text-xs rounded-xl space-y-1">
              <div className="font-bold">
                Alcanzaste los {consumo.plan?.limite_eventos_mes} eventos mensuales de tu Plan {consumo.plan?.nombre}.
              </div>
              {consumo.plan_sugerido && (
                <div>Solicitá un cambio a <strong>{consumo.plan_sugerido}</strong> para pedir más presupuestos este mes.</div>
              )}
              {onOpenPlanes && (
                <button
                  type="button"
                  onClick={onOpenPlanes}
                  className="mt-1 inline-block font-bold text-slate-950 underline hover:text-blue-700"
                >
                  Ver planes y mejorar suscripción →
                </button>
              )}
            </div>
          )}

          {error && (
            <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-semibold rounded-xl flex items-start gap-2">
              <AlertCircle className="w-4 h-4 flex-shrink-0 mt-0.5" />
              <span>{error}</span>
            </div>
          )}
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Vehículo
            </label>
            <select
              value={vehiculoId}
              onChange={(e) => setVehiculoId(e.target.value)}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold"
            >
              {vehiculos.map(v => (
                <option key={v.id} value={v.id}>
                  {v.marca} {v.modelo} ({v.patente})
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Taller Mecánico Destino
            </label>
            <select
              value={tallerId}
              onChange={(e) => setTallerId(e.target.value)}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
            >
              {talleres.map(t => (
                <option key={t.id} value={t.id}>
                  {t.nombre}{t.rubro_nombre ? ` [${t.rubro_nombre}]` : ''} - {t.especialidad}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Descripción del Problema o Servicio Deseado
            </label>
            <textarea
              rows={4}
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
              placeholder="Ej: Necesito cotizar cambio de pastillas y discos de freno, y revisar ruido al doblar a la izquierda..."
              className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
              required
            />
          </div>

          <div className="pt-2 flex gap-3">
            <button
              type="button"
              onClick={onClose}
              className="w-1/3 py-2.5 border border-slate-300 rounded-xl text-slate-700 font-semibold text-sm hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="w-2/3 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl font-bold text-sm shadow-md transition-all flex items-center justify-center gap-2"
            >
              {loading ? (
                <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
              ) : (
                <>
                  <Send className="w-4 h-4" /> Enviar Solicitud
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
