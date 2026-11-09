import React, { useState } from 'react';
import { AlertCircle, Truck, Wrench, BatteryCharging, Disc, Fuel, Key, MapPin, Phone, Send, CheckCircle2, Navigation } from 'lucide-react';
import { api } from '../api';

const TIPOS_AUXILIO = [
  { id: 'Grúa', label: 'Grúa de Remolque', icon: Truck, desc: 'Avería grave, vehículo inmovilizado' },
  { id: 'Batería', label: 'Batería Descargada', icon: BatteryCharging, desc: 'Puente de arranque o cambio in situ' },
  { id: 'Neumático', label: 'Neumático Pinchado', icon: Disc, desc: 'Cambio por rueda de auxilio' },
  { id: 'Combustible', label: 'Falta de Combustible', icon: Fuel, desc: 'Envío de bidón de emergencia' },
  { id: 'Cerrajería', label: 'Cerrajería Vehicular', icon: Key, desc: 'Llaves olvidadas dentro del habitáculo' },
  { id: 'Choque', label: 'Siniestro Vial', icon: Key, desc: 'Choque' },
];

export default function SosModal({ vehiculos, activeVehiculoId, currentUser, onClose, onSuccess }) {
  const [selectedVehiculoId, setSelectedVehiculoId] = useState(activeVehiculoId || (vehiculos[0]?.id || ''));
  const [tipo, setTipo] = useState('Grúa');
  const [direccion, setDireccion] = useState('');
  const [latitud, setLatitud] = useState(null);
  const [longitud, setLongitud] = useState(null);
  const [buscandoGPS, setBuscandoGPS] = useState(false);
  const [descripcion, setDescripcion] = useState('');
  const [telefono, setTelefono] = useState('+54 11 5566-7788');
  const [loading, setLoading] = useState(false);
  const [sosResult, setSosResult] = useState(null);
  const obtenerUbicacion = () => {
  if (!navigator.geolocation) {
    alert('Tu navegador no soporta geolocalización.');
    return;
  }

  setBuscandoGPS(true);

  navigator.geolocation.getCurrentPosition(
    async (position) => {
      const lat = position.coords.latitude;
      const lon = position.coords.longitude;

      setLatitud(lat);
      setLongitud(lon);

      try {
        const response = await fetch(
          `https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lon}&addressdetails=1`
        );

        const data = await response.json();
        const address = data.address || {};

        const calle =
          address.road ||
          address.pedestrian ||
          address.residential ||
          '';

        const altura = address.house_number || '';

        const localidad =
          address.suburb ||
          address.neighbourhood ||
          address.city_district ||
          address.city ||
          address.town ||
          '';

        const provincia = address.state || '';

        const direccionCompleta = [
          `${calle} ${altura}`.trim(),
          localidad,
          provincia
        ]
          .filter(Boolean)
          .join(', ');

        setDireccion(direccionCompleta || data.display_name);
      } catch (error) {
        console.error('Error al obtener la dirección:', error);
        setDireccion(`${lat}, ${lon}`);
      } finally {
        setBuscandoGPS(false);
      }
    },
    (error) => {
      console.error('Error de geolocalización:', error);
      setBuscandoGPS(false);

      if (error.code === 1) {
        alert('Debes permitir el acceso a tu ubicación.');
      } else if (error.code === 2) {
        alert('No se pudo determinar tu ubicación.');
      } else if (error.code === 3) {
        alert('Se agotó el tiempo para obtener tu ubicación.');
      }
    },
    {
      enableHighAccuracy: true,
      timeout: 10000,
      maximumAge: 0
    }
  );
};



  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selectedVehiculoId) return;

    try {
      setLoading(true);
      const res = await api.solicitarAsistencia({
        vehiculo_id: parseInt(selectedVehiculoId),
        usuario_id: currentUser?.id,
        tipo_asistencia: tipo,
        direccion_incidente: direccion,
        descripcion: descripcion || `Auxilio solicitado: ${tipo}`,
        telefono_contacto: telefono,
        latitud: latitud,
        longitud: longitud
      });
      setSosResult(res);
      if (onSuccess) onSuccess();
    } catch (err) {
      console.error('Error al solicitar asistencia:', err);
      alert('Hubo un error al generar la solicitud de emergencia.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/75 backdrop-blur-sm p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-2xl max-w-xl w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200">
        
        {/* Header */}
        <div className="bg-gradient-to-r from-red-600 to-rose-700 text-white p-6 relative">
          <div className="flex items-center gap-3">
            <div className="w-12 h-12 rounded-xl bg-white/20 backdrop-blur-md flex items-center justify-center text-white shadow-inner animate-pulse">
              <AlertCircle className="w-7 h-7" />
            </div>
            <div>
              <span className="text-xs uppercase font-extrabold tracking-widest text-red-200 bg-red-800/40 px-2 py-0.5 rounded">
                Protocolo de Emergencia Vial
              </span>
              <h2 className="text-2xl font-black tracking-tight mt-0.5">
                Solicitud de Auxilio SOS
              </h2>
            </div>
          </div>
          <button 
            onClick={onClose}
            className="absolute top-6 right-6 text-red-200 hover:text-white text-xl font-bold"
          >
            ✕
          </button>
        </div>

        {/* Content */}
        <div className="p-6">
          {sosResult ? (
            <div className="text-center py-6 space-y-4">
              <div className="w-16 h-16 bg-amber-100 text-amber-600 rounded-full flex items-center justify-center mx-auto ring-8 ring-amber-50">
                <CheckCircle2 className="w-10 h-10" />
              </div>
              <div>
                <h3 className="text-xl font-bold text-slate-900">
                  {sosResult.estado === 'solicitada' ? '¡Solicitud Recibida en Central!' : '¡Asistencia Despachada!'}
                </h3>
                <p className="text-sm text-slate-600 mt-1 max-w-md mx-auto">
                  {sosResult.estado === 'solicitada'
                    ? 'Tu pedido fue transmitido al panel del proveedor de auxilio. Aguardando confirmación y despacho del móvil.'
                    : 'Tu solicitud ha sido recibida y asignada al proveedor disponible.'}
                </p>
              </div>

              <div className="bg-slate-50 border border-slate-200 rounded-xl p-4 text-left space-y-3 text-sm">
                <div className="flex justify-between items-center pb-2 border-b border-slate-200">
                  <span className="text-slate-500 font-medium">Estado actual:</span>
                  <span className="bg-amber-100 text-amber-800 font-bold px-2.5 py-0.5 rounded-full text-xs uppercase animate-pulse">
                    {sosResult.estado === 'solicitada' ? 'Esperando Aceptación del Móvil' : sosResult.estado}
                  </span>
                </div>
                <div className="flex justify-between items-center pb-2 border-b border-slate-200">
                  <span className="text-slate-500 font-medium">Proveedor de auxilio:</span>
                  <span className="font-bold text-slate-800">
                    {sosResult.estado === 'solicitada' ? 'Central de Auxilio (Pendiente confirmación)' : sosResult.proveedor_nombre}
                  </span>
                </div>
                <div className="flex justify-between items-center pb-2 border-b border-slate-200">
                  <span className="text-slate-500 font-medium">Tiempo estimado de arribo:</span>
                  <span className="font-extrabold text-blue-600">~{sosResult.tiempo_estimado_min} minutos</span>
                </div>
                <div className="flex justify-between items-center">
                  <span className="text-slate-500 font-medium">Ubicación confirmada:</span>
                  <span className="font-medium text-slate-700 text-right truncate max-w-[220px]">
                    {sosResult.direccion_incidente}
                  </span>
                </div>
              </div>

              <div className="pt-2 flex gap-3">
                <button
                  type="button"
                  onClick={onClose}
                  className="w-full py-3 bg-slate-900 text-white rounded-xl font-bold hover:bg-slate-800 transition-colors shadow-lg"
                >
                  Continuar al Panel
                </button>
              </div>
            </div>
          ) : (
            <form onSubmit={handleSubmit} className="space-y-5">
              {/* Seleccionar Vehículo */}
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                  Vehículo Afectado
                </label>
                <select
                  value={selectedVehiculoId}
                  onChange={(e) => setSelectedVehiculoId(e.target.value)}
                  className="w-full bg-slate-50 border border-slate-300 rounded-xl px-3.5 py-2.5 text-sm font-semibold text-slate-800 focus:ring-2 focus:ring-red-500 focus:outline-none"
                  required
                >
                  {vehiculos.map(v => (
                    <option key={v.id} value={v.id}>
                      {v.marca} {v.modelo} - Patente: {v.patente}
                    </option>
                  ))}
                </select>
              </div>

              {/* Tipo de Avería */}
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-2">
                  Tipo de Emergencia
                </label>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  {TIPOS_AUXILIO.map((item) => {
                    const Icon = item.icon;
                    const isSelected = tipo === item.id;
                    return (
                      <button
                        type="button"
                        key={item.id}
                        onClick={() => setTipo(item.id)}
                        className={`p-3 rounded-xl border text-left flex flex-col items-start gap-1 transition-all ${
                          isSelected 
                            ? 'bg-red-50 border-red-500 ring-2 ring-red-500/20 text-red-900' 
                            : 'bg-white border-slate-200 hover:border-slate-300 text-slate-700'
                        }`}
                      >
                        <div className={`p-1.5 rounded-lg ${isSelected ? 'bg-red-600 text-white' : 'bg-slate-100 text-slate-600'}`}>
                          <Icon className="w-4 h-4" />
                        </div>
                        <span className="font-bold text-xs mt-1">{item.label}</span>
                        <span className="text-[10px] text-slate-500 leading-tight">{item.desc}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* Dirección y Ubicación GPS */}
          <div>
           <div className="flex items-center justify-between mb-1">
            <label className="text-xs font-bold text-slate-700 uppercase tracking-wider">
               Ubicación del Incidente
            </label>

                  <button
                    type="button"
                    onClick={obtenerUbicacion}
                    disabled={buscandoGPS}
                    className="text-[11px] text-blue-600 font-semibold flex items-center gap-1 cursor-pointer hover:underline disabled:opacity-50"
                  >
                    <Navigation className="w-3 h-3" />
                    {buscandoGPS ? 'Detectando GPS...' : 'Detectar GPS'}
                  </button>
                </div>

                <div className="relative">
                  <MapPin className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                  <input
                    type="text"
                    value={direccion}
                    onChange={(e) => setDireccion(e.target.value)}
                    placeholder="Calle, número, esquina o punto de referencia"
                    className="w-full pl-10 pr-3 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-red-500 focus:outline-none"
                    required
                  />
                </div>
          </div>

              {/* Teléfono de Contacto */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Teléfono Directo
                  </label>
                  <div className="relative">
                    <Phone className="w-4 h-4 text-slate-400 absolute left-3.5 top-3" />
                    <input
                      type="text"
                      value={telefono}
                      onChange={(e) => setTelefono(e.target.value)}
                      className="w-full pl-10 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-red-500 focus:outline-none font-medium"
                      required
                    />
                  </div>
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
                    Detalle Adicional
                  </label>
                  <input
                    type="text"
                    value={descripcion}
                    onChange={(e) => setDescripcion(e.target.value)}
                    placeholder="Ej: Humo blanco en capó, rueda derecha trabada..."
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-red-500 focus:outline-none"
                  />
                </div>
              </div>

              {/* Submit Buttons */}
              <div className="pt-2 flex items-center gap-3">
                <button
                  type="button"
                  onClick={onClose}
                  className="w-1/3 py-3 border border-slate-300 rounded-xl font-semibold text-slate-700 hover:bg-slate-100 transition-colors text-sm"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={loading}
                  className="w-2/3 py-3 bg-gradient-to-r from-red-600 to-rose-600 hover:from-red-700 hover:to-rose-700 text-white font-extrabold rounded-xl shadow-lg shadow-red-600/30 flex items-center justify-center gap-2 transition-all transform active:scale-95 text-sm"
                >
                  {loading ? (
                    <div className="w-5 h-5 border-2 border-white border-t-transparent rounded-full animate-spin" />
                  ) : (
                    <>
                      <Send className="w-4 h-4" />
                      ENVIAR SOS AHORA
                    </>
                  )}
                </button>
              </div>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
