import React, { useEffect, useMemo, useRef, useState } from 'react';
import mapboxgl from 'mapbox-gl';
import 'mapbox-gl/dist/mapbox-gl.css';
import { MAPBOX_TOKEN, MAPBOX_STYLE, crearCirculoGeoJson } from '../config/mapbox';

const CENTRO_AMBA = [-58.3816, -34.6037];

const coordenadasValidas = (t) =>
  t.latitud != null &&
  t.latitud !== '' &&
  t.longitud != null &&
  t.longitud !== '' &&
  Number.isFinite(Number(t.latitud)) &&
  Number.isFinite(Number(t.longitud)) &&
  Math.abs(Number(t.latitud)) <= 90 &&
  Math.abs(Number(t.longitud)) <= 180;

function crearElementoMarcadorTaller() {
  const el = document.createElement('div');
  el.style.cssText =
    'width:36px;height:36px;border-radius:50% 50% 50% 5px;transform:rotate(-45deg);background:#16a34a;border:3px solid white;box-shadow:0 3px 10px rgba(0,0,0,.35);display:flex;align-items:center;justify-content:center;cursor:pointer;';
  const span = document.createElement('span');
  span.style.cssText = 'transform:rotate(45deg);font-size:18px;line-height:1;';
  span.textContent = '🔧';
  el.appendChild(span);
  return el;
}

function crearElementoMarcadorUsuario() {
  const el = document.createElement('div');
  el.style.cssText =
    'width:20px;height:20px;border-radius:50%;background:#2563eb;border:4px solid white;box-shadow:0 0 0 9px rgba(37,99,235,.22),0 2px 9px rgba(0,0,0,.35);';
  return el;
}

function crearPopupTaller(t, onPedirPresupuesto) {
  const wrap = document.createElement('div');
  wrap.className = 'space-y-1 text-sm text-slate-800';
  wrap.style.maxWidth = '240px';

  const titulo = document.createElement('strong');
  titulo.className = 'block text-slate-900';
  titulo.textContent = t.nombre || 'Taller';
  wrap.appendChild(titulo);

  const esp = document.createElement('p');
  esp.style.margin = '4px 0';
  esp.textContent = t.especialidad || 'Taller';
  wrap.appendChild(esp);

  if (t.direccion) {
    const dir = document.createElement('p');
    dir.style.margin = '4px 0';
    dir.textContent = t.direccion;
    wrap.appendChild(dir);
  }

  if (t.horario_atencion) {
    const hor = document.createElement('p');
    hor.style.margin = '4px 0';
    hor.textContent = `Horario: ${t.horario_atencion}`;
    wrap.appendChild(hor);
  }

  if (t.calificacion_promedio != null) {
    const cal = document.createElement('p');
    cal.style.margin = '4px 0';
    cal.textContent = `★ ${Number(t.calificacion_promedio).toFixed(1)} (${t.total_calificaciones || 0})`;
    wrap.appendChild(cal);
  }

  if (t.telefono) {
    const telP = document.createElement('p');
    telP.style.margin = '4px 0';
    const telA = document.createElement('a');
    telA.href = `tel:${String(t.telefono).replace(/[^\d+]/g, '')}`;
    telA.className = 'text-blue-600 hover:underline';
    telA.textContent = `Llamar: ${t.telefono}`;
    telP.appendChild(telA);
    wrap.appendChild(telP);
  }

  const dirP = document.createElement('p');
  dirP.style.margin = '4px 0';
  const dirA = document.createElement('a');
  dirA.target = '_blank';
  dirA.rel = 'noopener noreferrer';
  dirA.className = 'text-blue-600 hover:underline font-medium';
  dirA.href = `https://www.google.com/maps/dir/?api=1&destination=${Number(t.latitud)},${Number(t.longitud)}`;
  dirA.textContent = 'Cómo llegar';
  dirP.appendChild(dirA);
  wrap.appendChild(dirP);

  if (onPedirPresupuesto) {
    const btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'mt-1 bg-blue-600 hover:bg-blue-700 text-white px-3 py-1.5 rounded-lg text-xs font-bold';
    btn.textContent = 'Pedir presupuesto';
    btn.addEventListener('click', () => onPedirPresupuesto(t));
    wrap.appendChild(btn);
  }

  return wrap;
}

export default function MapaEstablecimientos({ talleres = [], onPedirPresupuesto }) {
  const [busqueda, setBusqueda] = useState('');
  const [especialidad, setEspecialidad] = useState('');
  const [ubicacion, setUbicacion] = useState(null);
  const [solicitudUbicacion, setSolicitudUbicacion] = useState(0);
  const [buscandoUbicacion, setBuscandoUbicacion] = useState(false);
  const [errorUbicacion, setErrorUbicacion] = useState('');

  const mapContainerRef = useRef(null);
  const mapRef = useRef(null);
  const mapListoRef = useRef(false);
  const markersTalleresRef = useRef([]);
  const markerUsuarioRef = useRef(null);
  const onPedirPresupuestoRef = useRef(onPedirPresupuesto);

  useEffect(() => {
    onPedirPresupuestoRef.current = onPedirPresupuesto;
  }, [onPedirPresupuesto]);

  const aprobados = useMemo(
    () => (Array.isArray(talleres) ? talleres : []).filter((t) => String(t.estado || '').toLowerCase() === 'aprobado' && coordenadasValidas(t)),
    [talleres]
  );

  const especialidades = useMemo(
    () => [...new Set(aprobados.flatMap((t) => String(t.especialidad || '').split(',').map((s) => s.trim()).filter(Boolean)))].sort((a, b) => a.localeCompare(b, 'es')),
    [aprobados]
  );

  const filtrados = useMemo(
    () =>
      aprobados.filter(
        (t) =>
          `${t.nombre || ''} ${t.direccion || ''} ${t.especialidad || ''}`
            .toLocaleLowerCase('es')
            .includes(busqueda.toLocaleLowerCase('es')) &&
          (!especialidad ||
            String(t.especialidad || '')
              .toLocaleLowerCase('es')
              .split(',')
              .some((s) => s.trim() === especialidad.toLocaleLowerCase('es')))
      ),
    [aprobados, busqueda, especialidad]
  );

  // Inicializar mapa Mapbox una vez
  useEffect(() => {
    if (!MAPBOX_TOKEN || !mapContainerRef.current) return;
    mapboxgl.accessToken = MAPBOX_TOKEN;

    const map = new mapboxgl.Map({
      container: mapContainerRef.current,
      style: MAPBOX_STYLE,
      center: CENTRO_AMBA,
      zoom: 11,
      pitch: 35,
      scrollZoom: false,
    });
    map.addControl(new mapboxgl.NavigationControl({ showCompass: true }), 'top-right');
    mapRef.current = map;

    map.on('load', () => {
      mapListoRef.current = true;
      map.addSource('ubicacion-precision', {
        type: 'geojson',
        data: { type: 'FeatureCollection', features: [] },
      });
      map.addLayer({
        id: 'ubicacion-precision-fill',
        type: 'fill',
        source: 'ubicacion-precision',
        paint: { 'fill-color': '#2563eb', 'fill-opacity': 0.08 },
      });
      map.addLayer({
        id: 'ubicacion-precision-line',
        type: 'line',
        source: 'ubicacion-precision',
        paint: { 'line-color': '#2563eb', 'line-width': 1, 'line-opacity': 0.5 },
      });
      map.resize();
    });

    const observador = typeof ResizeObserver !== 'undefined' ? new ResizeObserver(() => map.resize()) : null;
    observador?.observe(mapContainerRef.current);

    return () => {
      observador?.disconnect();
      mapListoRef.current = false;
      markersTalleresRef.current.forEach((m) => m.remove());
      markersTalleresRef.current = [];
      markerUsuarioRef.current?.remove();
      markerUsuarioRef.current = null;
      map.remove();
      mapRef.current = null;
    };
  }, []);

  // Actualizar marcadores de talleres y encuadre cuando cambian los filtros
  useEffect(() => {
    const map = mapRef.current;
    if (!map) return;

    markersTalleresRef.current.forEach((m) => m.remove());
    markersTalleresRef.current = [];

    const bounds = new mapboxgl.LngLatBounds();
    filtrados.forEach((t) => {
      const lngLat = [Number(t.longitud), Number(t.latitud)];
      const popup = new mapboxgl.Popup({ offset: 28, maxWidth: '280px' }).setDOMContent(
        crearPopupTaller(t, (taller) => onPedirPresupuestoRef.current?.(taller))
      );
      const marker = new mapboxgl.Marker({ element: crearElementoMarcadorTaller(), anchor: 'bottom' })
        .setLngLat(lngLat)
        .setPopup(popup)
        .addTo(map);
      markersTalleresRef.current.push(marker);
      bounds.extend(lngLat);
    });

    if (filtrados.length === 1) {
      map.easeTo({ center: [Number(filtrados[0].longitud), Number(filtrados[0].latitud)], zoom: 14, duration: 500 });
    } else if (filtrados.length > 1) {
      map.fitBounds(bounds, { padding: 50, maxZoom: 14, duration: 500 });
    }
  }, [filtrados]);

  // Actualizar marcador y círculo de precisión del usuario
  useEffect(() => {
    const map = mapRef.current;
    if (!map || !ubicacion) return;

    const lngLat = [ubicacion.lng, ubicacion.lat];
    if (!markerUsuarioRef.current) {
      markerUsuarioRef.current = new mapboxgl.Marker({ element: crearElementoMarcadorUsuario(), anchor: 'center' })
        .setLngLat(lngLat)
        .addTo(map);
    } else {
      markerUsuarioRef.current.setLngLat(lngLat);
    }

    const actualizarCirculo = () => {
      const src = map.getSource('ubicacion-precision');
      if (src) src.setData(crearCirculoGeoJson(ubicacion.lng, ubicacion.lat, ubicacion.precision || 1));
    };

    if (mapListoRef.current) actualizarCirculo();
    else map.once('load', actualizarCirculo);

    if (solicitudUbicacion > 0) {
      map.flyTo({ center: lngLat, zoom: 15, duration: 800 });
    }
  }, [ubicacion, solicitudUbicacion]);

  const localizar = () => {
    if (!navigator.geolocation) {
      setErrorUbicacion('Tu navegador no admite geolocalización.');
      return;
    }
    setErrorUbicacion('');
    setBuscandoUbicacion(true);
    navigator.geolocation.getCurrentPosition(
      (p) => {
        setUbicacion({ lat: p.coords.latitude, lng: p.coords.longitude, precision: p.coords.accuracy });
        setSolicitudUbicacion((n) => n + 1);
        setBuscandoUbicacion(false);
      },
      () => {
        setErrorUbicacion('No se pudo obtener tu ubicación. Revisá los permisos del navegador.');
        setBuscandoUbicacion(false);
      },
      { enableHighAccuracy: true, timeout: 15000, maximumAge: 30000 }
    );
  };

  return (
    <section className="bg-white border border-slate-200 rounded-2xl p-4 sm:p-6 shadow-sm space-y-4">
      <div>
        <h2 className="text-xl font-extrabold text-slate-900">Mapa de Servicios</h2>
        <p className="text-xs text-slate-500">Explorá talleres aprobados y encontrá cómo llegar con Mapbox.</p>
      </div>
      <div className="flex flex-col sm:flex-row gap-2">
        <input
          aria-label="Buscar talleres"
          value={busqueda}
          onChange={(e) => setBusqueda(e.target.value)}
          placeholder="Buscar taller, dirección o servicio"
          className="flex-1 min-w-0 border border-slate-300 rounded-xl px-3 py-2 text-sm"
        />
        <select
          aria-label="Filtrar especialidad"
          value={especialidad}
          onChange={(e) => setEspecialidad(e.target.value)}
          className="border border-slate-300 rounded-xl px-3 py-2 text-sm"
        >
          <option value="">Todas las especialidades</option>
          {especialidades.map((s) => (
            <option key={s} value={s}>
              {s}
            </option>
          ))}
        </select>
        <button
          type="button"
          onClick={localizar}
          disabled={buscandoUbicacion}
          className="bg-blue-600 hover:bg-blue-700 disabled:opacity-60 text-white rounded-xl px-4 py-2 text-sm font-bold"
        >
          {buscandoUbicacion ? 'Localizando...' : 'Mi ubicación'}
        </button>
      </div>
      {errorUbicacion && (
        <p role="alert" className="text-xs text-red-700">
          {errorUbicacion}
        </p>
      )}
      <p className="text-xs text-slate-500">{filtrados.length} establecimiento(s) con ubicación disponible</p>
      <div className="h-[420px] sm:h-[500px] rounded-xl overflow-hidden border border-slate-200 relative z-0">
        {MAPBOX_TOKEN ? (
          <div ref={mapContainerRef} className="w-full h-full" />
        ) : (
          <div className="w-full h-full flex items-center justify-center bg-slate-100 text-xs text-slate-600 p-6 text-center">
            Falta configurar <code className="mx-1 font-mono font-bold">VITE_MAPBOX_TOKEN</code> para mostrar el mapa de Mapbox.
          </div>
        )}
      </div>
      {ubicacion && (
        <p className="text-xs text-slate-500">
          El círculo azul indica la precisión estimada de tu ubicación (aprox. {Math.round(ubicacion.precision)} m).
        </p>
      )}
      {filtrados.length === 0 && (
        <p className="text-sm text-slate-500">No hay talleres aprobados con coordenadas para los filtros seleccionados.</p>
      )}
    </section>
  );
}
