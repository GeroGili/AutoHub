import React, { useState, useEffect } from 'react';
import {
  Crown, CheckCircle2, AlertCircle, CreditCard, Pencil, X, Sparkles, ArrowRight, History
} from 'lucide-react';
import { api } from '../api';

function formatPrecio(plan) {
  const monto = Number(plan?.precio_mensual || 0);
  if (plan?.codigo === 'propietario_free') {
    return { valor: '$0', sub: 'Gratis / Por Mes', esGratis: true };
  }
  if (monto <= 0) {
    return { valor: 'A definir', sub: 'Importe pendiente', esGratis: false };
  }
  return {
    valor: `$${monto.toLocaleString('es-AR', { maximumFractionDigits: 0 })}`,
    sub: 'Por Mes',
    esGratis: false,
  };
}

function getPlanFeatures(plan) {
  if (!plan) return [];
  if (plan.publico === 'propietario') {
    const vehiculosTxt = plan.limite_vehiculos === null
      ? 'Vehículos ilimitados'
      : plan.limite_vehiculos === 1
      ? '1 Vehículo'
      : `Hasta ${plan.limite_vehiculos} vehículos`;
    const eventosTxt = plan.limite_eventos_mes === null
      ? 'Eventos mensuales ilimitados'
      : `Hasta ${plan.limite_eventos_mes} eventos / mes`;
    const extraTxt = plan.codigo === 'propietario_free'
      ? 'Alertas básicas de service'
      : plan.codigo === 'propietario_full'
      ? 'Uso sin límites mensuales'
      : 'Presupuestos y auxilio SOS';
    return [vehiculosTxt, eventosTxt, 'Historial vehicular completo', extraTxt];
  }
  if (plan.publico === 'prestador') {
    const servTxt = plan.limite_servicios === null
      ? 'Servicios ilimitados'
      : `Hasta ${plan.limite_servicios} servicios`;
    return [
      servTxt,
      'Perfil, ubicación y solicitudes',
      plan.incluye_estadisticas ? 'Estadísticas y métricas' : 'Panel operativo estándar',
      plan.incluye_sucursales ? 'Múltiples sucursales' : '1 sede / taller',
    ];
  }
  return [
    'Flotas, vehículos y usuarios ilimitados',
    'Panel de control y reportes',
    'Múltiples sucursales',
    plan.incluye_integraciones ? 'Integración con sistemas externos' : 'Soporte corporativo',
  ];
}

export default function PlanesView({ currentUser, onUserUpdated, mpReturnNotice = null, onClearMpNotice }) {
  const esSuperAdmin = currentUser?.rol === 'super_admin';
  const esPropietario = currentUser?.rol === 'propietario';

  const [planes, setPlanes] = useState([]);
  const [consumo, setConsumo] = useState(null);
  const [pagos, setPagos] = useState([]);
  const [mpConfigured, setMpConfigured] = useState(false);
  const [segmento, setSegmento] = useState('propietario');
  const [usuarios, setUsuarios] = useState([]);
  const [targetUserId, setTargetUserId] = useState('');
  const [loading, setLoading] = useState(true);
  const [procesandoPlanId, setProcesandoPlanId] = useState(null);

  // Confirmación / Checkout propietario
  const [planSeleccionado, setPlanSeleccionado] = useState(null);
  const [editandoPlan, setEditandoPlan] = useState(null);
  const [nuevoPrecio, setNuevoPrecio] = useState('');
  const [nuevaDescripcion, setNuevaDescripcion] = useState('');
  const [guardandoPrecio, setGuardandoPrecio] = useState(false);

  const [feedback, setFeedback] = useState(null);

  useEffect(() => {
    if (mpReturnNotice) {
      setFeedback(mpReturnNotice);
    }
  }, [mpReturnNotice]);

  useEffect(() => {
    loadData();
  }, [currentUser?.id, currentUser?.suscripcion_id]);

  const loadData = async () => {
    if (!currentUser?.id) return;
    try {
      setLoading(true);
      const promises = [
        api.getSuscripciones(currentUser.id),
        esPropietario ? api.getConsumoUsuario(currentUser.id).catch(() => null) : Promise.resolve(null),
        api.getHistorialPagos(esPropietario ? currentUser.id : null, esSuperAdmin ? currentUser.id : null).catch(() => null),
        esSuperAdmin ? api.getUsers().catch(() => []) : Promise.resolve([]),
      ];
      const [planesData, consumoData, historialData, usersData] = await Promise.all(promises);
      setPlanes(Array.isArray(planesData) ? planesData.filter((p) => !p.solo_super_admin) : []);
      if (consumoData && !consumoData.error) setConsumo(consumoData);
      if (historialData && !historialData.error) {
        setMpConfigured(Boolean(historialData.mp_configured));
        setPagos(Array.isArray(historialData.pagos) ? historialData.pagos : []);
        if (historialData.db_warning) {
          setFeedback({ tipo: 'error', mensaje: historialData.db_warning });
        }
      }
      if (Array.isArray(usersData)) {
        setUsuarios(usersData.filter((u) => u.rol !== 'super_admin'));
      }
    } catch (err) {
      console.error('Error cargando planes:', err);
    } finally {
      setLoading(false);
    }
  };

  const planesVisibles = planes.filter((p) =>
    esSuperAdmin ? p.publico === segmento : p.publico === 'propietario'
  );

  const gridClass = planesVisibles.length >= 4
    ? 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-4'
    : planesVisibles.length === 2
    ? 'grid-cols-1 md:grid-cols-2 max-w-3xl mx-auto'
    : planesVisibles.length === 1
    ? 'grid-cols-1 max-w-sm mx-auto'
    : 'grid-cols-1 md:grid-cols-3';

  const planActualCodigo = consumo?.plan?.codigo || currentUser?.suscripcion?.codigo;

  const handlePropietarioConfirmar = async (usarDemo = false) => {
    if (!planSeleccionado || !currentUser?.id) return;
    setFeedback(null);
    if (onClearMpNotice) onClearMpNotice();

    const esFree = planSeleccionado.codigo === 'propietario_free' && Number(planSeleccionado.precio_mensual || 0) === 0;
    const precio = Number(planSeleccionado.precio_mensual || 0);

    try {
      setProcesandoPlanId(planSeleccionado.id);

      if (esFree || usarDemo) {
        const res = await api.upgradePlanPropietario(currentUser.id, {
          suscripcion_id: planSeleccionado.id,
          simular_demo: usarDemo,
        });
        if (res?.error) {
          setFeedback({ tipo: 'error', mensaje: res.error });
          return;
        }
        if (res?.user && onUserUpdated) onUserUpdated(res.user);
        setPlanSeleccionado(null);
        setFeedback({
          tipo: 'success',
          mensaje: res.message || `Tu cuenta pasó al Plan ${planSeleccionado.nombre}.`,
        });
        await loadData();
        return;
      }

      if (precio <= 0) {
        setFeedback({
          tipo: 'error',
          mensaje: `El Plan ${planSeleccionado.nombre} aún no tiene precio configurado para Checkout Pro.`,
        });
        return;
      }

      const res = await api.crearOrdenMercadoPago({
        usuario_id: currentUser.id,
        suscripcion_id: planSeleccionado.id,
        origin_url: window.location.origin,
      });

      if (res?.error) {
        setFeedback({ tipo: 'error', mensaje: res.error });
        return;
      }

      if (res?.checkout_url) {
        window.location.href = res.checkout_url;
      } else {
        setFeedback({ tipo: 'error', mensaje: 'Mercado Pago no devolvió una URL de pago válida.' });
      }
    } catch (err) {
      console.error(err);
      setFeedback({ tipo: 'error', mensaje: 'No se pudo procesar el cambio de plan.' });
    } finally {
      setProcesandoPlanId(null);
    }
  };

  const handleOpenEditarPrecio = (plan) => {
    setEditandoPlan(plan);
    setNuevoPrecio(String(Number(plan.precio_mensual || 0)));
    setNuevaDescripcion(plan.descripcion || '');
  };

  const handleGuardarPrecio = async (e) => {
    e.preventDefault();
    if (!editandoPlan || !currentUser?.id) return;
    try {
      setGuardandoPrecio(true);
      const res = await api.updateSuscripcionPlan(editandoPlan.id, {
        admin_user_id: currentUser.id,
        precio_mensual: parseFloat(nuevoPrecio || 0),
        descripcion: nuevaDescripcion,
      });
      if (res?.error) {
        setFeedback({ tipo: 'error', mensaje: res.error });
        return;
      }
      setEditandoPlan(null);
      setFeedback({ tipo: 'success', mensaje: res.message || 'Precio actualizado correctamente.' });
      await loadData();
    } catch (err) {
      console.error(err);
      setFeedback({ tipo: 'error', mensaje: 'Error al guardar el precio.' });
    } finally {
      setGuardandoPrecio(false);
    }
  };

  const handleSuperAdminAsignar = async (plan) => {
    if (!targetUserId || !currentUser?.id) return;
    try {
      setProcesandoPlanId(plan.id);
      const res = await api.updateUserSuscripcion(targetUserId, {
        admin_user_id: currentUser.id,
        suscripcion_id: plan.id,
      });
      if (res?.error) {
        setFeedback({ tipo: 'error', mensaje: res.error });
        return;
      }
      setFeedback({ tipo: 'success', mensaje: res.message || 'Suscripción asignada al usuario.' });
      await loadData();
    } catch (err) {
      console.error(err);
      setFeedback({ tipo: 'error', mensaje: 'No se pudo asignar el plan.' });
    } finally {
      setProcesandoPlanId(null);
    }
  };

  const usuariosCompatibles = usuarios.filter((u) => {
    if (segmento === 'propietario') return u.rol === 'propietario';
    if (segmento === 'prestador') return u.rol !== 'propietario';
    return true;
  });

  if (!esPropietario && !esSuperAdmin) {
    return (
      <div className="bg-white border border-slate-200 rounded-2xl p-8 text-center text-sm text-slate-600">
        Esta sección está disponible únicamente para propietarios y administradores generales.
      </div>
    );
  }

  return (
    <div className="space-y-10 pb-14">

      {/* Encabezado centrado estilo captura */}
      <div className="text-center max-w-2xl mx-auto pt-4 space-y-3">
        <h1 className="text-3xl sm:text-4xl font-black text-slate-950 tracking-tight">
          Planes AutoHub
        </h1>
        <p className="text-sm text-slate-600 leading-relaxed">
          {esSuperAdmin
            ? 'Visualizá los planes disponibles por categoría, configurá los precios mensuales y asigná upgrades directos a cualquier usuario.'
            : 'Elegí el plan que mejor se adapta a tus vehículos y eventos mensuales. Actualizá tu suscripción al instante con Mercado Pago.'}
        </p>

        {esPropietario && consumo?.plan && (
          <div className="inline-flex flex-wrap items-center justify-center gap-2 bg-white border border-slate-200 rounded-full px-4 py-1.5 text-xs text-slate-700 shadow-sm mt-2">
            <Crown className="w-3.5 h-3.5 text-amber-500" />
            <span>
              Plan vigente: <strong className="text-slate-950">{consumo.plan.nombre}</strong>
            </span>
            <span className="text-slate-300">•</span>
            <span className="tabular-nums">
              Vehículos: <strong>{consumo.vehiculos_actuales}</strong> / {consumo.plan.limite_vehiculos ?? 'Ilim.'}
            </span>
            <span className="text-slate-300">•</span>
            <span className="tabular-nums">
              Eventos del mes: <strong>{consumo.eventos_mes}</strong> / {consumo.plan.limite_eventos_mes ?? 'Ilim.'}
            </span>
          </div>
        )}
      </div>

      {/* Controles exclusivos SuperAdmin */}
      {esSuperAdmin && (
        <div className="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div className="flex flex-wrap items-center gap-1.5">
            {[
              { id: 'propietario', label: 'Propietarios' },
              { id: 'prestador', label: 'Prestadores (B2B)' },
              { id: 'enterprise', label: 'Enterprise' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => { setSegmento(tab.id); setTargetUserId(''); }}
                className={`px-3.5 py-2 rounded-xl text-xs font-bold transition-colors ${
                  segmento === tab.id
                    ? 'bg-slate-900 text-white'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <span className={`text-[11px] font-semibold px-2.5 py-1 rounded-lg border ${
              mpConfigured
                ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                : 'bg-amber-50 text-amber-800 border-amber-200'
            }`}>
              {mpConfigured ? 'Mercado Pago Orders conectado' : 'MP_ACCESS_TOKEN pendiente en Vercel'}
            </span>
            <select
              value={targetUserId}
              onChange={(e) => setTargetUserId(e.target.value)}
              className="px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium text-slate-800"
              aria-label="Seleccionar usuario para asignar plan"
            >
              <option value="">Elegir usuario para asignar plan...</option>
              {usuariosCompatibles.map((u) => (
                <option key={u.id} value={u.id}>
                  {u.nombre_completo} (@{u.username})
                </option>
              ))}
            </select>
          </div>
        </div>
      )}

      {/* Avisos */}
      {feedback && (
        <div className={`max-w-3xl mx-auto p-4 rounded-xl border text-xs font-semibold flex items-center justify-between gap-3 ${
          feedback.tipo === 'error'
            ? 'bg-red-50 border-red-200 text-red-700'
            : feedback.tipo === 'info'
            ? 'bg-amber-50 border-amber-200 text-amber-900'
            : 'bg-emerald-50 border-emerald-200 text-emerald-800'
        }`}>
          <div className="flex items-center gap-2">
            {feedback.tipo === 'error' ? <AlertCircle className="w-4 h-4 flex-shrink-0" /> : <CheckCircle2 className="w-4 h-4 flex-shrink-0" />}
            <span>{feedback.mensaje}</span>
          </div>
          <button
            type="button"
            onClick={() => { setFeedback(null); if (onClearMpNotice) onClearMpNotice(); }}
            className="p-1 hover:opacity-75"
            aria-label="Cerrar aviso"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      {/* Grilla de tarjetas estilo foto de referencia */}
      {loading ? (
        <div className="text-center py-12 text-sm text-slate-500">Cargando planes...</div>
      ) : (
        <div className={`grid gap-5 items-stretch ${gridClass}`}>
          {planesVisibles.map((plan) => {
            const esDestacado = plan.codigo === 'propietario_premium' || plan.codigo === 'prestador_full' || plan.codigo === 'enterprise';
            const esActual = esPropietario && planActualCodigo === plan.codigo;
            const precioInfo = formatPrecio(plan);
            const features = getPlanFeatures(plan);

            return (
              <div
                key={plan.id}
                className={`px-6 py-9 text-center flex flex-col justify-between transition-transform duration-150 ${
                  esDestacado
                    ? 'bg-[#1ec5db] text-slate-950 shadow-lg'
                    : 'bg-[#e5e5e5] text-slate-950'
                } ${esActual ? 'ring-2 ring-slate-950 ring-offset-2' : ''}`}
              >
                <div>
                  <div className="flex items-center justify-center gap-1.5">
                    <h2 className="text-xs font-extrabold tracking-[0.18em] uppercase">
                      {plan.nombre}
                    </h2>
                    {esActual && (
                      <span className="text-[10px] font-bold bg-slate-950 text-white px-2 py-0.5 uppercase tracking-wider">
                        Actual
                      </span>
                    )}
                  </div>

                  <div className="mt-4">
                    <div className={`font-normal tracking-tight leading-none ${
                      precioInfo.valor === 'A definir' ? 'text-3xl sm:text-4xl py-1.5' : 'text-4xl sm:text-5xl'
                    }`}>
                      {precioInfo.valor}
                    </div>
                    <div className={`text-xs mt-2 font-medium ${
                      esDestacado ? 'text-slate-900/80' : 'text-slate-600'
                    }`}>
                      {precioInfo.sub}
                    </div>
                  </div>

                  <hr className={`my-6 border-t ${
                    esDestacado ? 'border-slate-950/30' : 'border-slate-400/50'
                  }`} />

                  <ul className="space-y-3 text-xs sm:text-sm font-normal">
                    {features.map((feat, idx) => (
                      <li key={idx} className="leading-snug">
                        {feat}
                      </li>
                    ))}
                  </ul>
                </div>

                <div className="mt-8 space-y-2">
                  {esPropietario && (
                    <button
                      type="button"
                      disabled={esActual || procesandoPlanId === plan.id}
                      onClick={() => setPlanSeleccionado(plan)}
                      className={`w-full max-w-[190px] mx-auto py-3 px-5 text-[11px] font-bold tracking-[0.14em] uppercase transition-colors ${
                        esActual
                          ? 'bg-slate-700/70 text-white/80 cursor-default'
                          : 'bg-slate-950 hover:bg-slate-800 text-white cursor-pointer'
                      }`}
                    >
                      {esActual
                        ? 'Plan Actual'
                        : plan.codigo === 'propietario_free'
                        ? 'Cambiar a Free'
                        : 'Mejorar Plan'}
                    </button>
                  )}

                  {esSuperAdmin && (
                    <div className="flex flex-col items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleOpenEditarPrecio(plan)}
                        className="w-full max-w-[200px] py-2.5 px-4 bg-slate-950 hover:bg-slate-800 text-white text-[11px] font-bold tracking-[0.12em] uppercase inline-flex items-center justify-center gap-1.5 transition-colors"
                      >
                        <Pencil className="w-3.5 h-3.5" /> Editar precio
                      </button>
                      {targetUserId && (
                        <button
                          type="button"
                          disabled={procesandoPlanId === plan.id}
                          onClick={() => handleSuperAdminAsignar(plan)}
                          className="w-full max-w-[200px] py-2 px-4 bg-white/90 hover:bg-white text-slate-950 border border-slate-950/20 text-[11px] font-bold tracking-wider uppercase transition-colors"
                        >
                          {procesandoPlanId === plan.id ? 'Asignando...' : 'Asignar al usuario'}
                        </button>
                      )}
                    </div>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Historial breve de pagos / upgrades */}
      {pagos.length > 0 && (
        <div className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-3">
          <div className="flex items-center gap-2 text-sm font-bold text-slate-900">
            <History className="w-4 h-4 text-blue-600" />
            <span>{esSuperAdmin ? 'Últimos movimientos de pagos y upgrades' : 'Mis pagos y cambios de plan'}</span>
          </div>
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 uppercase">
                <tr>
                  {esSuperAdmin && <th className="p-2.5">Usuario</th>}
                  <th className="p-2.5">Plan</th>
                  <th className="p-2.5">Monto</th>
                  <th className="p-2.5">Estado</th>
                  <th className="p-2.5">Referencia MP Order</th>
                  <th className="p-2.5">Fecha</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {pagos.slice(0, 10).map((p) => (
                  <tr key={p.id}>
                    {esSuperAdmin && <td className="p-2.5 font-medium text-slate-800">{p.usuario_nombre || `#${p.usuario_id}`}</td>}
                    <td className="p-2.5 font-semibold text-slate-900">{p.plan_nombre || p.plan_codigo}</td>
                    <td className="p-2.5 tabular-nums">${Number(p.monto || 0).toLocaleString('es-AR')} {p.moneda}</td>
                    <td className="p-2.5">
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold uppercase ${
                        p.estado === 'aprobado'
                          ? 'bg-emerald-100 text-emerald-800'
                          : p.estado === 'pendiente' || p.estado === 'en_proceso'
                          ? 'bg-amber-100 text-amber-800'
                          : 'bg-red-100 text-red-700'
                      }`}>
                        {p.estado}{p.es_simulacion ? ' (Demo)' : ''}
                      </span>
                    </td>
                    <td className="p-2.5 font-mono text-[11px] text-slate-500">{p.mp_order_id || '—'}</td>
                    <td className="p-2.5 text-slate-500 tabular-nums">{p.fecha_creacion}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Modal Confirmar Upgrade / Mercado Pago (Propietario) */}
      {planSeleccionado && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4">
          <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-md w-full overflow-hidden">
            <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <div className="flex items-center gap-2.5">
                <Crown className="w-5 h-5 text-amber-500" />
                <h3 className="text-base font-bold text-slate-900">
                  Cambiar a Plan {planSeleccionado.nombre}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setPlanSeleccionado(null)}
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="p-6 space-y-4 text-sm">
              <div className="bg-slate-50 border border-slate-200 rounded-xl p-4 space-y-2 text-xs">
                <div className="flex justify-between">
                  <span className="text-slate-500">Plan actual:</span>
                  <strong className="text-slate-900">{consumo?.plan?.nombre || 'Actual'}</strong>
                </div>
                <div className="flex justify-between">
                  <span className="text-slate-500">Nuevo plan:</span>
                  <strong className="text-blue-700">{planSeleccionado.nombre}</strong>
                </div>
                <div className="flex justify-between pt-2 border-t border-slate-200">
                  <span className="text-slate-500">Importe mensual:</span>
                  <strong className="text-slate-950 text-sm">
                    {formatPrecio(planSeleccionado).valor}
                  </strong>
                </div>
              </div>

              <ul className="space-y-1.5 text-xs text-slate-700">
                {getPlanFeatures(planSeleccionado).map((f, i) => (
                  <li key={i} className="flex items-center gap-2">
                    <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 flex-shrink-0" />
                    <span>{f}</span>
                  </li>
                ))}
              </ul>

              {planSeleccionado.codigo !== 'propietario_free' &&
                (!mpConfigured || Number(planSeleccionado.precio_mensual || 0) <= 0) && (
                <div className="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-900">
                  {Number(planSeleccionado.precio_mensual || 0) <= 0
                    ? 'Este plan todavía figura con precio "A definir". Podés activarlo en Modo Demo para probar los nuevos cupos, o esperar a que se cargue el precio y Mercado Pago.'
                    : 'Falta configurar MP_ACCESS_TOKEN en Vercel para abrir el Checkout Pro de Mercado Pago. Podés probar el cambio en Modo Demo mientras tanto.'}
                </div>
              )}

              <div className="flex flex-col gap-2 pt-2">
                {planSeleccionado.codigo === 'propietario_free' ? (
                  <button
                    type="button"
                    disabled={procesandoPlanId === planSeleccionado.id}
                    onClick={() => handlePropietarioConfirmar(false)}
                    className="w-full py-3 bg-slate-950 hover:bg-slate-800 text-white rounded-xl text-xs font-bold uppercase tracking-wider flex items-center justify-center gap-2"
                  >
                    {procesandoPlanId === planSeleccionado.id ? 'Aplicando...' : 'Confirmar cambio a Plan Free'}
                  </button>
                ) : (
                  <>
                    {mpConfigured && Number(planSeleccionado.precio_mensual || 0) > 0 && (
                      <button
                        type="button"
                        disabled={procesandoPlanId === planSeleccionado.id}
                        onClick={() => handlePropietarioConfirmar(false)}
                        className="w-full py-3 bg-[#009ee3] hover:bg-[#0089c7] text-white rounded-xl text-xs font-bold uppercase tracking-wider flex items-center justify-center gap-2 shadow-sm"
                      >
                        <CreditCard className="w-4 h-4" />
                        {procesandoPlanId === planSeleccionado.id ? 'Conectando con Mercado Pago...' : 'Pagar con Mercado Pago'}
                        <ArrowRight className="w-3.5 h-3.5" />
                      </button>
                    )}

                    {(!mpConfigured || Number(planSeleccionado.precio_mensual || 0) <= 0) && (
                      <button
                        type="button"
                        disabled={procesandoPlanId === planSeleccionado.id}
                        onClick={() => handlePropietarioConfirmar(true)}
                        className="w-full py-3 bg-slate-950 hover:bg-slate-800 text-white rounded-xl text-xs font-bold uppercase tracking-wider flex items-center justify-center gap-2"
                      >
                        <Sparkles className="w-4 h-4 text-cyan-400" />
                        {procesandoPlanId === planSeleccionado.id ? 'Activando...' : 'Activar Plan en Modo Demo'}
                      </button>
                    )}
                  </>
                )}

                <button
                  type="button"
                  onClick={() => setPlanSeleccionado(null)}
                  className="w-full py-2.5 border border-slate-200 hover:bg-slate-50 text-slate-700 rounded-xl text-xs font-semibold"
                >
                  Cancelar
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Modal Editar Precio (SuperAdmin) */}
      {editandoPlan && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4">
          <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-md w-full overflow-hidden">
            <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
              <h3 className="text-base font-bold text-slate-900">
                Editar precio — {editandoPlan.nombre}
              </h3>
              <button
                type="button"
                onClick={() => setEditandoPlan(null)}
                className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <form onSubmit={handleGuardarPrecio} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">
                  Precio mensual (ARS)
                </label>
                <input
                  type="number"
                  min="0"
                  step="0.01"
                  value={nuevoPrecio}
                  onChange={(e) => setNuevoPrecio(e.target.value)}
                  className="w-full px-3.5 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold tabular-nums"
                  required
                />
                <p className="text-[11px] text-slate-500 mt-1">
                  Dejá `0` para mostrar "A definir". Para cobrar con Mercado Pago debe ser mayor a `0`.
                </p>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 mb-1">
                  Descripción del plan
                </label>
                <textarea
                  rows={3}
                  value={nuevaDescripcion}
                  onChange={(e) => setNuevaDescripcion(e.target.value)}
                  className="w-full px-3.5 py-2.5 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                />
              </div>

              <div className="flex justify-end gap-2 pt-2">
                <button
                  type="button"
                  onClick={() => setEditandoPlan(null)}
                  className="px-4 py-2 border border-slate-200 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={guardandoPrecio}
                  className="px-5 py-2 bg-slate-950 hover:bg-slate-800 text-white rounded-xl text-xs font-bold"
                >
                  {guardandoPrecio ? 'Guardando...' : 'Guardar cambios'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
