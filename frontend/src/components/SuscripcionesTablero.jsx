import React, { useState } from 'react';

function RadialGauge({ label, pct, count, total, accent = '#0d9488' }) {
  const safePct = Math.max(0, Math.min(100, Number.isFinite(pct) ? pct : 0));
  const r = 38;
  const c = 2 * Math.PI * r;
  const arcFraction = 250 / 360; // Arco abierto de 250° como en el tablero de referencia
  const arcLength = c * arcFraction;
  const filledLength = arcLength * (safePct / 100);

  return (
    <div className="flex flex-col items-center text-center px-2 py-1">
      <span className="text-[11px] font-extrabold uppercase tracking-wider text-slate-800 mb-1.5">
        {label}
      </span>
      <div className="relative w-28 h-24 flex items-center justify-center">
        <svg viewBox="0 0 100 92" className="w-full h-full overflow-visible">
          <g transform="rotate(145 50 50)">
            <circle
              cx="50"
              cy="50"
              r={r}
              fill="none"
              stroke="#e2e8f0"
              strokeWidth="10"
              strokeDasharray={`${arcLength} ${c}`}
              strokeLinecap="butt"
            />
            {safePct > 0 && (
              <circle
                cx="50"
                cy="50"
                r={r}
                fill="none"
                stroke={accent}
                strokeWidth="10"
                strokeDasharray={`${filledLength} ${c}`}
                strokeLinecap="butt"
              />
            )}
          </g>
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center pt-1">
          <span className="text-xl font-black text-slate-900 tabular-nums leading-none">
            {safePct}%
          </span>
        </div>
      </div>
      <span className="text-[11px] font-semibold text-slate-500 -mt-1 tabular-nums">
        {count} de {total} cuentas
      </span>
    </div>
  );
}

function StackedActivityChart({ serie, mesActivo }) {
  const [hoverIdx, setHoverIdx] = useState(null);
  const data = Array.isArray(serie) ? serie : [];

  const totals = data.map((d) => (d.presupuestos || 0) + (d.asistencias || 0) + (d.altas || 0));
  const maxVal = Math.max(4, ...totals);
  const step = Math.ceil(maxVal / 2);
  const yMax = step * 2;

  const width = 460;
  const height = 148;
  const padL = 32;
  const padR = 14;
  const padT = 12;
  const padB = 26;
  const plotW = width - padL - padR;
  const plotH = height - padT - padB;
  const colW = data.length > 0 ? plotW / data.length : plotW;
  const barW = Math.min(26, colW * 0.48);

  const yPos = (v) => padT + plotH - (v / yMax) * plotH;

  const trendPoints = data
    .map((d, i) => {
      const cx = padL + colW * i + colW / 2;
      const val = (d.presupuestos || 0) + (d.asistencias || 0) + (d.altas || 0);
      return `${cx},${yPos(val)}`;
    })
    .join(' ');

  return (
    <div className="bg-white border border-slate-200 rounded-xl shadow-sm p-4 space-y-2 relative">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h3 className="text-xs font-extrabold uppercase tracking-wider text-slate-900">
            Actividad y Eventos Mensuales
          </h3>
          <p className="text-[11px] text-slate-500">
            Últimos 6 meses • Corte: {mesActivo}
          </p>
        </div>
        {hoverIdx !== null && data[hoverIdx] && (
          <div className="text-[11px] bg-slate-900 text-white px-2.5 py-1 rounded-md tabular-nums">
            {data[hoverIdx].label}: {data[hoverIdx].presupuestos} pres. · {data[hoverIdx].asistencias} SOS · {data[hoverIdx].altas} altas
          </div>
        )}
      </div>

      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-36">
        {[0, step, yMax].map((tick) => (
          <g key={tick}>
            <line
              x1={padL}
              y1={yPos(tick)}
              x2={width - padR}
              y2={yPos(tick)}
              stroke="#e2e8f0"
              strokeWidth="1"
            />
            <text
              x={padL - 6}
              y={yPos(tick) + 3}
              textAnchor="end"
              fontSize="9"
              fill="#64748b"
            >
              {tick}
            </text>
          </g>
        ))}

        {data.map((d, i) => {
          const x = padL + colW * i + (colW - barW) / 2;
          const pVal = d.presupuestos || 0;
          const aVal = d.asistencias || 0;
          const uVal = d.altas || 0;

          const pH = (pVal / yMax) * plotH;
          const aH = (aVal / yMax) * plotH;
          const uH = (uVal / yMax) * plotH;

          const yP = padT + plotH - pH;
          const yA = yP - aH;
          const yU = yA - uH;

          return (
            <g
              key={d.mes}
              onMouseEnter={() => setHoverIdx(i)}
              onMouseLeave={() => setHoverIdx(null)}
              className="cursor-pointer"
            >
              <rect x={x} y={yP} width={barW} height={pH} fill="#0c2d57" />
              <rect x={x} y={yA} width={barW} height={aH} fill="#0284c7" />
              <rect x={x} y={yU} width={barW} height={uH} fill="#06b6d4" />
              <text
                x={padL + colW * i + colW / 2}
                y={height - 7}
                textAnchor="middle"
                fontSize="9"
                fill="#475569"
                fontWeight={d.mes === mesActivo ? '700' : '500'}
              >
                {d.label}
              </text>
            </g>
          );
        })}

        {data.length > 1 && (
          <polyline
            fill="none"
            stroke="#475569"
            strokeWidth="1.3"
            strokeDasharray="3 3"
            points={trendPoints}
          />
        )}
      </svg>

      <div className="flex flex-wrap items-center justify-center gap-4 text-[10px] font-medium text-slate-600 pt-1">
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3 h-2 bg-[#0c2d57] inline-block" /> Presupuestos
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3 h-2 bg-[#0284c7] inline-block" /> Auxilios SOS
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3 h-2 bg-[#06b6d4] inline-block" /> Nuevas cuentas
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3 border-t border-dashed border-slate-600 inline-block" /> Tendencia total
        </span>
      </div>
    </div>
  );
}

function GrowthLineChart({ serie }) {
  const [hoverIdx, setHoverIdx] = useState(null);
  const data = Array.isArray(serie) ? serie : [];

  const values = data.map((d) => (d.altas || 0) + (d.pagos_aprobados || 0));
  const maxVal = Math.max(4, ...values);
  const step = Math.ceil(maxVal / 2);
  const yMax = step * 2;
  const avg = values.length > 0 ? values.reduce((a, b) => a + b, 0) / values.length : 0;

  const width = 460;
  const height = 136;
  const padL = 32;
  const padR = 14;
  const padT = 12;
  const padB = 26;
  const plotW = width - padL - padR;
  const plotH = height - padT - padB;
  const colW = data.length > 0 ? plotW / data.length : plotW;
  const yPos = (v) => padT + plotH - (v / yMax) * plotH;

  const linePoints = data
    .map((d, i) => {
      const cx = padL + colW * i + colW / 2;
      const val = (d.altas || 0) + (d.pagos_aprobados || 0);
      return `${cx},${yPos(val)}`;
    })
    .join(' ');

  return (
    <div className="bg-white border border-slate-200 rounded-xl shadow-sm p-4 space-y-2">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h3 className="text-xs font-extrabold uppercase tracking-wider text-slate-900">
            Altas de Usuarios y Pagos Aprobados
          </h3>
          <p className="text-[11px] text-slate-500">
            Crecimiento mensual vs promedio del período
          </p>
        </div>
        {hoverIdx !== null && data[hoverIdx] && (
          <div className="text-[11px] bg-slate-900 text-white px-2.5 py-1 rounded-md tabular-nums">
            {data[hoverIdx].label}: {data[hoverIdx].altas} altas · {data[hoverIdx].pagos_aprobados} pagos
          </div>
        )}
      </div>

      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-32">
        {[0, step, yMax].map((tick) => (
          <g key={tick}>
            <line
              x1={padL}
              y1={yPos(tick)}
              x2={width - padR}
              y2={yPos(tick)}
              stroke="#e2e8f0"
              strokeWidth="1"
            />
            <text
              x={padL - 6}
              y={yPos(tick) + 3}
              textAnchor="end"
              fontSize="9"
              fill="#64748b"
            >
              {tick}
            </text>
          </g>
        ))}

        {data.length > 1 && (
          <line
            x1={padL + colW / 2}
            y1={yPos(avg)}
            x2={padL + colW * (data.length - 0.5)}
            y2={yPos(avg)}
            stroke="#475569"
            strokeWidth="1.2"
            strokeDasharray="3 3"
          />
        )}

        {data.length > 1 && (
          <polyline
            fill="none"
            stroke="#84a92c"
            strokeWidth="2.4"
            points={linePoints}
          />
        )}

        {data.map((d, i) => {
          const cx = padL + colW * i + colW / 2;
          const val = (d.altas || 0) + (d.pagos_aprobados || 0);
          return (
            <g
              key={d.mes}
              onMouseEnter={() => setHoverIdx(i)}
              onMouseLeave={() => setHoverIdx(null)}
              className="cursor-pointer"
            >
              <circle
                cx={cx}
                cy={yPos(val)}
                r="4"
                fill="#84a92c"
                stroke="#ffffff"
                strokeWidth="1.5"
              />
              <text
                x={cx}
                y={height - 7}
                textAnchor="middle"
                fontSize="9"
                fill="#475569"
              >
                {d.label}
              </text>
            </g>
          );
        })}
      </svg>

      <div className="flex flex-wrap items-center justify-center gap-4 text-[10px] font-medium text-slate-600 pt-1">
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3 h-0.5 bg-[#84a92c] inline-block" /> Altas + Upgrades reales
        </span>
        <span className="inline-flex items-center gap-1.5">
          <span className="w-3 border-t border-dashed border-slate-600 inline-block" /> Promedio ({avg.toFixed(1)}/mes)
        </span>
      </div>
    </div>
  );
}

export default function SuscripcionesTablero({
  resumen,
  mes,
  planActivoFiltro,
  onSelectPlanFiltro,
}) {
  if (!resumen) return null;

  const porPlan = resumen.por_plan || {};
  const total = Number(resumen.total_usuarios || 0);
  const clases = Array.isArray(resumen.por_clase) ? resumen.por_clase : [];
  const serie = Array.isArray(resumen.serie_mensual) ? resumen.serie_mensual : [];
  const mrrTotal = Number(resumen.mrr_total || 0);

  const countFree = Number(porPlan.propietario_free || 0);
  const countPropPagos =
    Number(porPlan.propietario_basico || 0) +
    Number(porPlan.propietario_premium || 0) +
    Number(porPlan.propietario_full || 0);
  const countPrestadores =
    Number(porPlan.prestador_basico || 0) +
    Number(porPlan.prestador_full || 0);
  const countTop =
    Number(porPlan.propietario_full || 0) +
    Number(porPlan.prestador_full || 0) +
    Number(porPlan.enterprise || 0);

  const pctOf = (n) => (total > 0 ? Math.round((n / total) * 100) : 0);

  const getAccentBar = (publico) => {
    if (publico === 'prestador') return 'bg-[#0284c7]';
    if (publico === 'enterprise') return 'bg-[#0f2c59]';
    return 'bg-[#06b6d4]';
  };

  return (
    <div className="space-y-4">
      {/* Título estilo tablero */}
      <div className="text-center space-y-0.5 pb-1">
        <h3 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight">
          Tablero de Suscripciones por Clase
        </h3>
        <p className="text-xs text-slate-500">
          Distribución real de planes activos, actividad mensual y desglose por categoría ({mes})
        </p>
      </div>

      {/* Fila superior: 4 Gauges estilo tablero */}
      <div className="bg-white border border-slate-200 rounded-xl shadow-sm p-4">
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4 divide-y md:divide-y-0 md:divide-x divide-slate-100">
          <RadialGauge
            label="Propietarios Free"
            pct={pctOf(countFree)}
            count={countFree}
            total={total}
            accent="#0d9488"
          />
          <RadialGauge
            label="Propietarios Pagos"
            pct={pctOf(countPropPagos)}
            count={countPropPagos}
            total={total}
            accent="#0891b2"
          />
          <RadialGauge
            label="Prestadores B2B"
            pct={pctOf(countPrestadores)}
            count={countPrestadores}
            total={total}
            accent="#0284c7"
          />
          <RadialGauge
            label="Planes Full / Ent."
            pct={pctOf(countTop)}
            count={countTop}
            total={total}
            accent="#0f766e"
          />
        </div>
      </div>

      {/* Sección inferior: 2 Gráficos (izq) + Desglose por Clase estilo Income Statement (der) */}
      <div className="grid grid-cols-1 lg:grid-cols-12 gap-4 items-stretch">
        <div className="lg:col-span-7 flex flex-col gap-4 justify-between">
          <StackedActivityChart serie={serie} mesActivo={mes} />
          <GrowthLineChart serie={serie} />
        </div>

        <div className="lg:col-span-5 bg-white border border-slate-200 rounded-xl shadow-sm p-4 flex flex-col justify-between">
          <div>
            <div className="flex items-center justify-between gap-2 pb-2.5">
              <div>
                <h3 className="text-xs font-extrabold uppercase tracking-wider text-slate-900">
                  Suscripciones por Clase
                </h3>
                <p className="text-[11px] text-slate-500">
                  Clic en una clase para filtrar el detalle
                </p>
              </div>
              {planActivoFiltro && (
                <button
                  type="button"
                  onClick={() => onSelectPlanFiltro('')}
                  className="text-[11px] font-semibold text-blue-600 hover:underline"
                >
                  Ver todas
                </button>
              )}
            </div>

            <div className="space-y-1">
              {clases.map((c, idx) => {
                const isSelected = planActivoFiltro === c.codigo;
                const isMajor = c.codigo.endsWith('_full') || c.codigo === 'enterprise';
                return (
                  <button
                    key={c.codigo}
                    type="button"
                    onClick={() => onSelectPlanFiltro(isSelected ? '' : c.codigo)}
                    className={`w-full flex items-center justify-between px-2.5 py-2 rounded text-xs transition-colors text-left ${
                      isSelected
                        ? 'bg-cyan-50 ring-1 ring-cyan-500'
                        : idx % 2 === 0
                        ? 'bg-slate-100/80 hover:bg-slate-200/70'
                        : 'bg-white hover:bg-slate-100/70'
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <span className={`w-1.5 h-5 rounded-[2px] flex-shrink-0 ${getAccentBar(c.publico)}`} />
                      <span className={`truncate ${isMajor ? 'font-extrabold text-slate-950 uppercase text-[11px]' : 'font-medium text-slate-700'}`}>
                        {c.etiqueta}
                      </span>
                    </div>
                    <div className="flex items-center gap-2.5 flex-shrink-0 tabular-nums">
                      <span className="text-[11px] text-slate-500">{c.porcentaje}%</span>
                      <span className="font-bold text-slate-900 min-w-[68px] text-right">
                        {c.cantidad} {c.cantidad === 1 ? 'cuenta' : 'cuentas'}
                      </span>
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="mt-3 pt-2 border-t border-slate-200 space-y-1">
            <div className="flex items-center justify-between px-2.5 py-1.5 bg-slate-100/80 rounded text-xs">
              <div className="flex items-center gap-2.5">
                <span className="w-1.5 h-5 rounded-[2px] bg-slate-700" />
                <span className="font-extrabold uppercase text-[11px] text-slate-900">
                  Total Cuentas Activas
                </span>
              </div>
              <span className="font-black text-slate-950 tabular-nums">
                {total} {total === 1 ? 'cuenta' : 'cuentas'}
              </span>
            </div>
            <div className="flex items-center justify-between px-2.5 py-1.5 rounded text-xs">
              <div className="flex items-center gap-2.5">
                <span className="w-1.5 h-5 rounded-[2px] bg-[#0d9488]" />
                <span className="font-extrabold uppercase text-[11px] text-slate-900">
                  Facturación Mensual Est.
                </span>
              </div>
              <span className="font-black text-teal-700 tabular-nums">
                ${mrrTotal.toLocaleString('es-AR')} ARS
              </span>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
