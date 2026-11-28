// Configuración y helpers de Mapbox (Mapas, Directions API y Geocoding API).

export const MAPBOX_TOKEN = (import.meta.env.VITE_MAPBOX_TOKEN || '').trim();
export const MAPBOX_STYLE = 'mapbox://styles/mapbox/streets-v12';

const GEOCODING_V6 = 'https://api.mapbox.com/search/geocode/v6';
const DIRECTIONS_V5 = 'https://api.mapbox.com/directions/v5/mapbox/driving';

/**
 * Geocodificación inversa (lat, lng -> dirección legible) usando Mapbox Geocoding API.
 */
export async function obtenerDireccionPorCoordenadas(lat, lng, signal) {
  if (!MAPBOX_TOKEN) {
    throw new Error('Falta configurar VITE_MAPBOX_TOKEN');
  }
  const url = `${GEOCODING_V6}/reverse?longitude=${encodeURIComponent(lng)}&latitude=${encodeURIComponent(lat)}&language=es&limit=1&access_token=${encodeURIComponent(MAPBOX_TOKEN)}`;
  const res = await fetch(url, { signal });
  if (!res.ok) throw new Error(`Mapbox reverse geocoding HTTP ${res.status}`);
  const data = await res.json();
  const feature = data?.features?.[0];
  const props = feature?.properties || {};
  return (
    props.full_address ||
    [props.name, props.place_formatted].filter(Boolean).join(', ') ||
    `${lat}, ${lng}`
  );
}

/**
 * Geocodificación directa (dirección -> { lat, lng, direccion }) usando Mapbox Geocoding API.
 */
export async function buscarCoordenadasPorDireccion(direccion, signal) {
  if (!MAPBOX_TOKEN) {
    throw new Error('Falta configurar VITE_MAPBOX_TOKEN');
  }
  const url = `${GEOCODING_V6}/forward?q=${encodeURIComponent(direccion)}&language=es&country=AR&limit=1&access_token=${encodeURIComponent(MAPBOX_TOKEN)}`;
  const res = await fetch(url, { signal });
  if (!res.ok) throw new Error(`Mapbox forward geocoding HTTP ${res.status}`);
  const data = await res.json();
  const feature = data?.features?.[0];
  const coords = feature?.geometry?.coordinates;
  if (!Array.isArray(coords) || coords.length < 2) return null;
  return {
    lng: Number(coords[0]),
    lat: Number(coords[1]),
    direccion: feature?.properties?.full_address || direccion,
  };
}

/**
 * Ruta vehicular por calles con maniobras giro a giro usando Mapbox Directions API.
 * origen y destino son [lat, lng].
 */
export async function obtenerRutaMapbox(origen, destino, signal) {
  if (!MAPBOX_TOKEN) {
    throw new Error('Falta configurar VITE_MAPBOX_TOKEN');
  }
  const coordsParam = `${origen[1]},${origen[0]};${destino[1]},${destino[0]}`;
  const url = `${DIRECTIONS_V5}/${coordsParam}?geometries=geojson&overview=full&steps=true&language=es&access_token=${encodeURIComponent(MAPBOX_TOKEN)}`;
  const res = await fetch(url, { signal });
  if (!res.ok) throw new Error(`Mapbox directions HTTP ${res.status}`);
  const data = await res.json();
  return data?.routes?.[0] || null;
}

/**
 * Genera un polígono GeoJSON aproximando un círculo de `radioMetros` alrededor de [lng, lat].
 */
export function crearCirculoGeoJson(lng, lat, radioMetros, pasos = 48) {
  const km = Math.max(radioMetros, 1) / 1000;
  const distX = km / (111.32 * Math.cos((lat * Math.PI) / 180));
  const distY = km / 110.574;
  const coords = [];
  for (let i = 0; i <= pasos; i++) {
    const theta = (i / pasos) * (2 * Math.PI);
    coords.push([lng + distX * Math.cos(theta), lat + distY * Math.sin(theta)]);
  }
  return {
    type: 'FeatureCollection',
    features: [
      {
        type: 'Feature',
        geometry: { type: 'Polygon', coordinates: [coords] },
      },
    ],
  };
}
