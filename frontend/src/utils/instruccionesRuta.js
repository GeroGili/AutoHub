// Traducción de los pasos de OSRM (motor de rutas de OpenStreetMap) a indicaciones
// estilo GPS en español rioplatense, y cálculo del paso actual según el avance.

const DIRECCION = {
  right: 'a la derecha',
  'slight right': 'levemente a la derecha',
  'sharp right': 'cerrado a la derecha',
  left: 'a la izquierda',
  'slight left': 'levemente a la izquierda',
  'sharp left': 'cerrado a la izquierda',
};

const enCalle = (calle) => (calle ? ` en ${calle}` : '');
const porCalle = (calle) => (calle ? ` por ${calle}` : '');
const haciaCalle = (calle) => (calle ? ` hacia ${calle}` : '');

const fraseGiro = (modificador, calle) => {
  if (modificador === 'uturn') return `Hacé un giro en U${porCalle(calle)}`;
  if (!modificador || modificador === 'straight') return `Seguí derecho${porCalle(calle)}`;
  return `Girá ${DIRECCION[modificador] || ''}${enCalle(calle)}`.replace('  ', ' ');
};

/** Convierte la ruta de OSRM en una lista de pasos normalizados con texto en español. */
export function normalizarPasos(rutaOsrm) {
  const steps = rutaOsrm?.legs?.flatMap((leg) => leg.steps || []) || [];
  let acumulado = 0;
  return steps.map((s) => {
    const m = s.maneuver || {};
    const calle = s.name || s.ref || '';
    const paso = {
      tipo: m.type,
      modificador: m.modifier,
      calle,
      distancia: s.distance || 0, // metros del tramo que arranca en esta maniobra
      inicio: acumulado, // metros recorridos al llegar a esta maniobra
      ubicacion: m.location ? [m.location[1], m.location[0]] : null,
      rumbo: m.bearing_after ?? 0,
    };
    paso.texto = textoPaso(paso, m.exit);
    paso.icono = iconoPaso(paso);
    acumulado += paso.distancia;
    return paso;
  });
}

export function textoPaso({ tipo, modificador, calle }, salida) {
  switch (tipo) {
    case 'depart':
      return `Salí${porCalle(calle)}`;
    case 'arrive':
      return 'Llegaste a destino';
    case 'new name':
      return `Seguí${porCalle(calle)}`;
    case 'continue':
      return modificador && modificador !== 'straight' && modificador !== 'uturn'
        ? `Mantenete ${DIRECCION[modificador]}${porCalle(calle)}`
        : fraseGiro(modificador, calle);
    case 'merge':
      return `Incorporate${haciaCalle(calle)}`;
    case 'on ramp':
      return `Tomá el acceso${haciaCalle(calle)}`;
    case 'off ramp':
      return `Tomá la salida${haciaCalle(calle)}`;
    case 'fork':
      return modificador?.includes('left')
        ? `En la bifurcación, mantenete a la izquierda${haciaCalle(calle)}`
        : `En la bifurcación, mantenete a la derecha${haciaCalle(calle)}`;
    case 'roundabout':
    case 'rotary':
      return salida
        ? `En la rotonda, tomá la ${salida}ª salida${haciaCalle(calle)}`
        : `Entrá en la rotonda${haciaCalle(calle)}`;
    case 'exit roundabout':
    case 'exit rotary':
      return `Salí de la rotonda${porCalle(calle)}`;
    case 'turn':
    case 'end of road':
    case 'roundabout turn':
    default:
      return fraseGiro(modificador, calle);
  }
}

/** Clave de ícono para la maniobra (se mapea a íconos de lucide-react en el componente). */
export function iconoPaso({ tipo, modificador }) {
  if (tipo === 'arrive') return 'llegada';
  if (tipo === 'depart') return 'salida';
  if (tipo === 'roundabout' || tipo === 'rotary' || tipo === 'exit roundabout' || tipo === 'exit rotary') return 'rotonda';
  if (modificador === 'uturn') return 'u';
  if (modificador === 'right' || modificador === 'sharp right') return 'derecha';
  if (modificador === 'left' || modificador === 'sharp left') return 'izquierda';
  if (modificador === 'slight right') return 'leve-derecha';
  if (modificador === 'slight left') return 'leve-izquierda';
  return 'derecho';
}

/** Índice del paso en el que está la grúa según los metros recorridos. */
export function indicePasoActual(pasos, metrosRecorridos) {
  let i = 0;
  while (i + 1 < pasos.length && pasos[i + 1].inicio <= metrosRecorridos) i++;
  return i;
}

/** Calle por la que va la grúa (si el tramo actual no tiene nombre, usa la última con nombre). */
export function calleActual(pasos, indice) {
  for (let i = indice; i >= 0; i--) if (pasos[i].calle) return pasos[i].calle;
  return '';
}

/** Las 2 calles donde más metros recorre la grúa, para el resumen "Vía …". */
export function resumenVia(pasos) {
  const porCalleMap = new Map();
  pasos.forEach((p) => {
    if (p.calle) porCalleMap.set(p.calle, (porCalleMap.get(p.calle) || 0) + p.distancia);
  });
  return [...porCalleMap.entries()]
    .sort((a, b) => b[1] - a[1])
    .slice(0, 2)
    .map(([calle]) => calle);
}

export const formatDistancia = (km) => (km < 1 ? `${Math.round((km * 1000) / 10) * 10} m` : `${km.toFixed(1)} km`);

