import React, { useState } from 'react';
import { Car, Hash, Shield, Calendar, Fuel, Palette, X } from 'lucide-react';
import { api } from '../api';

export default function VehiclesModal({ currentUser, consumo = null, onOpenPlanes = null, onClose, onSuccess }) {
  const [marca, setMarca] = useState('');
  const [modelo, setModelo] = useState('');
  const [patente, setPatente] = useState('');
  const [anio, setAnio] = useState(2020);
  const [kilometraje, setKilometraje] = useState(50000);
  const [combustible, setCombustible] = useState('Nafta');
  const [polizaSeguro, setPolizaSeguro] = useState('La Segunda - Todo Riesgo');
  const [color, setColor] = useState('Blanco');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const limiteAlcanzado = Boolean(consumo?.vehiculos_en_limite);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

  if (!currentUser?.id) {
      setError('No se pudo identificar al usuario. Cerrá sesión e ingresá nuevamente.');
      return;
  }
  if (currentUser.rol !== 'propietario') {
      setError(`Acceso restringido: Tu cuenta tiene rol "${currentUser.rol}". Solo los propietarios pueden registrar vehículos.`);
      return;
  }

    try {
      setLoading(true);
      const res = await api.addVehiculo({
        propietario_id: currentUser?.id,
        marca,
        modelo,
        patente: patente.toUpperCase(),
        anio: parseInt(anio),
        kilometraje: parseInt(kilometraje),
        combustible,
        poliza_seguro: polizaSeguro,
        color
      });

      if (res.error) {
        setError(res.error);
        return;
      }

      if (onSuccess) onSuccess();
      onClose();
    } catch (err) {
      console.error(err);
      setError('Error al registrar el vehículo.');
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
              <Car className="w-5 h-5 text-blue-600" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900">Registrar vehículo</h2>
              <p className="text-xs text-slate-500">Sumá una unidad a tu garage</p>
            </div>
          </div>
          <button onClick={onClose} className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          {limiteAlcanzado && !error && (
            <div className="p-3 bg-amber-50 border border-amber-200 text-amber-800 text-xs rounded-xl space-y-1">
              <div className="font-bold">
                Alcanzaste el límite de {consumo.plan?.limite_vehiculos} vehículo(s) de tu Plan {consumo.plan?.nombre}.
              </div>
              {consumo.plan_sugerido && (
                <div>Para sumar más unidades podés pasar a: <strong>{consumo.plan_sugerido}</strong>.</div>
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
            <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-semibold rounded-xl">
              {error}
            </div>
          )}

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Marca
              </label>
              <input
                type="text"
                placeholder="Ej: Chevrolet"
                value={marca}
                onChange={(e) => setMarca(e.target.value)}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Modelo
              </label>
              <input
                type="text"
                placeholder="Ej: Cruze Premier"
                value={modelo}
                onChange={(e) => setModelo(e.target.value)}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                required
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Patente / Dominio
              </label>
              <input
                type="text"
                placeholder="Ej: AF 123 ZZ"
                value={patente}
                onChange={(e) => setPatente(e.target.value)}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-mono font-bold uppercase"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Año
              </label>
              <input
                type="number"
                min="1980"
                max="2027"
                value={anio}
                onChange={(e) => setAnio(e.target.value)}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold"
                required
              />
            </div>
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Kilometraje
              </label>
              <input
                type="number"
                value={kilometraje}
                onChange={(e) => setKilometraje(e.target.value)}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold"
                required
              />
            </div>
            <div>
              <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                Combustible
              </label>
              <select
                value={combustible}
                onChange={(e) => setCombustible(e.target.value)}
                className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-medium"
              >
                <option value="Nafta">Nafta</option>
                <option value="Diesel">Diesel</option>
                <option value="GNC">GNC</option>
                <option value="Híbrido">Híbrido</option>
                <option value="Eléctrico">Eléctrico</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Seguro / Póliza
            </label>
            <input
              type="text"
              placeholder="Compañía y tipo de cobertura"
              value={polizaSeguro}
              onChange={(e) => setPolizaSeguro(e.target.value)}
              className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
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
                'Registrar Vehículo'
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
