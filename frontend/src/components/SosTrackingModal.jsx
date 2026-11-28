import React, { useEffect, useMemo, useRef, useState } from 'react';
import mapboxgl from 'mapbox-gl';
import 'mapbox-gl/dist/mapbox-gl.css';
import {
  Phone, Navigation, Clock, MapPin, Truck, CheckCircle2, LocateFixed, ExternalLink,
  CornerUpRight, CornerUpLeft, ArrowUpRight, ArrowUpLeft, ArrowUp, Undo2, RotateCw, Flag, ChevronDown, Route,
} from 'lucide-react';
import { api } from '../api';
import { MAPBOX_TOKEN, MAPBOX_STYLE, obtenerRutaMapbox } from '../config/mapbox';
import {
  normalizarPasos, indicePasoActual, calleActual, resumenVia, formatDistancia,
} from '../utils/instruccionesRuta';

const ICONOS_MANIOBRA = {
  derecha: CornerUpRight,
  izquierda: CornerUpLeft,
  'leve-derecha': ArrowUpRight,
  'leve-izquierda': ArrowUpLeft,
  derecho: ArrowUp,
  u: Undo2,
  rotonda: RotateCw,
  llegada: Flag,
  salida: Navigation,
};

// Seguimiento en mapa del auxilio SOS (estilo Uber / Rappi) con Mapbox.
// La posición del móvil es SIMULADA: avanza sobre la ruta según el tiempo transcurrido
// desde que pasó a "en_camino" y el ETA cargado por el proveedor.

const POLL_MS = 5000;

const PASOS = [
  { id: 'solicitada', label: 'Solicitado' },
  { id: 'asignada', label: 'Aceptado' },
  { id: 'en_camino', label: 'En camino' },
  { id: 'en_lugar', label: 'En el lugar' },
];

const SVG_ATTRS = 'xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"';
const TRUCK_SVG = `<svg ${SVG_ATTRS} width="22" height="22"><path d="M14 18V6a2 2 0 0 0-2-2H4a2 2 0 0 0-2 2v11a1 1 0 0 0 1 1h2"/><path d="M15 18H9"/><path d="M19 18h2a1 1 0 0 0 1-1v-3.65a1 1 0 0 0-.22-.624l-3.48-4.35A1 1 0 0 0 17.52 8H14"/><circle cx="17" cy="18" r="2"/><circle cx="7" cy="18" r="2"/></svg>`;
const CAR_SVG = `<svg ${SVG_ATTRS} width="20" height="20"><path d="M19 17h2c.6 0 1-.4 1-1v-3c0-.9-.7-1.7-1.5-1.9C18.7 10.6 16 10 16 10s-1.3-1.4-2.2-2.3c-.5-.4-1.1-.7-1.8-.7H5c-.6 0-1.1.4-1.4.9l-1.4 2.9A3.7 3.7 0 0 0 2 12v4c0 .6.4 1 1 1h2"/><circle cx="7" cy="17" r="2"/><path d="M9 17h6"/><circle cx="17" cy="17" r="2"/></svg>`;

const crearElementoIncidente = (buscando, etiqueta) => {
  const el = document.createElement('div');
  el.title = etiqueta;
  el.style.cssText = 'position:relative;width:44px;height:44px;display:flex;align-items:center;justify-content:center;';
  el.innerHTML = `
    ${buscando ? '<span class="animate-ping" style="position:absolute;inset:0;border-radius:9999px;background:rgba(239,68,68,0.45);"></span>' : ''}
    <span style="position:relative;width:38px;height:38px;border-radius:9999px;background:#dc2626;color:#fff;display:flex;align-items:center;justify-content:center;border:3px solid #fff;box-shadow:0 4px 12px rgba(0,0,0,.35);">${CAR_SVG}</span>
  `;
  return el;
};

const crearElementoMovil = (titulo) => {
  const el = document.createElement('div');
  el.title = titulo || 'Móvil de auxilio';
  el.style.cssText = 'position:relative;width:60px;height:60px;';
  el.innerHTML = `
    <div data-flecha="1" style="position:absolute;inset:0;transform:rotate(0deg);transition:transform 0.3s linear;">
      <div style="position:absolute;left:50%;top:0;transform:translateX(-50%);width:0;height:0;border-left:8px solid transparent;border-right:8px solid transparent;border-bottom:11px solid #2563eb;filter:drop-shadow(0 1px 1px rgba(0,0,0,.4));"></div>
    </div>
    <div style="position:absolute;left:8px;top:8px;width:44px;height:44px;border-radius:14px;background:#0f172a;color:#fbbf24;display:flex;align-items:center;justify-content:center;border:3px solid #fff;box-shadow:0 6px 16px rgba(0,0,0,.4);">
      ${TRUCK_SVG}
    </div>
  `;
  return el;
};

const crearElementoManiobra = (rumbo, hecho, texto) => {
  const el = document.createElement('div');
  el.title = texto;
  el.style.cssText = `width:22px;height:22px;border-radius:9999px;background:${hecho ? '#94a3b8' : '#fff'};border:2px solid ${hecho ? '#64748b' : '#2563eb'};display:flex;align-items:center;justify-content:center;box-shadow:0 2px 6px rgba(0,0,0,.3);cursor:pointer;`;
  el.innerHTML = `<svg ${SVG_ATTRS} width="13" height="13" style="transform:rotate(${Math.round(rumbo)}deg);color:${hecho ? '#fff' : '#2563eb'};stroke-width:3"><path d="M12 19V5"/><path d="m5 12 7-7 7 7"/></svg>`;
  return el;
};

const aGeoJsonLinea = (puntos) => ({
  type: 'FeatureCollection',
  features:
    puntos && puntos.length >= 2
      ? [{ type: 'Feature', geometry: { type: 'LineString', coordinates: puntos.map(([lat, lng]) => [lng, lat]) } }]
      : [],
});

// ---------- utilidades geográficas ----------
const haversineKm = ([lat1, lng1], [lat2, lng2]) => {
  const R = 6371;
  const toRad = (d) => (d * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const h = Math.sin(dLat / 2) ** 2 + Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  return 2 * R * Math.asin(Math.sqrt(h));
};

const rumboEntre = ([lat1, lng1], [lat2, lng2]) => {
  const toRad = (d) => (d * Math.PI) / 180;
  const y = Math.sin(toRad(lng2 - lng1)) * Math.cos(toRad(lat2));
  const x = Math.cos(toRad(lat1)) * Math.sin(toRad(lat2)) - Math.sin(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.cos(toRad(lng2 - lng1));
  return ((Math.atan2(y, x) * 180) / Math.PI + 360) % 360;
};

const puntoEnRuta = (ruta, acumulado, t) => {
  if (ruta.length === 1 || t <= 0) return { punto: ruta[0], indice: 0 };
  const total = acumulado[acumulado.length - 1];
  if (t >= 1 || total === 0) return { punto: ruta[ruta.length - 1], indice: ruta.length - 2 };
  const objetivo = total * t;
  let i = 1;
  while (i < acumulado.length && acumulado[i] < objetivo) i++;
  const tramo = acumulado[i] - acumulado[i - 1] || 1;
  const f = (objetivo - acumulado[i - 1]) / tramo;
  const [aLat, aLng] = ruta[i - 1];
  const [bLat, bLng] = ruta[i];
  return { punto: [aLat + (bLat - aLat) * f, aLng + (bLng - aLng) * f], indice: i - 1 };
};

const formatTiempo = (seg) => {
  if (seg <= 0) return 'Llegando';
  if (seg < 60) return 'Menos de 1 min';
  return `${Math.ceil(seg / 60)} min`;
};

export default function SosTrackingModal({ asistencia: inicial, vista = 'propietario', onClose }) {
  const [asistencia, setAsistencia] = useState(inicial);
  const [recibidoEn, setRecibidoEn] = useState(() => Date.now());
  const [ahora, setAhora] = useState(() => Date.now());
  const [ruta, setRuta] = useState(null);
  const [pasos, setPasos] = useState(null);
  const [distanciaRuta, setDistanciaRuta] = useState(0); // metros totales según Mapbox Directions
  const [verPasos, setVerPasos] = useState(false);
  const [versionVista, setVersionVista] = useState(0);
  const [mapaListo, setMapaListo] = useState(false);

  const rutaKeyRef = useRef(null);
  const mapContainerRef = useRef(null);
  const mapRef = useRef(null);
  const markerDestinoRef = useRef(null);
  const markerMovilRef = useRef(null);
  const markersManiobraRef = useRef([]);

  const esProveedor = vista === 'proveedor';
  const seg = asistencia.seguimiento || {};
  const destino = useMemo(
    () => (asistencia.latitud != null && asistencia.longitud != null ? [asistencia.latitud, asistencia.longitud] : null),
    [asistencia.latitud, asistencia.longitud]
  );
  const origen = useMemo(
    () => (seg.origen_latitud != null && seg.origen_longitud != null ? [seg.origen_latitud, seg.origen_longitud] : null),
    [seg.origen_latitud, seg.origen_longitud]
  );

  // Polling del estado de la asistencia
  useEffect(() => {
    let activo = true;
    const cargar = async () => {
      try {
        const lista = await api.getAsistencias(null, inicial.usuario_id);
        const actual = Array.isArray(lista) ? lista.find((a) => a.id === inicial.id) : null;
        if (activo && actual) {
          setAsistencia(actual);
          setRecibidoEn(Date.now());
        }
      } catch (err) {
        console.error('Error actualizando seguimiento:', err);
      }
    };
    const timer = setInterval(cargar, POLL_MS);
    return () => {
      activo = false;
      clearInterval(timer);
    };
  }, [inicial.id, inicial.usuario_id]);

  // Reloj para animar el móvil entre polls
  useEffect(() => {
    const timer = setInterval(() => setAhora(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);

  // Ruta por calles (Mapbox Directions API), con fallback a línea recta
  useEffect(() => {
    if (!origen || !destino) return;
    const key = `${origen.join(',')}|${destino.join(',')}`;
    if (rutaKeyRef.current === key) return;
    rutaKeyRef.current = key;
    const controller = new AbortController();
    const recta = [origen, destino];
    obtenerRutaMapbox(origen, destino, controller.signal)
      .then((rutaMapbox) => {
        const coords = rutaMapbox?.geometry?.coordinates;
        if (coords?.length > 1) {
          setRuta(coords.map(([lng, lat]) => [lat, lng]));
          const lista = normalizarPasos(rutaMapbox);
          setPasos(lista.length ? lista : null);
          setDistanciaRuta(rutaMapbox.distance || 0);
        } else {
          setRuta(recta);
          setPasos(null);
        }
      })
      .catch((err) => {
        if (err.name !== 'AbortError') {
          setRuta(recta);
          setPasos(null);
        }
      })
      .finally(() => setVersionVista((v) => v + 1));
    return () => controller.abort();
  }, [origen, destino]);

  const rutaActual = useMemo(
    () => ruta || (origen && destino ? [origen, destino] : null),
    [ruta, origen, destino]
  );
  const acumulado = useMemo(() => {
    if (!rutaActual) return [];
    const acc = [0];
    for (let i = 1; i < rutaActual.length; i++) acc.push(acc[i - 1] + haversineKm(rutaActual[i - 1], rutaActual[i]));
    return acc;
  }, [rutaActual]);
  const distanciaTotal = acumulado[acumulado.length - 1] || 0;

  // ---------- simulación del avance ----------
  const estado = asistencia.estado;
  const duracionTotal = seg.duracion_total_seg || 0;
  let progreso = 0;
  let segundosRestantes = duracionTotal;
  if (estado === 'en_camino') {
    const transcurrido = (seg.segundos_en_camino || 0) + (ahora - recibidoEn) / 1000;
    progreso = duracionTotal > 0 ? Math.min(1, transcurrido / duracionTotal) : 1;
    segundosRestantes = Math.max(0, duracionTotal - transcurrido);
  } else if (estado === 'en_lugar' || estado === 'finalizada') {
    progreso = 1;
    segundosRestantes = 0;
  }

  const mostrarMovil = Boolean(rutaActual && ['asignada', 'en_camino', 'en_lugar'].includes(estado));
  const { punto: posMovil, indice } = rutaActual ? puntoEnRuta(rutaActual, acumulado, progreso) : { punto: null, indice: 0 };
  const recorrido = useMemo(
    () => (rutaActual && estado === 'en_camino' && posMovil ? [...rutaActual.slice(0, indice + 1), posMovil] : null),
    [rutaActual, estado, indice, posMovil]
  );
  const pendiente = useMemo(
    () => (rutaActual ? (estado === 'en_camino' && posMovil ? [posMovil, ...rutaActual.slice(indice + 1)] : rutaActual) : null),
    [rutaActual, estado, indice, posMovil]
  );
  const distanciaRestante = distanciaTotal * (1 - progreso);

  // ---------- indicaciones estilo GPS ----------
  const enRecorrido = ['asignada', 'en_camino', 'en_lugar'].includes(estado);
  const metrosRecorridos = progreso * distanciaRuta;
  const idxPaso = pasos ? indicePasoActual(pasos, metrosRecorridos) : 0;
  const proximoPaso = pasos ? pasos[Math.min(idxPaso + 1, pasos.length - 1)] : null;
  const metrosHastaManiobra = proximoPaso ? Math.max(0, proximoPaso.inicio - metrosRecorridos) : 0;
  const llego = progreso >= 1 || estado === 'en_lugar';
  const pasoCartel = !pasos ? null : llego ? pasos[pasos.length - 1] : estado === 'asignada' ? pasos[0] : proximoPaso;
  const calleAhora = pasos && estado === 'en_camino' && !llego ? calleActual(pasos, idxPaso) : '';
  const via = useMemo(() => (pasos ? resumenVia(pasos) : []), [pasos]);
  const rumboMovil = rutaActual && rutaActual.length > 1
    ? rumboEntre(rutaActual[Math.min(indice, rutaActual.length - 2)], rutaActual[Math.min(indice + 1, rutaActual.length - 1)])
    : 0;
  const IconoCartel = pasoCartel ? ICONOS_MANIOBRA[pasoCartel.icono] || ArrowUp : null;

  const irAPaso = (paso) => {
    if (mapRef.current && paso.ubicacion) {
      mapRef.current.flyTo({ center: [paso.ubicacion[1], paso.ubicacion[0]], zoom: 17, duration: 800 });
    }
  };

  // Inicializar Mapbox una vez cuando hay destino y token
  useEffect(() => {
    if (!MAPBOX_TOKEN || !destino || !mapContainerRef.current) return;
    mapboxgl.accessToken = MAPBOX_TOKEN;

    const map = new mapboxgl.Map({
      container: mapContainerRef.current,
      style: MAPBOX_STYLE,
      center: [destino[1], destino[0]],
      zoom: 15,
      pitch: 45,
    });
    mapRef.current = map;

    map.on('load', () => {
      map.addSource('ruta-recorrido', { type: 'geojson', data: aGeoJsonLinea(null) });
      map.addLayer({
        id: 'ruta-recorrido-layer',
        type: 'line',
        source: 'ruta-recorrido',
        layout: { 'line-join': 'round', 'line-cap': 'round' },
        paint: { 'line-color': '#94a3b8', 'line-width': 5, 'line-dasharray': [1.5, 1.8] },
      });

      map.addSource('ruta-pendiente', { type: 'geojson', data: aGeoJsonLinea(null) });
      map.addLayer({
        id: 'ruta-pendiente-layer',
        type: 'line',
        source: 'ruta-pendiente',
        layout: { 'line-join': 'round', 'line-cap': 'round' },
        paint: { 'line-color': '#2563eb', 'line-width': 6, 'line-opacity': 0.9 },
      });

      setMapaListo(true);
      map.resize();
    });

    const observador = typeof ResizeObserver !== 'undefined' ? new ResizeObserver(() => map.resize()) : null;
    observador?.observe(mapContainerRef.current);

    return () => {
      observador?.disconnect();
      setMapaListo(false);
      markerDestinoRef.current?.remove();
      markerDestinoRef.current = null;
      markerMovilRef.current?.remove();
      markerMovilRef.current = null;
      markersManiobraRef.current.forEach((m) => m.remove());
      markersManiobraRef.current = [];
      map.remove();
      mapRef.current = null;
    };
    // Solo inicializar al montar si existe destino
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [Boolean(destino)]);

  // Encuadre inicial / recentrado manual / cambio de estado
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !destino) return;
    if (mostrarMovil && origen) {
      const bounds = new mapboxgl.LngLatBounds();
      bounds.extend([destino[1], destino[0]]);
      bounds.extend([origen[1], origen[0]]);
      map.fitBounds(bounds, { padding: { top: 90, bottom: 55, left: 55, right: 55 }, maxZoom: 16, duration: 600 });
    } else {
      map.easeTo({ center: [destino[1], destino[0]], zoom: 15, duration: 500 });
    }
  }, [versionVista, estado, destino, origen, mostrarMovil]);

  // Marcador del incidente (destino)
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !destino) return;
    markerDestinoRef.current?.remove();
    const el = crearElementoIncidente(estado === 'solicitada', esProveedor ? 'Conductor' : 'Tu ubicación');
    markerDestinoRef.current = new mapboxgl.Marker({ element: el, anchor: 'center' })
      .setLngLat([destino[1], destino[0]])
      .addTo(map);
  }, [destino, estado, esProveedor, mapaListo]);

  // Marcador de la grúa (se mueve y rota en cada tick sin recrearse)
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;

    if (!mostrarMovil || !posMovil) {
      markerMovilRef.current?.remove();
      markerMovilRef.current = null;
      return;
    }

    if (!markerMovilRef.current) {
      const el = crearElementoMovil(asistencia.proveedor_nombre);
      markerMovilRef.current = new mapboxgl.Marker({ element: el, anchor: 'center' })
        .setLngLat([posMovil[1], posMovil[0]])
        .addTo(map);
    } else {
      markerMovilRef.current.setLngLat([posMovil[1], posMovil[0]]);
    }

    const flecha = markerMovilRef.current.getElement().querySelector('[data-flecha="1"]');
    if (flecha) flecha.style.transform = `rotate(${Math.round(rumboMovil)}deg)`;
  }, [mostrarMovil, posMovil, rumboMovil, asistencia.proveedor_nombre, mapaListo]);

  // Puntos de maniobra / giro sobre el mapa
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;

    markersManiobraRef.current.forEach((m) => m.remove());
    markersManiobraRef.current = [];

    if (!mostrarMovil || !pasos) return;

    pasos.forEach((p, idx) => {
      if (!p.ubicacion || p.tipo === 'arrive' || p.tipo === 'depart') return;
      const el = crearElementoManiobra(p.rumbo, idx < idxPaso, p.texto);
      el.addEventListener('click', () => irAPaso(p));
      const m = new mapboxgl.Marker({ element: el, anchor: 'center' })
        .setLngLat([p.ubicacion[1], p.ubicacion[0]])
        .addTo(map);
      markersManiobraRef.current.push(m);
    });
  }, [mostrarMovil, pasos, idxPaso, mapaListo]);

  // Líneas de ruta (recorrido y pendiente)
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapaListo) return;
    map.getSource('ruta-recorrido')?.setData(aGeoJsonLinea(recorrido));
    map.getSource('ruta-pendiente')?.setData(aGeoJsonLinea(mostrarMovil ? pendiente : null));
  }, [mapaListo, recorrido, pendiente, mostrarMovil]);

  // ---------- textos ----------
  const pasoActual = Math.max(0, PASOS.findIndex((p) => p.id === estado));
  const titulo = {
    solicitada: 'Buscando el auxilio más cercano…',
    asignada: esProveedor ? 'Pedido aceptado: preparando el móvil' : `${asistencia.proveedor_nombre} aceptó tu pedido`,
    en_camino: progreso >= 1 ? (esProveedor ? 'El móvil está llegando' : 'Tu auxilio está llegando') : esProveedor ? `Móvil en camino hacia ${asistencia.usuario_nombre}` : 'Tu auxilio está en camino',
    en_lugar: esProveedor ? 'Móvil en el lugar del incidente' : '¡Tu auxilio llegó!',
    finalizada: 'Servicio finalizado',
    cancelada: 'Solicitud cancelada',
  }[estado] || 'Seguimiento del auxilio';

  const telefono = esProveedor ? asistencia.telefono_contacto : asistencia.proveedor_telefono;
  const urlRutaExterna = origen && destino
    ? `https://www.google.com/maps/dir/?api=1&origin=${origen[0]},${origen[1]}&destination=${destino[0]},${destino[1]}&travelmode=driving`
    : null;

  return (
    <div className="fixed inset-0 z-[60] flex items-center justify-center bg-black/75 backdrop-blur-sm p-2 sm:p-4">
      <div className="bg-white rounded-2xl shadow-2xl w-full max-w-3xl h-[92vh] sm:h-[85vh] flex flex-col overflow-hidden animate-in fade-in zoom-in-95 duration-200">

        {/* Header */}
        <div className="bg-gradient-to-r from-red-600 to-rose-700 text-white px-5 py-4 flex items-center justify-between gap-3">
          <div className="flex items-center gap-3 min-w-0">
            <div className="w-10 h-10 rounded-xl bg-white/20 flex items-center justify-center flex-shrink-0">
              <Navigation className="w-5 h-5" />
            </div>
            <div className="min-w-0">
              <span className="text-[10px] uppercase font-extrabold tracking-widest text-red-200">
                Seguimiento en vivo • {asistencia.tipo_asistencia}
              </span>
              <h2 className="text-lg font-black leading-tight truncate">{titulo}</h2>
            </div>
          </div>
          <button onClick={onClose} className="text-red-200 hover:text-white text-xl font-bold flex-shrink-0" aria-label="Cerrar">
            ✕
          </button>
        </div>

        {/* Mapa */}
        <div className="relative flex-1 min-h-0">
          {!MAPBOX_TOKEN ? (
            <div className="w-full h-full flex items-center justify-center text-sm text-slate-600 bg-slate-100 p-6 text-center">
              Falta configurar <code className="mx-1 font-mono font-bold">VITE_MAPBOX_TOKEN</code> para visualizar el mapa de Mapbox.
            </div>
          ) : destino ? (
            <div ref={mapContainerRef} className="w-full h-full" />
          ) : (
            <div className="w-full h-full flex items-center justify-center text-sm text-slate-500 bg-slate-100">
              No hay coordenadas GPS para este incidente.
            </div>
          )}

          {/* Cartel flotante de navegación estilo GPS */}
          {enRecorrido && pasoCartel && (
            <div className="absolute top-3 left-3 right-14 sm:right-auto z-10 max-w-sm bg-slate-900/95 text-white rounded-2xl p-3 shadow-2xl border border-slate-700/80 backdrop-blur-md animate-in fade-in slide-in-from-top-2 duration-300">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-blue-600 text-white flex items-center justify-center flex-shrink-0 shadow-md">
                  {IconoCartel && <IconoCartel className="w-5 h-5 stroke-[2.5]" />}
                </div>
                <div className="min-w-0 flex-1">
                  <div className="text-[11px] font-extrabold text-blue-400 tracking-wider uppercase flex items-center gap-1.5">
                    {llego ? 'Destino' : estado === 'asignada' ? 'Primer tramo' : `En ${formatDistancia(metrosHastaManiobra / 1000)}`}
                  </div>
                  <div className="text-sm font-black leading-tight text-white truncate">
                    {pasoCartel.texto}
                  </div>
                </div>
              </div>
            </div>
          )}

          {destino && MAPBOX_TOKEN && (
            <button
              type="button"
              onClick={() => setVersionVista((v) => v + 1)}
              className="absolute top-3 right-3 z-10 bg-white text-slate-700 hover:text-blue-600 shadow-lg rounded-xl p-2.5 border border-slate-200 transition-colors"
              title="Recentrar mapa"
            >
              <LocateFixed className="w-5 h-5" />
            </button>
          )}

          {estado === 'solicitada' && (
            <div className="absolute top-3 left-3 z-10 bg-white/95 shadow-lg rounded-xl px-3 py-2 text-xs font-bold text-slate-700 flex items-center gap-2">
              <span className="w-2.5 h-2.5 rounded-full bg-red-500 animate-ping" />
              Buscando móvil disponible…
            </div>
          )}
        </div>

        {/* Tarjeta inferior */}
        <div className="border-t border-slate-200 p-4 sm:p-5 space-y-3 bg-white overflow-y-auto max-h-[45vh]">
          {/* Stepper */}
          <div className="flex items-center">
            {PASOS.map((p, i) => {
              const hecho = i <= pasoActual || estado === 'finalizada';
              return (
                <React.Fragment key={p.id}>
                  <div className="flex flex-col items-center gap-1 min-w-0">
                    <div className={`w-6 h-6 rounded-full flex items-center justify-center text-[10px] font-black ${hecho ? 'bg-red-600 text-white' : 'bg-slate-200 text-slate-500'}`}>
                      {hecho ? <CheckCircle2 className="w-4 h-4" /> : i + 1}
                    </div>
                    <span className={`text-[10px] font-bold whitespace-nowrap ${hecho ? 'text-slate-800' : 'text-slate-400'}`}>{p.label}</span>
                  </div>
                  {i < PASOS.length - 1 && (
                    <div className={`flex-1 h-1 mx-1 rounded-full mb-4 ${i < pasoActual || estado === 'finalizada' ? 'bg-red-500' : 'bg-slate-200'}`} />
                  )}
                </React.Fragment>
              );
            })}
          </div>

          {/* Información de calles e itinerario actual */}
          {enRecorrido && (
            <div className="bg-slate-50 border border-slate-200 rounded-xl px-3 py-2 flex items-center justify-between text-xs">
              <div className="flex items-center gap-2 min-w-0">
                <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse flex-shrink-0"></span>
                <span className="text-slate-500 font-semibold">Ahora por:</span>
                <span className="font-extrabold text-slate-800 truncate">
                  {calleAhora || (llego ? 'En destino' : 'Calculando calle...')}
                </span>
              </div>
              {via.length > 0 && (
                <span className="text-[11px] text-slate-400 hidden sm:inline truncate max-w-[220px]">
                  Vía {via.join(' y ')}
                </span>
              )}
            </div>
          )}

          {/* Acordeón de recorrido por calles */}
          {pasos && pasos.length > 0 && (
            <div className="space-y-1.5">
              <button
                type="button"
                onClick={() => setVerPasos(!verPasos)}
                className="w-full flex items-center justify-between text-xs font-bold text-slate-700 bg-slate-100 hover:bg-slate-200 px-3 py-2 rounded-xl transition-colors"
              >
                <span className="flex items-center gap-2">
                  <Route className="w-4 h-4 text-blue-600" />
                  Itinerario por calles ({pasos.length} indicaciones)
                </span>
                <ChevronDown className={`w-4 h-4 text-slate-500 transition-transform ${verPasos ? 'rotate-180' : ''}`} />
              </button>

              {verPasos && (
                <div className="max-h-40 overflow-y-auto space-y-1.5 pr-1 border border-slate-200 rounded-xl p-2 bg-slate-50/50">
                  {pasos.map((p, idx) => {
                    const Icono = ICONOS_MANIOBRA[p.icono] || ArrowUp;
                    const esActual = idx === idxPaso && estado === 'en_camino' && !llego;
                    const yaHecho = idx < idxPaso || llego;
                    return (
                      <div
                        key={idx}
                        onClick={() => irAPaso(p)}
                        className={`flex items-center justify-between p-2 rounded-lg text-xs cursor-pointer transition-all ${
                          esActual
                            ? 'bg-blue-50 border border-blue-300 font-bold text-blue-900 shadow-sm'
                            : yaHecho
                            ? 'text-slate-400 bg-white/60 line-through'
                            : 'text-slate-700 bg-white hover:bg-slate-100'
                        }`}
                        title="Click para ver esta intersección en el mapa"
                      >
                        <div className="flex items-center gap-2.5 min-w-0">
                          <div className={`w-6 h-6 rounded-md flex items-center justify-center flex-shrink-0 ${
                            esActual ? 'bg-blue-600 text-white' : yaHecho ? 'bg-slate-200 text-slate-400' : 'bg-slate-100 text-slate-600'
                          }`}>
                            <Icono className="w-3.5 h-3.5" />
                          </div>
                          <span className="truncate">{p.texto}</span>
                        </div>
                        {p.distancia > 0 && (
                          <span className={`text-[10px] whitespace-nowrap ml-2 font-mono ${esActual ? 'text-blue-600 font-bold' : 'text-slate-400'}`}>
                            {formatDistancia(p.distancia / 1000)}
                          </span>
                        )}
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4 pt-1">
            <div className="flex items-center gap-3 min-w-0">
              <div className="w-11 h-11 rounded-xl bg-slate-900 text-amber-400 flex items-center justify-center flex-shrink-0">
                <Truck className="w-6 h-6" />
              </div>
              <div className="min-w-0">
                <div className="font-black text-slate-900 truncate">
                  {esProveedor
                    ? asistencia.usuario_nombre
                    : estado === 'solicitada'
                    ? 'Buscando auxilio cercano...'
                    : asistencia.proveedor_nombre}
                </div>
                <div className="text-xs text-slate-500 truncate">{asistencia.vehiculo_info}</div>
                <div className="text-xs text-slate-500 flex items-center gap-1 truncate">
                  <MapPin className="w-3 h-3 text-red-500 flex-shrink-0" />
                  <span className="truncate">{asistencia.direccion_incidente}</span>
                </div>
              </div>
            </div>

            <div className="flex items-center gap-2 flex-shrink-0">
              {['asignada', 'en_camino'].includes(estado) && (
                <div className="flex gap-2">
                  <div className="bg-blue-50 border border-blue-100 rounded-xl px-3 py-2 text-center">
                    <div className="text-[10px] font-bold uppercase text-blue-500 flex items-center gap-1 justify-center">
                      <Clock className="w-3 h-3" /> Llega en
                    </div>
                    <div className="text-sm font-black text-blue-700">{formatTiempo(segundosRestantes)}</div>
                  </div>
                  {distanciaTotal > 0 && (
                    <div className="bg-slate-50 border border-slate-200 rounded-xl px-3 py-2 text-center">
                      <div className="text-[10px] font-bold uppercase text-slate-500">Distancia</div>
                      <div className="text-sm font-black text-slate-800">{formatDistancia(distanciaRestante)}</div>
                    </div>
                  )}
                </div>
              )}
              {estado === 'en_lugar' && (
                <span className="bg-emerald-100 text-emerald-800 font-bold text-xs px-3 py-2 rounded-xl">
                  {esProveedor ? 'Arribado' : 'El móvil está con vos'}
                </span>
              )}
              {telefono && (esProveedor || estado !== 'solicitada') && (
                <a
                  href={`tel:${telefono}`}
                  className="w-10 h-10 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white flex items-center justify-center shadow transition-colors"
                  title={esProveedor ? 'Llamar al conductor' : 'Llamar al proveedor'}
                >
                  <Phone className="w-4 h-4" />
                </a>
              )}
            </div>
          </div>

          {esProveedor && urlRutaExterna && ['asignada', 'en_camino'].includes(estado) && (
            <a
              href={urlRutaExterna}
              target="_blank"
              rel="noopener noreferrer"
              className="w-full py-2.5 bg-slate-900 hover:bg-slate-800 text-white rounded-xl text-xs font-bold flex items-center justify-center gap-2 transition-colors"
            >
              <ExternalLink className="w-4 h-4" /> Abrir navegación GPS externa
            </a>
          )}
        </div>
      </div>
    </div>
  );
}
