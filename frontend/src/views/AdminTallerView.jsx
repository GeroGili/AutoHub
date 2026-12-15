import React, { useState, useEffect } from 'react';
import { 
  Building2, Wrench, Package, FileText, CheckCircle2, Clock, 
  AlertTriangle, Plus, Search, DollarSign, UserCheck, ChevronRight, Eye, EyeOff, ShieldAlert, Users, Mail, Phone, Lock, Pencil
} from 'lucide-react';
import { api } from '../api';
import HistorialModal from '../components/HistorialModal';

const ESTADOS_ORDEN = [
  'Ingresado', 'En Diagnostico', 'En Reparacion', 'Esperando Repuestos', 'Finalizado', 'Entregado'
];

export default function AdminTallerView({ currentUser }) {
  const [activeTab, setActiveTab] = useState('ordenes'); // 'ordenes', 'presupuestos', 'inventario', 'vehiculos'
  const [ordenes, setOrdenes] = useState([]);
  const [presupuestos, setPresupuestos] = useState([]);
  const [inventario, setInventario] = useState([]);
  const [vehiculos, setVehiculos] = useState([]);
  const [mecanicos, setMecanicos] = useState([]);
  const [loading, setLoading] = useState(true);

  // Modals / forms
  const [selectedHistorialId, setSelectedHistorialId] = useState(null);
  const [showNewOrdenModal, setShowNewOrdenModal] = useState(false);
  const [showNewRepuestoModal, setShowNewRepuestoModal] = useState(false);
  const [showNewMecanicoModal, setShowNewMecanicoModal] = useState(false);

  // Form New Mecanico
  const [mecNombre, setMecNombre] = useState('');
  const [mecUsername, setMecUsername] = useState('');
  const [mecEmail, setMecEmail] = useState('');
  const [mecTelefono, setMecTelefono] = useState('');
  const [mecPassword, setMecPassword] = useState('autohub123');
  const [showMecPass, setShowMecPass] = useState(false);
  const [mecError, setMecError] = useState('');
  const [mecLoading, setMecLoading] = useState(false);
  const [mecExito, setMecExito] = useState('');

  // Form New Orden
  const [newOrdenVehiculoId, setNewOrdenVehiculoId] = useState('');
  const [newOrdenMecanicoId, setNewOrdenMecanicoId] = useState('');
  const [newOrdenProblema, setNewOrdenProblema] = useState('');
  const [newOrdenDiagnostico, setNewOrdenDiagnostico] = useState('');
  const [newOrdenFechaEst, setNewOrdenFechaEst] = useState('');

  // Form New Repuesto
  const [repCodigo, setRepCodigo] = useState('');
  const [repNombre, setRepNombre] = useState('');
  const [repCategoria, setRepCategoria] = useState('Mantenimiento');
  const [repStock, setRepStock] = useState(10);
  const [repStockMin, setRepStockMin] = useState(4);
  const [repPrecio, setRepPrecio] = useState(25000);
  const [repUbicacion, setRepUbicacion] = useState('Estante B1');
  const [repError, setRepError] = useState('');
  const [repLoading, setRepLoading] = useState(false);
  const [repExito, setRepExito] = useState('');

  // Modal Editar Orden de Trabajo
  const [editingOrden, setEditingOrden] = useState(null);
  const [editOrdenForm, setEditOrdenForm] = useState({
    estado: 'Ingresado',
    mecanico_id: '',
    descripcion_problema: '',
    diagnostico: '',
    repuestos_usados: '',
    costo_mano_obra: '0',
    costo_repuestos: '0',
    fecha_estimada: '',
  });
  const [editOrdenError, setEditOrdenError] = useState('');
  const [editOrdenLoading, setEditOrdenLoading] = useState(false);
  const [ordenExito, setOrdenExito] = useState('');

  // Quotation editing
  const [quotingPresupuestoId, setQuotingPresupuestoId] = useState(null);
  const [quoteMonto, setQuoteMonto] = useState('');
  const [quoteDetalle, setQuoteDetalle] = useState('');
  const [tallerActual, setTallerActual] = useState(null);

  const tallerId = currentUser?.taller_id || 1;

  useEffect(() => {
    loadData();
  }, [currentUser]);

  const loadData = async () => {
    try {
      setLoading(true);
      const [oData, pData, iData, vData, uData, tData] = await Promise.all([
        api.getOrdenes(tallerId),
        api.getPresupuestos(tallerId),
        api.getInventario(tallerId),
        api.getVehiculos(),
        api.getUsers('mecanico', tallerId),
        api.getTalleres()
      ]);
      setOrdenes(oData);
      setPresupuestos(pData);
      setInventario(iData);
      setVehiculos(vData);
      setMecanicos(uData);
      if (Array.isArray(tData)) {
        const encontrado = tData.find((t) => t.id === tallerId) || tData[0] || null;
        setTallerActual(encontrado);
      }
    } catch (err) {
      console.error(err);
    } finally {
      setLoading(false);
    }
  };

  const handleCreateOrden = async (e) => {
    e.preventDefault();
    if (!newOrdenVehiculoId) return;

    try {
      await api.addOrden({
        taller_id: tallerId,
        vehiculo_id: parseInt(newOrdenVehiculoId),
        mecanico_id: newOrdenMecanicoId ? parseInt(newOrdenMecanicoId) : null,
        descripcion_problema: newOrdenProblema,
        diagnostico: newOrdenDiagnostico,
        fecha_estimada: newOrdenFechaEst || 'Próximas 48hs'
      });
      setShowNewOrdenModal(false);
      setNewOrdenProblema('');
      setNewOrdenDiagnostico('');
      loadData();
    } catch (err) {
      console.error(err);
      alert('Error creando orden de trabajo.');
    }
  };

  const handleUpdateOrdenEstado = async (id, estado) => {
    try {
      await api.updateOrden(id, { estado });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const openEditOrdenModal = (orden) => {
    setEditOrdenError('');
    setOrdenExito('');
    setEditingOrden(orden);
    setEditOrdenForm({
      estado: orden.estado || 'Ingresado',
      mecanico_id: orden.mecanico_id ? String(orden.mecanico_id) : '',
      descripcion_problema: orden.descripcion_problema || '',
      diagnostico: orden.diagnostico || '',
      repuestos_usados: orden.repuestos_usados || '',
      costo_mano_obra: String(orden.costo_mano_obra ?? 0),
      costo_repuestos: String(orden.costo_repuestos ?? 0),
      fecha_estimada: orden.fecha_estimada || '',
    });
  };

  const handleSaveEditOrden = async (e) => {
    e.preventDefault();
    if (!editingOrden) return;
    setEditOrdenError('');
    try {
      setEditOrdenLoading(true);
      const res = await api.updateOrden(editingOrden.id, {
        estado: editOrdenForm.estado,
        mecanico_id: editOrdenForm.mecanico_id ? parseInt(editOrdenForm.mecanico_id, 10) : null,
        descripcion_problema: editOrdenForm.descripcion_problema,
        diagnostico: editOrdenForm.diagnostico,
        repuestos_usados: editOrdenForm.repuestos_usados,
        costo_mano_obra: parseFloat(editOrdenForm.costo_mano_obra || 0),
        costo_repuestos: parseFloat(editOrdenForm.costo_repuestos || 0),
        fecha_estimada: editOrdenForm.fecha_estimada,
      });
      if (res?.error || !res?.id) {
        setEditOrdenError(res?.error || 'No se pudo actualizar la orden de trabajo.');
        return;
      }
      setOrdenExito(`Orden ${res.numero_orden} actualizada correctamente.`);
      setEditingOrden(null);
      await loadData();
    } catch (err) {
      console.error(err);
      setEditOrdenError('Error de conexión al intentar guardar la orden de trabajo.');
    } finally {
      setEditOrdenLoading(false);
    }
  };

  const handleSaveQuote = async (id) => {
    try {
      await api.updatePresupuesto(id, {
        monto_estimado: parseFloat(quoteMonto || 0),
        detalle_items: quoteDetalle,
        estado: 'cotizado'
      });
      setQuotingPresupuestoId(null);
      setQuoteMonto('');
      setQuoteDetalle('');
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const handleAdjustStock = async (item, delta) => {
    try {
      const nuevoStock = Math.max(0, item.stock_actual + delta);
      await api.updateInventario(item.id, { stock_actual: nuevoStock });
      loadData();
    } catch (err) {
      console.error(err);
    }
  };

  const handleCreateRepuesto = async (e) => {
    e.preventDefault();
    setRepError('');
    setRepExito('');

    const stockNum = parseInt(repStock, 10);
    const stockMinNum = parseInt(repStockMin, 10);
    const precioNum = parseFloat(repPrecio);

    if (Number.isNaN(stockNum) || Number.isNaN(stockMinNum) || Number.isNaN(precioNum)) {
      setRepError('Ingresá valores numéricos válidos para stock, mínimo y precio.');
      return;
    }

    try {
      setRepLoading(true);
      const res = await api.addInventario({
        taller_id: tallerActual?.id || tallerId,
        codigo: repCodigo.trim(),
        nombre: repNombre.trim(),
        categoria: repCategoria || 'Mantenimiento',
        stock_actual: stockNum,
        stock_minimo: stockMinNum,
        precio_unitario: precioNum,
        ubicacion: repUbicacion.trim() || 'Estante Central',
      });
      if (res?.error || !res?.id) {
        setRepError(res?.error || 'No se pudo guardar el repuesto en la base de datos.');
        return;
      }
      setShowNewRepuestoModal(false);
      setRepCodigo('');
      setRepNombre('');
      setRepCategoria('Mantenimiento');
      setRepStock(10);
      setRepStockMin(4);
      setRepPrecio(25000);
      setRepUbicacion('Estante B1');
      setRepExito(`Repuesto "${res.nombre}" (${res.codigo}) agregado al inventario.`);
      await loadData();
    } catch (err) {
      console.error(err);
      setRepError('Error de conexión al intentar guardar el repuesto.');
    } finally {
      setRepLoading(false);
    }
  };

  const handleCreateMecanico = async (e) => {
    e.preventDefault();
    setMecError('');
    try {
      setMecLoading(true);
      const res = await api.addMecanico({
        admin_user_id: currentUser?.id || 2,
        nombre_completo: mecNombre,
        username: mecUsername,
        email: mecEmail,
        telefono: mecTelefono,
        password: mecPassword
      });
      if (res.error) {
        setMecError(res.error);
        return;
      }
      setShowNewMecanicoModal(false);
      setMecNombre('');
      setMecUsername('');
      setMecEmail('');
      setMecTelefono('');
      setMecPassword('autohub123');
      setMecExito(`Mecánico "${res.nombre_completo}" (@${res.username}) dado de alta y vinculado a ${nombreTaller} (ID #${tallerId}).`);
      loadData();
    } catch (err) {
      console.error(err);
      setMecError('Error de conexión al intentar registrar el mecánico.');
    } finally {
      setMecLoading(false);
    }
  };

  // Stats
  const ordenesActivas = ordenes.filter(o => !['Finalizado', 'Entregado'].includes(o.estado)).length;
  const presupuestosPendientes = presupuestos.filter(p => p.estado === 'pendiente').length;
  const stockCritico = inventario.filter(i => i.stock_actual <= i.stock_minimo).length;

  const nombreTaller = tallerActual?.nombre || 'Taller Mecánico';
  const palabrasSignificativas = nombreTaller
    .split(/\s+/)
    .filter((w) => !['taller', 'mecánico', 'mecanico', 'de', 'del', 'la', 'el', 'y'].includes(w.toLowerCase()));
  const siglasTaller = (palabrasSignificativas.length >= 2
    ? palabrasSignificativas[0][0] + palabrasSignificativas[1][0]
    : (palabrasSignificativas[0] || nombreTaller).slice(0, 2)
  ).toUpperCase();

  return (
    <div className="space-y-6 pb-12">
      
      {/* Header Taller */}
      <div className="bg-white border border-slate-200 rounded-2xl p-5 sm:p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-5">
        <div className="flex items-center gap-4">
          <div className="w-14 h-14 rounded-xl bg-slate-900 flex items-center justify-center text-white font-bold text-lg flex-shrink-0">
            {siglasTaller}
          </div>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <span className="bg-blue-50 text-blue-700 text-xs font-medium px-2 py-0.5 rounded-md border border-blue-200">
                {tallerActual?.estado === 'pendiente' ? 'Taller en revisión' : 'Taller verificado'}
              </span>
              <span className="text-xs text-slate-500 tabular-nums">CUIT: {tallerActual?.cuit || 'Sin informar'}</span>
              {tallerActual?.rubro_nombre && (
                <span className="bg-indigo-50 text-indigo-700 text-[11px] font-semibold px-2 py-0.5 rounded-md border border-indigo-200">
                  {tallerActual.rubro_nombre}
                </span>
              )}
              {tallerActual?.especialidad && (
                <span className="text-xs text-slate-500 hidden sm:inline">• {tallerActual.especialidad}</span>
              )}
            </div>
            <h1 className="text-xl sm:text-2xl font-bold text-slate-900 tracking-tight mt-1">{nombreTaller}</h1>
            <p className="text-xs text-slate-500 mt-0.5">
              Responsable: <strong className="font-semibold text-slate-700">{currentUser?.nombre_completo || tallerActual?.admin_usuario?.nombre_completo || 'Administrador'}</strong>
              {tallerActual?.direccion ? ` • ${tallerActual.direccion}` : ''}
              {tallerActual?.telefono ? ` • Tel: ${tallerActual.telefono}` : ''}
            </p>
          </div>
        </div>

        {/* KPIs compactos */}
        <div className="flex items-center gap-2.5">
          <div className="bg-slate-50 border border-slate-200 rounded-xl px-4 py-2 text-center">
            <span className="text-lg font-bold text-blue-600 tabular-nums">{ordenesActivas}</span>
            <span className="block text-[11px] text-slate-500 font-medium">OTs activas</span>
          </div>
          <div className="bg-slate-50 border border-slate-200 rounded-xl px-4 py-2 text-center">
            <span className="text-lg font-bold text-amber-600 tabular-nums">{presupuestosPendientes}</span>
            <span className="block text-[11px] text-slate-500 font-medium">Presupuestos</span>
          </div>
          <div className="bg-slate-50 border border-slate-200 rounded-xl px-4 py-2 text-center">
            <span className={`text-lg font-bold tabular-nums ${stockCritico > 0 ? 'text-red-600' : 'text-emerald-600'}`}>
              {stockCritico}
            </span>
            <span className="block text-[11px] text-slate-500 font-medium">Stock bajo</span>
          </div>
        </div>
      </div>

      {/* Tabs de Navegación del Taller */}
      <div className="flex items-center gap-2 border-b border-slate-200 pb-2">
        <button
          onClick={() => setActiveTab('ordenes')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'ordenes'
              ? 'bg-blue-600 text-white shadow-md'
              : 'text-slate-600 hover:bg-slate-100'
          }`}
        >
          <Wrench className="w-4 h-4" /> Órdenes de Trabajo ({ordenes.length})
        </button>
        <button
          onClick={() => setActiveTab('presupuestos')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'presupuestos'
              ? 'bg-blue-600 text-white shadow-md'
              : 'text-slate-600 hover:bg-slate-100'
          }`}
        >
          <FileText className="w-4 h-4" /> Presupuestos ({presupuestos.length})
        </button>
        <button
          onClick={() => setActiveTab('inventario')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'inventario'
              ? 'bg-blue-600 text-white shadow-md'
              : 'text-slate-600 hover:bg-slate-100'
          }`}
        >
          <Package className="w-4 h-4" /> Inventario de Repuestos ({inventario.length})
        </button>
        <button
          onClick={() => setActiveTab('vehiculos')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'vehiculos'
              ? 'bg-blue-600 text-white shadow-md'
              : 'text-slate-600 hover:bg-slate-100'
          }`}
        >
          <Search className="w-4 h-4" /> Trazabilidad Vehicular Clientes
        </button>
        <button
          onClick={() => setActiveTab('mecanicos')}
          className={`flex items-center gap-2 px-4 py-2 rounded-xl text-xs font-bold transition-all ${
            activeTab === 'mecanicos'
              ? 'bg-blue-600 text-white shadow-md'
              : 'text-slate-600 hover:bg-slate-100'
          }`}
        >
          <Users className="w-4 h-4" /> Mecánicos del Taller ({mecanicos.length})
        </button>
      </div>

      {/* TAB 1: ÓRDENES DE TRABAJO */}
      {activeTab === 'ordenes' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Órdenes de Trabajo Digitales (OT)</h2>
              <p className="text-xs text-slate-500">Gestión de diagnósticos, avance de estados y asignación a mecánicos</p>
            </div>
            <button
              onClick={() => setShowNewOrdenModal(true)}
              className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold px-3.5 py-2 rounded-xl shadow-md transition-colors"
            >
              <Plus className="w-4 h-4" /> Nueva Orden de Trabajo
            </button>
          </div>

          {ordenExito && (
            <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
              <span>✓ {ordenExito}</span>
              <button type="button" onClick={() => setOrdenExito('')} className="font-black">✕</button>
            </div>
          )}

          <div className="grid grid-cols-1 gap-4">
            {ordenes.map((o) => (
              <div 
                key={o.id}
                className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm hover:shadow transition-shadow flex flex-col md:flex-row md:items-start justify-between gap-5"
              >
                <div className="space-y-2 flex-1">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-xs font-black bg-slate-900 text-white px-2 py-0.5 rounded">
                      {o.numero_orden}
                    </span>
                    <span className="font-bold text-slate-900 text-sm">{o.vehiculo_info}</span>
                    <span className="text-xs text-slate-500">Cliente: {o.propietario_nombre} ({o.propietario_telefono})</span>
                  </div>

                  <p className="text-xs text-slate-700">
                    <strong className="text-slate-900">Problema manifestado:</strong> {o.descripcion_problema}
                  </p>

                  {o.diagnostico && (
                    <div className="bg-slate-50 p-3 rounded-xl border border-slate-200 text-xs text-slate-700">
                      <strong className="text-slate-900 block mb-0.5">Diagnóstico del Mecánico:</strong>
                      {o.diagnostico}
                      {o.repuestos_usados && (
                        <div className="mt-1 text-slate-500">
                          <strong>Repuestos usados:</strong> {o.repuestos_usados}
                        </div>
                      )}
                    </div>
                  )}

                  <div className="flex items-center gap-4 text-xs text-slate-500 pt-1">
                    <span>Mecánico asignado: <strong className="text-slate-800">{o.mecanico_nombre}</strong></span>
                    <span>Ingreso: <strong className="text-slate-800">{o.fecha_ingreso}</strong></span>
                    <span>Entrega estimada: <strong className="text-blue-600">{o.fecha_estimada}</strong></span>
                  </div>
                </div>

                {/* Right: Costs and Status changer */}
                <div className="flex flex-col items-end gap-3 min-w-[200px]">
                  <div className="text-right">
                    <span className="text-[10px] text-slate-400 font-semibold uppercase">Total Reparación</span>
                    <div className="text-xl font-black text-slate-900">
                      ${o.costo_total.toLocaleString()}
                    </div>
                    <div className="text-[10px] text-slate-500">
                      Mano de obra: ${o.costo_mano_obra.toLocaleString()} • Repuestos: ${o.costo_repuestos.toLocaleString()}
                    </div>
                  </div>

                  {/* Estado Selector */}
                  <div className="flex items-center gap-1.5">
                    <span className="text-xs text-slate-500 font-medium">Estado:</span>
                    <select
                      value={o.estado}
                      onChange={(e) => handleUpdateOrdenEstado(o.id, e.target.value)}
                      className={`text-xs font-bold px-2.5 py-1 rounded-lg border focus:outline-none ${
                        o.estado === 'Finalizado' || o.estado === 'Entregado'
                          ? 'bg-emerald-50 text-emerald-800 border-emerald-300'
                          : o.estado === 'En Reparacion'
                          ? 'bg-blue-50 text-blue-800 border-blue-300'
                          : 'bg-amber-50 text-amber-800 border-amber-300'
                      }`}
                    >
                      {ESTADOS_ORDEN.map((est) => (
                        <option key={est} value={est}>{est}</option>
                      ))}
                    </select>
                  </div>

                  <div className="flex flex-wrap items-center justify-end gap-2">
                    <button
                      type="button"
                      onClick={() => openEditOrdenModal(o)}
                      className="text-xs bg-slate-100 hover:bg-slate-200 text-slate-800 border border-slate-300 font-bold px-2.5 py-1.5 rounded-lg inline-flex items-center gap-1 transition-colors"
                    >
                      <Pencil className="w-3.5 h-3.5" /> Modificar OT
                    </button>
                    <button
                      onClick={() => setSelectedHistorialId(o.vehiculo_id)}
                      className="text-xs text-blue-600 hover:text-blue-700 font-bold flex items-center gap-1"
                    >
                      <Eye className="w-3.5 h-3.5" /> Ver Historial del Auto
                    </button>
                  </div>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 2: GESTIONAR PRESUPUESTOS */}
      {activeTab === 'presupuestos' && (
        <div className="space-y-4">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Solicitudes de Presupuesto Recibidas</h2>
            <p className="text-xs text-slate-500">Consultas de clientes para cotizar repuestos y mano de obra</p>
          </div>

          <div className="space-y-3">
            {presupuestos.map((p) => (
              <div 
                key={p.id}
                className="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-3"
              >
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-2 border-b border-slate-100">
                  <div>
                    <span className="text-xs font-bold text-slate-500 uppercase">Solicitud de:</span>
                    <h3 className="font-bold text-slate-900 text-base">{p.propietario_nombre}</h3>
                    <p className="text-xs text-blue-600 font-semibold">{p.vehiculo_info}</p>
                  </div>
                  <span className={`text-xs font-bold px-2.5 py-0.5 rounded-full uppercase self-start sm:self-center ${
                    p.estado === 'aceptado' ? 'bg-emerald-100 text-emerald-800' :
                    p.estado === 'cotizado' ? 'bg-blue-100 text-blue-800' : 'bg-amber-100 text-amber-800'
                  }`}>
                    {p.estado}
                  </span>
                </div>

                <div className="text-xs text-slate-700">
                  <span className="font-bold block text-slate-900 mb-0.5">Problema reportado por el cliente:</span>
                  {p.descripcion_problema}
                </div>

                {quotingPresupuestoId === p.id ? (
                  <div className="bg-slate-50 p-4 rounded-xl border border-blue-200 space-y-3">
                    <h4 className="text-xs font-bold text-blue-900 uppercase">Cotizar Trabajo</h4>
                    <div>
                      <label className="block text-[11px] font-semibold text-slate-700 mb-1">Monto Total Estimado ($)</label>
                      <input
                        type="number"
                        placeholder="Ej: 145000"
                        value={quoteMonto}
                        onChange={(e) => setQuoteMonto(e.target.value)}
                        className="w-full px-3 py-1.5 bg-white border border-slate-300 rounded-lg text-xs font-bold"
                      />
                    </div>
                    <div>
                      <label className="block text-[11px] font-semibold text-slate-700 mb-1">Detalle de Repuestos y Mano de Obra</label>
                      <textarea
                        rows={3}
                        placeholder="1. Mano de obra ($40.000)&#10;2. Repuesto original ($60.000)..."
                        value={quoteDetalle}
                        onChange={(e) => setQuoteDetalle(e.target.value)}
                        className="w-full px-3 py-1.5 bg-white border border-slate-300 rounded-lg text-xs"
                      />
                    </div>
                    <div className="flex gap-2">
                      <button
                        onClick={() => handleSaveQuote(p.id)}
                        className="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white rounded-lg text-xs font-bold"
                      >
                        Enviar Cotización al Cliente
                      </button>
                      <button
                        onClick={() => setQuotingPresupuestoId(null)}
                        className="px-3 py-1.5 bg-slate-200 text-slate-700 rounded-lg text-xs font-semibold"
                      >
                        Cancelar
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="flex items-center justify-between pt-2">
                    {p.monto_estimado > 0 ? (
                      <div className="text-xs text-slate-600">
                        Presupuesto emitido: <strong className="text-slate-900 font-bold">${p.monto_estimado.toLocaleString()}</strong>
                      </div>
                    ) : (
                      <span className="text-xs text-amber-600 font-semibold">Pendiente de responder</span>
                    )}

                    <button
                      onClick={() => {
                        setQuotingPresupuestoId(p.id);
                        setQuoteMonto(p.monto_estimado || '');
                        setQuoteDetalle(p.detalle_items || '');
                      }}
                      className="px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-bold rounded-xl transition-colors"
                    >
                      {p.monto_estimado > 0 ? 'Editar Cotización' : 'Cotizar Ahora'}
                    </button>
                  </div>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 3: GESTIONAR INVENTARIO */}
      {activeTab === 'inventario' && (
        <div className="space-y-4">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Inventario de Repuestos y Fluidos</h2>
              <p className="text-xs text-slate-500">Control de stock mínimo, alertas de reposición y precios unitarios</p>
            </div>
            <button
              onClick={() => { setRepError(''); setRepExito(''); setShowNewRepuestoModal(true); }}
              className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold px-3.5 py-2 rounded-xl shadow-md transition-colors"
            >
              <Plus className="w-4 h-4" /> + Nuevo Repuesto
            </button>
          </div>

          {repExito && (
            <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
              <span>✓ {repExito}</span>
              <button type="button" onClick={() => setRepExito('')} className="font-black">✕</button>
            </div>
          )}

          <div className="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 border-b border-slate-200 text-slate-600 font-bold uppercase tracking-wider">
                  <tr>
                    <th className="p-3.5">Código</th>
                    <th className="p-3.5">Descripción</th>
                    <th className="p-3.5">Categoría</th>
                    <th className="p-3.5 text-center">Stock Actual</th>
                    <th className="p-3.5 text-center">Stock Mínimo</th>
                    <th className="p-3.5 text-right">Precio Unitario</th>
                    <th className="p-3.5">Ubicación</th>
                    <th className="p-3.5 text-center">Ajustar</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {inventario.map((item) => (
                    <tr key={item.id} className="hover:bg-slate-50/70 transition-colors">
                      <td className="p-3.5 font-mono font-bold text-slate-800">{item.codigo}</td>
                      <td className="p-3.5 font-semibold text-slate-900">
                        {item.nombre}
                        {item.alerta_reposicion && (
                          <span className="block text-[10px] text-red-600 font-bold">
                            ⚠️ Stock Crítico - Solicitar proveedor
                          </span>
                        )}
                      </td>
                      <td className="p-3.5 text-slate-600">{item.categoria}</td>
                      <td className="p-3.5 text-center">
                        <span className={`inline-block font-extrabold px-2 py-0.5 rounded ${
                          item.alerta_reposicion ? 'bg-red-100 text-red-700' : 'bg-slate-100 text-slate-800'
                        }`}>
                          {item.stock_actual}
                        </span>
                      </td>
                      <td className="p-3.5 text-center text-slate-500 font-medium">{item.stock_minimo}</td>
                      <td className="p-3.5 text-right font-bold text-slate-900">
                        ${item.precio_unitario.toLocaleString()}
                      </td>
                      <td className="p-3.5 text-slate-600">{item.ubicacion}</td>
                      <td className="p-3.5 text-center">
                        <div className="flex items-center justify-center gap-1">
                          <button
                            onClick={() => handleAdjustStock(item, -1)}
                            className="w-6 h-6 rounded bg-slate-200 hover:bg-slate-300 font-black text-slate-700 text-xs"
                          >
                            -
                          </button>
                          <button
                            onClick={() => handleAdjustStock(item, 1)}
                            className="w-6 h-6 rounded bg-slate-200 hover:bg-slate-300 font-black text-slate-700 text-xs"
                          >
                            +
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* TAB 4: VEHÍCULOS DE CLIENTES */}
      {activeTab === 'vehiculos' && (
        <div className="space-y-4">
          <div>
            <h2 className="text-lg font-bold text-slate-900">Base de Datos de Vehículos & Historial</h2>
            <p className="text-xs text-slate-500">Accedé a la trazabilidad completa de los clientes autorizados</p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            {vehiculos.map((v) => (
              <div key={v.id} className="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm space-y-3">
                <div className="flex justify-between items-start">
                  <div>
                    <span className="font-mono text-xs font-black bg-slate-900 text-white px-2 py-0.5 rounded">
                      {v.patente}
                    </span>
                    <h3 className="font-bold text-slate-900 mt-1">{v.marca} {v.modelo}</h3>
                    <p className="text-xs text-slate-500">Propietario: {v.propietario_nombre}</p>
                  </div>
                  <span className="text-xs text-slate-400 font-semibold">{v.anio}</span>
                </div>

                <div className="text-xs text-slate-600 flex justify-between py-2 border-t border-slate-100">
                  <span>Kilometraje registrado:</span>
                  <span className="font-bold text-slate-900">{v.kilometraje.toLocaleString()} KM</span>
                </div>

                <button
                  onClick={() => setSelectedHistorialId(v.id)}
                  className="w-full py-2 bg-blue-50 hover:bg-blue-100 text-blue-700 rounded-xl text-xs font-bold transition-colors flex items-center justify-center gap-1.5"
                >
                  <Eye className="w-3.5 h-3.5" /> Consultar Historial
                </button>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* TAB 5: EQUIPO DE MECÁNICOS DEL TALLER */}
      {activeTab === 'mecanicos' && (
        <div className="space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h2 className="text-lg font-bold text-slate-900">Equipo Técnico de Mecánicos ({nombreTaller})</h2>
              <p className="text-xs text-slate-500">
                Los mecánicos dados de alta desde aquí se vinculan automáticamente al taller ID #{tallerId}
              </p>
            </div>
            <button
              type="button"
              onClick={() => { setMecError(''); setMecExito(''); setShowNewMecanicoModal(true); }}
              className="flex items-center gap-2 bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold px-4 py-2.5 rounded-xl shadow-md transition-colors"
            >
              <Plus className="w-4 h-4" /> Dar de Alta Mecánico
            </button>
          </div>

          {mecExito && (
            <div className="p-3.5 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
              <span>✓ {mecExito}</span>
              <button onClick={() => setMecExito('')} className="text-emerald-600 hover:text-emerald-900 font-black">✕</button>
            </div>
          )}

          {mecanicos.length === 0 ? (
            <div className="bg-white border border-slate-200 rounded-2xl p-8 text-center text-slate-400 text-xs">
              Aún no hay mecánicos registrados en este taller. Usá el botón &ldquo;+ Dar de Alta Mecánico&rdquo; para agregar el primero.
            </div>
          ) : (
            <div className="bg-white border border-slate-200 rounded-2xl overflow-hidden shadow-sm">
              <table className="w-full text-left text-xs">
                <thead className="bg-slate-50 border-b border-slate-200 text-slate-500 font-bold uppercase">
                  <tr>
                    <th className="p-3.5">ID</th>
                    <th className="p-3.5">Nombre Completo</th>
                    <th className="p-3.5">Usuario</th>
                    <th className="p-3.5">Email de Acceso</th>
                    <th className="p-3.5">Teléfono</th>
                    <th className="p-3.5">Taller Asignado</th>
                    <th className="p-3.5">Fecha de Alta</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {mecanicos.map((m) => (
                    <tr key={m.id} className="hover:bg-slate-50/70">
                      <td className="p-3.5 font-mono font-bold text-slate-500">#{m.id}</td>
                      <td className="p-3.5 font-bold text-slate-900">{m.nombre_completo}</td>
                      <td className="p-3.5 font-mono text-blue-700 font-semibold">@{m.username}</td>
                      <td className="p-3.5 text-slate-600">{m.email}</td>
                      <td className="p-3.5 text-slate-600">{m.telefono || 'Sin informar'}</td>
                      <td className="p-3.5">
                        <span className="bg-blue-50 text-blue-700 border border-blue-200 font-bold px-2.5 py-0.5 rounded-full text-[11px]">
                          {nombreTaller} (ID #{m.taller_id})
                        </span>
                      </td>
                      <td className="p-3.5 text-slate-400 font-mono text-[11px]">{m.fecha_creacion || '—'}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      )}

      {/* Modal Historial */}
      {selectedHistorialId && (
        <HistorialModal
          vehiculoId={selectedHistorialId}
          onClose={() => setSelectedHistorialId(null)}
        />
      )}

      {/* Modal Nueva Orden de Trabajo */}
      {showNewOrdenModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl shadow-2xl max-w-lg w-full overflow-hidden">
            <div className="bg-slate-900 text-white p-5 flex justify-between items-center">
              <h3 className="font-bold text-lg">Nueva Orden de Trabajo</h3>
              <button onClick={() => setShowNewOrdenModal(false)} className="text-slate-400 hover:text-white">✕</button>
            </div>
            <form onSubmit={handleCreateOrden} className="p-6 space-y-4">
              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Vehículo del Cliente</label>
                <select
                  value={newOrdenVehiculoId}
                  onChange={(e) => setNewOrdenVehiculoId(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold"
                  required
                >
                  <option value="">Seleccione vehículo...</option>
                  {vehiculos.map(v => (
                    <option key={v.id} value={v.id}>
                      {v.marca} {v.modelo} ({v.patente}) - {v.propietario_nombre}
                    </option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Mecánico Asignado</label>
                <select
                  value={newOrdenMecanicoId}
                  onChange={(e) => setNewOrdenMecanicoId(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                >
                  <option value="">Asignar más tarde...</option>
                  {mecanicos.map(m => (
                    <option key={m.id} value={m.id}>{m.nombre_completo}</option>
                  ))}
                </select>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Problema Reportado</label>
                <textarea
                  rows={2}
                  value={newOrdenProblema}
                  onChange={(e) => setNewOrdenProblema(e.target.value)}
                  placeholder="Descripción de la falla reportada por el cliente..."
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                  required
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Diagnóstico Inicial</label>
                <textarea
                  rows={2}
                  value={newOrdenDiagnostico}
                  onChange={(e) => setNewOrdenDiagnostico(e.target.value)}
                  placeholder="Revisión visual, escaneo computarizado..."
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Fecha Estimada de Entrega</label>
                <input
                  type="text"
                  placeholder="Ej: Mañana 18:00hs"
                  value={newOrdenFechaEst}
                  onChange={(e) => setNewOrdenFechaEst(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                />
              </div>

              <div className="pt-2 flex gap-3">
                <button
                  type="button"
                  onClick={() => setShowNewOrdenModal(false)}
                  className="w-1/3 py-2.5 border border-slate-300 rounded-xl text-xs font-semibold"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  className="w-2/3 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow"
                >
                  Generar Orden Digital
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Nuevo Repuesto */}
      {showNewRepuestoModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full overflow-hidden">
            <div className="bg-slate-900 text-white p-5 flex justify-between items-center">
              <h3 className="font-bold text-lg">Agregar Repuesto al Stock</h3>
              <button onClick={() => setShowNewRepuestoModal(false)} className="text-slate-400 hover:text-white">✕</button>
            </div>
            <form onSubmit={handleCreateRepuesto} className="p-6 space-y-4">
              {repError && (
                <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-bold rounded-xl">
                  {repError}
                </div>
              )}
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Código</label>
                  <input
                    type="text"
                    placeholder="Ej: FLT-789"
                    value={repCodigo}
                    onChange={(e) => setRepCodigo(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono font-bold"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Categoría</label>
                  <select
                    value={repCategoria}
                    onChange={(e) => setRepCategoria(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                  >
                    <option value="Mantenimiento">Mantenimiento</option>
                    <option value="Lubricantes">Lubricantes</option>
                    <option value="Filtros">Filtros</option>
                    <option value="Frenos">Frenos</option>
                    <option value="Motor">Motor</option>
                    <option value="Encendido">Encendido</option>
                    <option value="Fluidos">Fluidos</option>
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Nombre / Descripción</label>
                <input
                  type="text"
                  placeholder="Ej: Pastillas de freno delanteras"
                  value={repNombre}
                  onChange={(e) => setRepNombre(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold"
                  required
                />
              </div>

              <div className="grid grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Stock</label>
                  <input
                    type="number"
                    value={repStock}
                    onChange={(e) => setRepStock(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Mínimo</label>
                  <input
                    type="number"
                    value={repStockMin}
                    onChange={(e) => setRepStockMin(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Precio ($)</label>
                  <input
                    type="number"
                    value={repPrecio}
                    onChange={(e) => setRepPrecio(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Ubicación en Taller</label>
                <input
                  type="text"
                  placeholder="Ej: Estantería B2"
                  value={repUbicacion}
                  onChange={(e) => setRepUbicacion(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                />
              </div>

              <div className="pt-2 flex gap-3">
                <button
                  type="button"
                  onClick={() => setShowNewRepuestoModal(false)}
                  className="w-1/3 py-2.5 border border-slate-300 rounded-xl text-xs font-semibold"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={repLoading}
                  className="w-2/3 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow disabled:opacity-50"
                >
                  {repLoading ? 'Guardando...' : 'Guardar en Inventario'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Nuevo Mecánico del Taller */}
      {showNewMecanicoModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl shadow-2xl max-w-md w-full overflow-hidden animate-in fade-in zoom-in-95 duration-200">
            <div className="bg-slate-900 text-white p-5 flex justify-between items-center">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-xl bg-amber-500/20 border border-amber-400/30 flex items-center justify-center text-amber-400">
                  <Wrench className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="font-bold text-base leading-tight">Dar de Alta Mecánico</h3>
                  <p className="text-[11px] text-slate-400">
                    Se asignará a {nombreTaller} (ID #{tallerId})
                  </p>
                </div>
              </div>
              <button onClick={() => setShowNewMecanicoModal(false)} className="text-slate-400 hover:text-white">✕</button>
            </div>

            <form onSubmit={handleCreateMecanico} className="p-6 space-y-4">
              {mecError && (
                <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-bold rounded-xl">
                  {mecError}
                </div>
              )}

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Nombre Completo *
                </label>
                <input
                  type="text"
                  placeholder="Ej: Lucas Gómez"
                  value={mecNombre}
                  onChange={(e) => setMecNombre(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                    Usuario (Username) *
                  </label>
                  <input
                    type="text"
                    placeholder="Ej: mecanico_lucas"
                    value={mecUsername}
                    onChange={(e) => setMecUsername(e.target.value)}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    required
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                    Teléfono *
                  </label>
                  <div className="relative">
                    <Phone className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                    <input
                      type="text"
                      placeholder="+54 11 6789-0123"
                      value={mecTelefono}
                      onChange={(e) => setMecTelefono(e.target.value)}
                      className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-blue-500 focus:outline-none"
                      required
                    />
                  </div>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Email de Inicio de Sesión *
                </label>
                <div className="relative">
                  <Mail className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="email"
                    placeholder="lucas.mecanica@tallersanmartin.com.ar"
                    value={mecEmail}
                    onChange={(e) => setMecEmail(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">
                  Contraseña Inicial *
                </label>
                <div className="relative">
                  <Lock className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type={showMecPass ? 'text' : 'password'}
                    placeholder="Contraseña de acceso"
                    value={mecPassword}
                    onChange={(e) => setMecPassword(e.target.value)}
                    className="w-full pl-8 pr-9 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-blue-500 focus:outline-none"
                    required
                  />
                  <button
                    type="button"
                    onClick={() => setShowMecPass(!showMecPass)}
                    className="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
                  >
                    {showMecPass ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                  </button>
                </div>
              </div>

              <div className="bg-blue-50 border border-blue-200 rounded-xl p-3 text-[11px] text-blue-900 flex items-center justify-between">
                <span>Rol: <strong>mecanico</strong></span>
                <span>Taller asignado: <strong>#{tallerId} ({nombreTaller})</strong></span>
              </div>

              <div className="pt-2 flex gap-3">
                <button
                  type="button"
                  onClick={() => setShowNewMecanicoModal(false)}
                  className="w-1/3 py-2.5 border border-slate-300 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={mecLoading}
                  className="w-2/3 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow disabled:opacity-50"
                >
                  {mecLoading ? 'Guardando...' : 'Registrar Mecánico'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Modal Modificar Orden de Trabajo */}
      {editingOrden && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/60 backdrop-blur-sm p-4 overflow-y-auto">
          <div className="bg-white rounded-2xl shadow-2xl max-w-xl w-full overflow-hidden my-6">
            <div className="bg-slate-900 text-white p-5 flex justify-between items-center">
              <div>
                <span className="text-[11px] font-mono text-blue-300 font-bold">
                  {editingOrden.numero_orden} • {editingOrden.vehiculo_info}
                </span>
                <h3 className="font-bold text-lg leading-tight">Modificar Orden de Trabajo</h3>
              </div>
              <button
                type="button"
                onClick={() => setEditingOrden(null)}
                className="text-slate-400 hover:text-white"
              >
                ✕
              </button>
            </div>

            <form onSubmit={handleSaveEditOrden} className="p-6 space-y-4 max-h-[80vh] overflow-y-auto">
              {editOrdenError && (
                <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-bold rounded-xl">
                  {editOrdenError}
                </div>
              )}

              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Estado</label>
                  <select
                    value={editOrdenForm.estado}
                    onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, estado: e.target.value }))}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-bold"
                  >
                    {ESTADOS_ORDEN.map((est) => (
                      <option key={est} value={est}>{est}</option>
                    ))}
                  </select>
                </div>

                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Mecánico Asignado</label>
                  <select
                    value={editOrdenForm.mecanico_id}
                    onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, mecanico_id: e.target.value }))}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                  >
                    <option value="">Sin asignar</option>
                    {mecanicos.map((m) => (
                      <option key={m.id} value={m.id}>{m.nombre_completo}</option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Problema Reportado *</label>
                <textarea
                  rows={2}
                  value={editOrdenForm.descripcion_problema}
                  onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, descripcion_problema: e.target.value }))}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                  required
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Diagnóstico Técnico</label>
                <textarea
                  rows={2}
                  value={editOrdenForm.diagnostico}
                  onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, diagnostico: e.target.value }))}
                  placeholder="Detalle técnico del diagnóstico y trabajo realizado..."
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                />
              </div>

              <div>
                <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Repuestos Usados</label>
                <input
                  type="text"
                  value={editOrdenForm.repuestos_usados}
                  onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, repuestos_usados: e.target.value }))}
                  placeholder="Ej: Pastillas de freno delanteras x1, Líquido DOT4..."
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                />
              </div>

              <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Mano de Obra ($)</label>
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    value={editOrdenForm.costo_mano_obra}
                    onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, costo_mano_obra: e.target.value }))}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-bold tabular-nums"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Repuestos ($)</label>
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    value={editOrdenForm.costo_repuestos}
                    onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, costo_repuestos: e.target.value }))}
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-bold tabular-nums"
                  />
                </div>
                <div>
                  <label className="block text-xs font-bold text-slate-700 uppercase mb-1">Entrega Estimada</label>
                  <input
                    type="text"
                    value={editOrdenForm.fecha_estimada}
                    onChange={(e) => setEditOrdenForm((prev) => ({ ...prev, fecha_estimada: e.target.value }))}
                    placeholder="Ej: Viernes 18:00hs"
                    className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs"
                  />
                </div>
              </div>

              <div className="bg-slate-50 border border-slate-200 rounded-xl px-4 py-2.5 flex items-center justify-between text-xs">
                <span className="font-semibold text-slate-600">Total recalculado:</span>
                <strong className="text-base font-black text-slate-900 tabular-nums">
                  ${(
                    (parseFloat(editOrdenForm.costo_mano_obra) || 0) +
                    (parseFloat(editOrdenForm.costo_repuestos) || 0)
                  ).toLocaleString('es-AR')}
                </strong>
              </div>

              <div className="pt-2 flex gap-3">
                <button
                  type="button"
                  onClick={() => setEditingOrden(null)}
                  className="w-1/3 py-2.5 border border-slate-300 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-50"
                >
                  Cancelar
                </button>
                <button
                  type="submit"
                  disabled={editOrdenLoading}
                  className="w-2/3 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow disabled:opacity-50"
                >
                  {editOrdenLoading ? 'Guardando...' : 'Guardar Cambios de OT'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

    </div>
  );
}
