import React, { useEffect, useMemo, useState } from 'react';
import { MapContainer, TileLayer, Marker, Popup, Circle, useMap } from 'react-leaflet';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';

const iconoTaller = L.divIcon({
  className: 'autohub-marker',
  html: '<div style="width:36px;height:36px;border-radius:50% 50% 50% 5px;transform:rotate(-45deg);background:#16a34a;border:3px solid white;box-shadow:0 3px 10px #0004;display:flex;align-items:center;justify-content:center"><span style="transform:rotate(45deg);font-size:18px;line-height:1">🔧</span></div>',
  iconSize: [40, 44], iconAnchor: [20, 42], popupAnchor: [0, -42]
});
const iconoUsuario = L.divIcon({
  className: 'autohub-marker',
  html: '<div style="width:20px;height:20px;border-radius:50%;background:#2563eb;border:4px solid white;box-shadow:0 0 0 9px #2563eb30,0 2px 9px #0005"></div>',
  iconSize: [28, 28], iconAnchor: [14, 14]
});
const coordenadasValidas = t => t.latitud != null && t.latitud !== '' && t.longitud != null && t.longitud !== '' && Number.isFinite(Number(t.latitud)) && Number.isFinite(Number(t.longitud)) && Math.abs(Number(t.latitud)) <= 90 && Math.abs(Number(t.longitud)) <= 180;
function ControlMapa({ puntos, ubicacion, solicitudUbicacion }) {
  const map = useMap();
  useEffect(() => {
    const actualizar = () => map.invalidateSize({ pan: false });
    const contenedor = map.getContainer();
    const observador = typeof ResizeObserver !== 'undefined' ? new ResizeObserver(actualizar) : null;
    observador?.observe(contenedor);
    const timer = setTimeout(actualizar, 250);
    return () => { clearTimeout(timer); observador?.disconnect(); };
  }, [map]);
  useEffect(() => {
    map.invalidateSize({ pan: false });
    if (puntos.length === 1) map.setView(puntos[0], 14);
    else if (puntos.length > 1) map.fitBounds(puntos, { padding: [40, 40], maxZoom: 14 });
  }, [map, puntos]);
  useEffect(() => {
    if (solicitudUbicacion > 0 && ubicacion) {
      map.invalidateSize({ pan: false });
      map.flyTo([ubicacion.lat, ubicacion.lng], 15, { duration: 0.8 });
    }
  }, [map, ubicacion, solicitudUbicacion]);
  return null;
}
export default function MapaEstablecimientos({ talleres = [], onPedirPresupuesto }) {
  const [busqueda, setBusqueda] = useState('');
  const [especialidad, setEspecialidad] = useState('');
  const [ubicacion, setUbicacion] = useState(null);
  const [solicitudUbicacion, setSolicitudUbicacion] = useState(0);
  const [buscandoUbicacion, setBuscandoUbicacion] = useState(false);
  const [errorUbicacion, setErrorUbicacion] = useState('');
  const aprobados = useMemo(() => (Array.isArray(talleres) ? talleres : []).filter(t => String(t.estado || '').toLowerCase() === 'aprobado' && coordenadasValidas(t)), [talleres]);
  const especialidades = useMemo(() => [...new Set(aprobados.flatMap(t => String(t.especialidad || '').split(',').map(s => s.trim()).filter(Boolean)))].sort((a, b) => a.localeCompare(b, 'es')), [aprobados]);
  const filtrados = useMemo(() => aprobados.filter(t => `${t.nombre || ''} ${t.direccion || ''} ${t.especialidad || ''}`.toLocaleLowerCase('es').includes(busqueda.toLocaleLowerCase('es')) && (!especialidad || String(t.especialidad || '').toLocaleLowerCase('es').split(',').some(s => s.trim() === especialidad.toLocaleLowerCase('es')))), [aprobados, busqueda, especialidad]);
  const puntos = useMemo(() => filtrados.map(t => [Number(t.latitud), Number(t.longitud)]), [filtrados]);
  const localizar = () => {
    if (!navigator.geolocation) { setErrorUbicacion('Tu navegador no admite geolocalización.'); return; }
    setErrorUbicacion('');
    setBuscandoUbicacion(true);
    navigator.geolocation.getCurrentPosition(
      p => { setUbicacion({ lat: p.coords.latitude, lng: p.coords.longitude, precision: p.coords.accuracy }); setSolicitudUbicacion(n => n + 1); setBuscandoUbicacion(false); },
      () => { setErrorUbicacion('No se pudo obtener tu ubicación. Revisá los permisos del navegador.'); setBuscandoUbicacion(false); },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 30000 }
    );
  };
  return (
    <section className="bg-white border border-slate-200 rounded-2xl p-4 sm:p-6 shadow-sm space-y-4">
      <style>{`.autohub-map .leaflet-container{height:100%;width:100%;font-family:inherit}.autohub-map .leaflet-container img.leaflet-tile{max-width:none!important;max-height:none!important;width:256px;height:256px}.autohub-map .leaflet-container img.leaflet-marker-icon,.autohub-map .leaflet-container img.leaflet-marker-shadow{max-width:none!important}.autohub-map .leaflet-popup-content{margin:10px 13px;max-width:min(260px,70vw)}.autohub-map .leaflet-popup-content p{margin:5px 0}.autohub-map .autohub-marker{background:transparent;border:0}`}</style>
      <div><h2 className="text-xl font-extrabold text-slate-900">Mapa de Servicios</h2><p className="text-xs text-slate-500">Explorá talleres aprobados y encontrá cómo llegar.</p></div>
      <div className="flex flex-col sm:flex-row gap-2">
        <input aria-label="Buscar talleres" value={busqueda} onChange={e => setBusqueda(e.target.value)} placeholder="Buscar taller, dirección o servicio" className="flex-1 min-w-0 border border-slate-300 rounded-xl px-3 py-2 text-sm" />
        <select aria-label="Filtrar especialidad" value={especialidad} onChange={e => setEspecialidad(e.target.value)} className="border border-slate-300 rounded-xl px-3 py-2 text-sm"><option value="">Todas las especialidades</option>{especialidades.map(s => <option key={s} value={s}>{s}</option>)}</select>
        <button type="button" onClick={localizar} disabled={buscandoUbicacion} className="bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white rounded-xl px-4 py-2 text-sm font-bold">{buscandoUbicacion ? 'Localizando...' : 'Mi ubicación'}</button>
      </div>
      {errorUbicacion && <p role="alert" className="text-xs text-red-700">{errorUbicacion}</p>}
      <p className="text-xs text-slate-500">{filtrados.length} establecimiento(s) con ubicación disponible</p>
      <div className="autohub-map h-[420px] sm:h-[500px] rounded-xl overflow-hidden border border-slate-200 relative z-0">
        <MapContainer center={[-34.6037, -58.3816]} zoom={11} scrollWheelZoom={false} style={{ height: '100%', width: '100%' }}>
          <TileLayer attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors' url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png" />
          <ControlMapa puntos={puntos} ubicacion={ubicacion} solicitudUbicacion={solicitudUbicacion} />
          {filtrados.map(t => <Marker key={t.id} position={[Number(t.latitud), Number(t.longitud)]} icon={iconoTaller}><Popup><div className="space-y-1 text-sm"><strong>{t.nombre}</strong><p>{t.especialidad || 'Taller'}</p><p>{t.direccion}</p>{t.horario_atencion && <p>Horario: {t.horario_atencion}</p>}{t.calificacion_promedio != null && <p>★ {Number(t.calificacion_promedio).toFixed(1)} ({t.total_calificaciones || 0})</p>}{t.telefono && <p><a href={`tel:${String(t.telefono).replace(/[^\d+]/g, '')}`}>Llamar: {t.telefono}</a></p>}<p><a target="_blank" rel="noopener noreferrer" href={`https://www.google.com/maps/dir/?api=1&destination=${Number(t.latitud)},${Number(t.longitud)}`}>Cómo llegar</a></p>{onPedirPresupuesto && <button type="button" className="bg-blue-600 text-white px-3 py-1.5 rounded-lg" onClick={() => onPedirPresupuesto(t)}>Pedir presupuesto</button>}</div></Popup></Marker>)}
          {ubicacion && <><Circle center={[ubicacion.lat, ubicacion.lng]} radius={Math.max(ubicacion.precision || 0, 1)} pathOptions={{ color: '#2563eb', fillColor: '#2563eb', fillOpacity: 0.08, weight: 1 }} interactive={false} /><Marker position={[ubicacion.lat, ubicacion.lng]} icon={iconoUsuario} zIndexOffset={1000} /></>}
        </MapContainer>
      </div>
      {ubicacion && <p className="text-xs text-slate-500">El círculo azul indica la precisión estimada de tu ubicación (aprox. {Math.round(ubicacion.precision)} m).</p>}
      {filtrados.length === 0 && <p className="text-sm text-slate-500">No hay talleres aprobados con coordenadas para los filtros seleccionados.</p>}
    </section>
  );
}
