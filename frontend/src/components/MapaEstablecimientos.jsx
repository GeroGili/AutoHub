import React, { useEffect, useMemo, useState } from 'react';
import { MapContainer, TileLayer, Marker, Popup, useMap } from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';

const iconoTaller = L.icon({
  iconUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon.png',
  iconRetinaUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-icon-2x.png',
  shadowUrl: 'https://unpkg.com/leaflet@1.9.4/dist/images/marker-shadow.png',
  iconSize: [25, 41], iconAnchor: [12, 41], popupAnchor: [1, -34], shadowSize: [41, 41]
});
const coordenadasValidas = (t) => t.latitud !== null && t.latitud !== undefined && t.latitud !== '' && t.longitud !== null && t.longitud !== undefined && t.longitud !== '' && Number.isFinite(Number(t.latitud)) && Number.isFinite(Number(t.longitud)) && Math.abs(Number(t.latitud)) <= 90 && Math.abs(Number(t.longitud)) <= 180;
function AjustarMapa({ puntos }) {
  const map = useMap();
  useEffect(() => {
    if (puntos.length === 1) map.setView(puntos[0], 14);
    else if (puntos.length > 1) map.fitBounds(puntos, { padding: [35, 35], maxZoom: 14 });
  }, [map, puntos]);
  return null;
}
export default function MapaEstablecimientos({ talleres = [], onPedirPresupuesto }) {
  const [busqueda, setBusqueda] = useState('');
  const [especialidad, setEspecialidad] = useState('');
  const [ubicacion, setUbicacion] = useState(null);
  const [errorUbicacion, setErrorUbicacion] = useState('');
  const aprobados = useMemo(() => (Array.isArray(talleres) ? talleres : []).filter(t => String(t.estado || '').toLowerCase() === 'aprobado' && coordenadasValidas(t)), [talleres]);
  const especialidades = useMemo(() => [...new Set(aprobados.flatMap(t => String(t.especialidad || '').split(',').map(s => s.trim()).filter(Boolean)))].sort((a, b) => a.localeCompare(b, 'es')), [aprobados]);
  const filtrados = useMemo(() => aprobados.filter(t => `${t.nombre || ''} ${t.direccion || ''} ${t.especialidad || ''}`.toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')) && (!especialidad || String(t.especialidad || '').toLocaleLowerCase('es').split(',').some(s => s.trim() === especialidad.toLocaleLowerCase('es')))), [aprobados, busqueda, especialidad]);
  const puntos = useMemo(() => filtrados.map(t => [Number(t.latitud), Number(t.longitud)]), [filtrados]);
  const localizar = () => {
    if (!navigator.geolocation) { setErrorUbicacion('Tu navegador no admite geolocalización.'); return; }
    setErrorUbicacion('');
    navigator.geolocation.getCurrentPosition(p => setUbicacion([p.coords.latitude, p.coords.longitude]), () => setErrorUbicacion('No se pudo obtener tu ubicación. Revisá los permisos del navegador.'), { enableHighAccuracy: false, timeout: 10000 });
  };
  const puntosVisibles = useMemo(() => ubicacion ? [...puntos, ubicacion] : puntos, [puntos, ubicacion]);
  return (
    <section className="bg-white border border-slate-200 rounded-2xl p-4 sm:p-6 shadow-sm space-y-4">
      <div><h2 className="text-xl font-extrabold text-slate-900">Mapa de Servicios</h2><p className="text-xs text-slate-500">Explorá talleres aprobados y encontrá cómo llegar.</p></div>
      <div className="flex flex-col sm:flex-row gap-2">
        <input aria-label="Buscar talleres" value={busqueda} onChange={e => setBusqueda(e.target.value)} placeholder="Buscar taller, dirección o servicio" className="flex-1 min-w-0 border border-slate-300 rounded-xl px-3 py-2 text-sm" />
        <select aria-label="Filtrar especialidad" value={especialidad} onChange={e => setEspecialidad(e.target.value)} className="border border-slate-300 rounded-xl px-3 py-2 text-sm"><option value="">Todas las especialidades</option>{especialidades.map(s => <option key={s} value={s}>{s}</option>)}</select>
        <button type="button" onClick={localizar} className="bg-blue-600 hover:bg-blue-700 text-white rounded-xl px-4 py-2 text-sm font-bold">Mi ubicación</button>
      </div>
      {errorUbicacion && <p role="alert" className="text-xs text-red-700">{errorUbicacion}</p>}
      <p className="text-xs text-slate-500">{filtrados.length} establecimiento(s) con ubicación disponible</p>
      <div className="h-[420px] sm:h-[500px] rounded-xl overflow-hidden border border-slate-200 relative z-0">
        <MapContainer center={[-34.6037, -58.3816]} zoom={11} scrollWheelZoom={false} style={{ height: '100%', width: '100%' }}>
          <TileLayer attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
          <AjustarMapa puntos={puntosVisibles} />
          {filtrados.map(t => <Marker key={t.id} position={[Number(t.latitud), Number(t.longitud)]} icon={iconoTaller}><Popup><div className="space-y-1 min-w-[190px]"><strong>{t.nombre}</strong><p>{t.especialidad || 'Taller'}</p><p>{t.direccion}</p>{t.horario_atencion && <p>Horario: {t.horario_atencion}</p>}{t.calificacion_promedio != null && <p>★ {Number(t.calificacion_promedio).toFixed(1)} ({t.total_calificaciones || 0})</p>}{t.telefono && <p><a href={`tel:${String(t.telefono).replace(/[^\d+]/g, '')}`}>Llamar: {t.telefono}</a></p>}<p><a target="_blank" rel="noopener noreferrer" href={`https://www.google.com/maps/dir/?api=1&destination=${Number(t.latitud)},${Number(t.longitud)}`}>Cómo llegar</a></p>{onPedirPresupuesto && <button type="button" className="bg-blue-600 text-white px-3 py-1.5 rounded-lg" onClick={() => onPedirPresupuesto(t)}>Pedir presupuesto</button>}</div></Popup></Marker>)}
          {ubicacion && <Marker position={ubicacion}><Popup>Tu ubicación aproximada</Popup></Marker>}
        </MapContainer>
      </div>
      {filtrados.length === 0 && <p className="text-sm text-slate-500">No hay talleres aprobados con coordenadas para los filtros seleccionados.</p>}
    </section>
  );
}
