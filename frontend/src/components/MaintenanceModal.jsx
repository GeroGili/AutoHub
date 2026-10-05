import React, { useState } from 'react';
import { Wrench, Calendar, DollarSign, Gauge, Building2, CheckCircle, X } from 'lucide-react';
import { api } from '../api';

const TIPOS_PREDEFINIDOS = [
  'Cambio de Aceite y Filtros (Service General)',
  'Pastillas de Freno y Líquido DOT4',
  'Kit de Distribución y Bomba de Agua',
  'Alineación 3D, Balanceo y Rotación',
  'Bujías de Encendido y Cables',
  'Amortiguadores y Tren Delantero',
  'Batería y Sistema Eléctrico',
  'Embrague y Transmisión',
  'Carga de Aire Acondicionado y Filtro Antipolen'
];

export default function MaintenanceModal({ vehiculo, talleres, onClose, onSuccess }) {
  const [tipoServicio, setTipoServicio] = useState(TIPOS_PREDEFINIDOS[0]);
  const [customTipo, setCustomTipo] = useState('');
  const [kilometraje, setKilometraje] = useState(vehiculo ? vehiculo.kilometraje : 0);
  const [proximoKm, setProximoKm] = useState(vehiculo ? vehiculo.kilometraje + 10000 : 10000);
  const [costo, setCosto] = useState('');
  const [fecha, setFecha] = useState(new Date().toISOString().split('T')[0]);
  const [tallerId, setTallerId] = useState(talleres[0]?.id || '');
  const [descripcion, setDescripcion] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!vehiculo) return;

    const nombreTaller = talleres.find(t => t.id === parseInt(tallerId))?.nombre || 'Taller Particular';
    const servicioFinal = tipoServicio === 'Otro' ? customTipo : tipoServicio;

    try {
      setLoading(true);
      await api.addMantenimiento({
        vehiculo_id: vehiculo.id,
        taller_id: tallerId ? parseInt(tallerId) : null,
        taller_nombre: nombreTaller,
        tipo_servicio: servicioFinal,
        descripcion: descripcion || `Realizado en ${nombreTaller}`,
        fecha: fecha,
        kilometraje: parseInt(kilometraje),
        proximo_kilometraje: parseInt(proximoKm),
        costo: parseFloat(costo || 0)
      });
      if (onSuccess) onSuccess();
      onClose();
    } catch (err) {
      console.error('Error al registrar mantenimiento:', err);
      alert('Error al registrar el mantenimiento.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-2xl max-w-lg w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        
        {/* Header */}
        <div className="bg-gradient-to-r from-blue-700 to-indigo-800 text-white p-5 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="p-2.5 bg-white/10 rounded-xl">
              <Wrench className="w-5 h-5 text-blue-200" />
            </div>
            <div>
              <h2 className="text-xl font-bold">Registrar Mantenimiento</h2>
              <p className="text-xs text-blue-200">
                {vehiculo ? `${vehiculo.marca} ${vehiculo.modelo} (${vehiculo.patente})` : ''}
              </p>
            </div>
          </div>
          <button onClick={onClose} className="p-1 rounded-lg text-blue-200 hover:text-white">
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form */}
        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Tipo de Servicio
            </label>
            <select
              value={tipoServicio}
              onChange={(e) => setTipoServicio(e.target.value)}
              className="w-full bg-slate-50 border border-slate-300 rounded-xl px-3 py-2 text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
            >
              {TIPOS_PREDEFINIDOS.map((t, i) => (
                <option key={i} value={t}>{t}</option>
              ))}
              <option value="Otro">Otro servicio personalizado...</option>
            </select>
          </div>

          {tipoServicio === 'Otro' && (
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Especifique el servicio
              </label>
              <input
                type="text"
                value={customTipo}
                onChange={(e) => setCustomTipo(e.target.value)}
                placeholder="Ej: Cambio de fuelles de semieje"
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                required
              />
            </div>
          )}

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Kilometraje Actual
              </label>
              <div className="relative">
                <Gauge className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="number"
                  value={kilometraje}
                  onChange={(e) => {
                    const km = parseInt(e.target.value || 0);
                    setKilometraje(km);
                    setProximoKm(km + 10000);
                  }}
                  className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold"
                  required
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Próximo Service (KM)
              </label>
              <div className="relative">
                <Gauge className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="number"
                  value={proximoKm}
                  onChange={(e) => setProximoKm(parseInt(e.target.value || 0))}
                  className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold text-blue-600"
                  required
                />
              </div>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Fecha de Realización
              </label>
              <div className="relative">
                <Calendar className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="date"
                  value={fecha}
                  onChange={(e) => setFecha(e.target.value)}
                  className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                  required
                />
              </div>
            </div>

            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Costo Total ($ ARS)
              </label>
              <div className="relative">
                <DollarSign className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="number"
                  value={costo}
                  onChange={(e) => setCosto(e.target.value)}
                  placeholder="Ej: 85000"
                  className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold"
                />
              </div>
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Taller Mecánico
            </label>
            <div className="relative">
              <Building2 className="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
              <select
                value={tallerId}
                onChange={(e) => setTallerId(e.target.value)}
                className="w-full pl-9 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
              >
                {talleres.map(t => (
                  <option key={t.id} value={t.id}>{t.nombre} ({t.especialidad})</option>
                ))}
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Detalle / Observaciones
            </label>
            <textarea
              rows={2}
              value={descripcion}
              onChange={(e) => setDescripcion(e.target.value)}
              placeholder="Detalle de repuestos instalados, marca de aceite, etc..."
              className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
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
                'Guardar en Historial'
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
