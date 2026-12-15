import React, { useEffect, useState } from 'react';
import {
  Truck, User, Mail, Phone, MapPin, Wrench, Navigation,
  Lock, Eye, EyeOff, CheckCircle2, X, Star, Tags
} from 'lucide-react';
import { api } from '../api';
import { buscarCoordenadasPorDireccion } from '../config/mapbox';

export default function CrearProveedorModal({ currentUser, proveedorEditar = null, rubrosIniciales = null, onClose, onSuccess }) {
  const esEdicion = Boolean(proveedorEditar);
  const usuarioPrevio = proveedorEditar?.admin_usuario || null;

  const [rubros, setRubros] = useState(Array.isArray(rubrosIniciales) ? rubrosIniciales : []);
  const [loadingRubros, setLoadingRubros] = useState(!Array.isArray(rubrosIniciales));

  // Campos de proveedores_asistencia
  const [nombre, setNombre] = useState(proveedorEditar?.nombre || '');
  const [coberturaZona, setCoberturaZona] = useState(
    proveedorEditar?.cobertura_zona || 'CABA y Zona Norte AMBA'
  );
  const [rubroId, setRubroId] = useState(
    proveedorEditar?.rubro_id != null ? String(proveedorEditar.rubro_id) : ''
  );
  const [tiposServicio, setTiposServicio] = useState(
    proveedorEditar?.tipos_servicio || ''
  );
  const [telefono, setTelefono] = useState(proveedorEditar?.telefono || '');
  const [email, setEmail] = useState(proveedorEditar?.email || '');
  const [estado, setEstado] = useState(proveedorEditar?.estado || 'disponible');
  const [unidadesDisponibles, setUnidadesDisponibles] = useState(
    proveedorEditar?.unidades_disponibles != null ? String(proveedorEditar.unidades_disponibles) : '4'
  );
  const [calificacionPromedio, setCalificacionPromedio] = useState(
    proveedorEditar?.calificacion_promedio != null ? String(proveedorEditar.calificacion_promedio) : '4.9'
  );
  const [latitud, setLatitud] = useState(
    proveedorEditar?.latitud != null ? String(proveedorEditar.latitud) : '-34.608000'
  );
  const [longitud, setLongitud] = useState(
    proveedorEditar?.longitud != null ? String(proveedorEditar.longitud) : '-58.375000'
  );
  const [buscandoCoord, setBuscandoCoord] = useState(false);

  // Campos del usuario proveedor (public.users con rol provedor_asistencia)
  const [usrNombre, setUsrNombre] = useState(usuarioPrevio?.nombre_completo || '');
  const [usrUsername, setUsrUsername] = useState(usuarioPrevio?.username || '');
  const [usrEmail, setUsrEmail] = useState(usuarioPrevio?.email || '');
  const [usrTelefono, setUsrTelefono] = useState(usuarioPrevio?.telefono || '');
  const [usrPassword, setUsrPassword] = useState(esEdicion ? '' : 'autohub123');
  const [showPass, setShowPass] = useState(false);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let mounted = true;
    const cargarRubros = async () => {
      try {
        const data = await api.getRubros(false, 'prestador');
        if (mounted && Array.isArray(data)) {
          setRubros(data);
        }
      } catch (err) {
        console.error('Error cargando rubros de prestadores:', err);
      } finally {
        if (mounted) setLoadingRubros(false);
      }
    };
    cargarRubros();
    return () => { mounted = false; };
  }, []);

  const rubrosDisponibles = rubros.filter((r) => {
    const t = r.tipo || 'taller';
    const aplica = t === 'prestador' || t === 'ambos';
    return aplica && (r.activo || (esEdicion && String(r.id) === String(rubroId)));
  });
  const rubroSeleccionado = rubrosDisponibles.find((r) => String(r.id) === String(rubroId)) || null;

  const geocodificarZona = async () => {
    if (!coberturaZona.trim()) {
      setError('Escribí primero la zona o dirección base para buscar sus coordenadas.');
      return;
    }
    setError('');
    setBuscandoCoord(true);
    try {
      const resultado = await buscarCoordenadasPorDireccion(coberturaZona.trim());
      if (resultado) {
        setLatitud(resultado.lat.toFixed(6));
        setLongitud(resultado.lng.toFixed(6));
      } else {
        setError('No se encontraron coordenadas exactas para esa zona. Podés ingresarlas manualmente.');
      }
    } catch (err) {
      console.error(err);
      setError('No se pudo consultar el geocodificador de Mapbox en este momento.');
    } finally {
      setBuscandoCoord(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');

    if (!rubroId) {
      setError('Debés seleccionar un rubro antes de cargar los tipos de servicio.');
      return;
    }
    if (!tiposServicio.trim()) {
      setError('Los tipos de servicio del prestador son obligatorios.');
      return;
    }

    try {
      setLoading(true);
      const payload = {
        admin_user_id: currentUser?.id,
        nombre,
        telefono,
        email,
        rubro_id: parseInt(rubroId, 10),
        tipos_servicio: tiposServicio.trim(),
        cobertura_zona: coberturaZona,
        estado,
        unidades_disponibles: parseInt(unidadesDisponibles, 10) || 1,
        calificacion_promedio: parseFloat(calificacionPromedio) || 4.9,
        latitud: parseFloat(latitud),
        longitud: parseFloat(longitud),
        admin_usuario: {
          nombre_completo: usrNombre,
          username: usrUsername,
          email: usrEmail,
          telefono: usrTelefono || telefono,
          ...(usrPassword ? { password: usrPassword } : {}),
        },
      };

      const res = esEdicion
        ? await api.updateProveedor(proveedorEditar.id, payload)
        : await api.addProveedor(payload);

      if (res.error) {
        setError(res.error);
        return;
      }

      onSuccess?.(res.proveedor || res);
    } catch (err) {
      console.error(err);
      setError('Error de conexión al intentar guardar el prestador de auxilio.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-3xl w-full overflow-hidden my-8">

        {/* Header */}
        <div className="px-6 py-4 flex items-center justify-between border-b border-slate-200">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-red-50 border border-red-200 flex items-center justify-center text-red-600">
              <Truck className="w-5 h-5" />
            </div>
            <div>
              <span className="text-xs font-medium text-red-700">
                {esEdicion ? 'Edición de prestador SOS' : 'Alta de prestador de auxilio'}
              </span>
              <h2 className="text-lg font-bold text-slate-900 leading-tight">
                {esEdicion ? `Modificar prestador: ${proveedorEditar.nombre}` : 'Nuevo prestador de auxilio y usuario de acceso'}
              </h2>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="text-slate-400 hover:text-slate-700 p-1.5 rounded-lg hover:bg-slate-100 transition-colors"
            aria-label="Cerrar"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-6 max-h-[82vh] overflow-y-auto">
          {error && (
            <div className="p-3 bg-red-50 border border-red-200 text-red-700 text-xs font-bold rounded-xl">
              {error}
            </div>
          )}

          {/* SECCIÓN 1: Datos del Prestador */}
          <div className="space-y-4">
            <div className="flex items-center gap-2 pb-2 border-b border-slate-100">
              <Truck className="w-4 h-4 text-red-600" />
              <h3 className="text-xs font-extrabold uppercase tracking-wider text-slate-800">
                1. Datos Operativos del Prestador SOS
              </h3>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Nombre de la Empresa / Central *
                </label>
                <input
                  type="text"
                  placeholder="Ej: Grúas Express AMBA"
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-medium focus:ring-2 focus:ring-blue-500 focus:outline-none"
                  required
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Zona de Cobertura / Base *
                </label>
                <div className="flex gap-2">
                  <div className="relative flex-1">
                    <MapPin className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                    <input
                      type="text"
                      placeholder="Ej: Av. General Paz y Panamericana, CABA"
                      value={coberturaZona}
                      onChange={(e) => setCoberturaZona(e.target.value)}
                      className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none"
                      required
                    />
                  </div>
                  <button
                    type="button"
                    onClick={geocodificarZona}
                    disabled={buscandoCoord}
                    className="px-3 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-xl text-xs font-semibold flex items-center gap-1 whitespace-nowrap"
                    title="Obtener coordenadas desde Mapbox"
                  >
                    <Navigation className="w-3.5 h-3.5" />
                    {buscandoCoord ? '...' : 'Ubicar'}
                  </button>
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Teléfono de Emergencias *
                </label>
                <div className="relative">
                  <Phone className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="text"
                    placeholder="+54 11 4555-8900"
                    value={telefono}
                    onChange={(e) => setTelefono(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Email Comercial *
                </label>
                <div className="relative">
                  <Mail className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="email"
                    placeholder="operaciones@gruasexpress.com"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                    required
                  />
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Rubro *
                </label>
                <div className="relative">
                  <Tags className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <select
                    value={rubroId}
                    onChange={(e) => setRubroId(e.target.value)}
                    disabled={loadingRubros}
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold text-slate-800 focus:ring-2 focus:ring-blue-500 focus:outline-none disabled:bg-slate-100"
                    required
                  >
                    <option value="">
                      {loadingRubros ? 'Cargando rubros...' : '-- Seleccioná un rubro primero --'}
                    </option>
                    {rubrosDisponibles.map((r) => (
                      <option key={r.id} value={String(r.id)}>
                        {r.nombre}{!r.activo ? ' (Inactivo)' : ''}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Tipos de Servicio *
                </label>
                <div className="relative">
                  <Wrench className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="text"
                    value={tiposServicio}
                    onChange={(e) => setTiposServicio(e.target.value)}
                    disabled={!rubroId}
                    placeholder={
                      rubroSeleccionado
                        ? `Servicios de ${rubroSeleccionado.nombre}`
                        : 'Seleccioná primero un rubro para habilitar'
                    }
                    className={`w-full pl-8 pr-3 py-2 border rounded-xl text-sm focus:ring-2 focus:ring-blue-500 focus:outline-none ${
                      rubroId
                        ? 'bg-slate-50 border-slate-300 text-slate-900'
                        : 'bg-slate-100 border-slate-200 text-slate-400 cursor-not-allowed'
                    }`}
                    required
                  />
                </div>
                {!rubroId && (
                  <p className="text-[10px] text-amber-700 font-semibold mt-1">
                    Elegí primero el rubro del prestador para cargar sus tipos de servicio.
                  </p>
                )}
              </div>
            </div>

            <div className="grid grid-cols-2 md:grid-cols-5 gap-3">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">Estado</label>
                <select
                  value={estado}
                  onChange={(e) => setEstado(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold"
                >
                  <option value="disponible">Disponible</option>
                  <option value="ocupado">Ocupado</option>
                  <option value="inactivo">Inactivo</option>
                </select>
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">Móviles</label>
                <input
                  type="number"
                  min="0"
                  value={unidadesDisponibles}
                  onChange={(e) => setUnidadesDisponibles(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold tabular-nums"
                />
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Calificación
                </label>
                <div className="relative">
                  <Star className="w-3.5 h-3.5 text-amber-500 absolute left-2.5 top-2.5" />
                  <input
                    type="number"
                    min="1"
                    max="5"
                    step="0.1"
                    value={calificacionPromedio}
                    onChange={(e) => setCalificacionPromedio(e.target.value)}
                    className="w-full pl-7 pr-2 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-semibold tabular-nums"
                  />
                </div>
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">Latitud</label>
                <input
                  type="text"
                  value={latitud}
                  onChange={(e) => setLatitud(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono"
                />
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">Longitud</label>
                <input
                  type="text"
                  value={longitud}
                  onChange={(e) => setLongitud(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono"
                />
              </div>
            </div>
          </div>

          {/* SECCIÓN 2: Usuario de Acceso */}
          <div className="space-y-4">
            <div className="flex items-center gap-2 pb-2 border-b border-slate-100">
              <User className="w-4 h-4 text-blue-600" />
              <h3 className="text-xs font-extrabold uppercase tracking-wider text-slate-800">
                2. Usuario de Acceso al Panel de Auxilio (rol: provedor_asistencia)
              </h3>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Nombre y Apellido del Responsable *
                </label>
                <input
                  type="text"
                  placeholder="Ej: Roberto Díaz"
                  value={usrNombre}
                  onChange={(e) => setUsrNombre(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                  required
                />
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Usuario de Login *
                </label>
                <input
                  type="text"
                  placeholder="Ej: auxilio_express"
                  value={usrUsername}
                  onChange={(e) => setUsrUsername(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm font-mono"
                  required
                />
              </div>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Email de Acceso *
                </label>
                <input
                  type="email"
                  placeholder="roberto@gruasexpress.com"
                  value={usrEmail}
                  onChange={(e) => setUsrEmail(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                  required
                />
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Teléfono Personal
                </label>
                <input
                  type="text"
                  placeholder="+54 11 ..."
                  value={usrTelefono}
                  onChange={(e) => setUsrTelefono(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                />
              </div>
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  {esEdicion ? 'Nueva Contraseña (opcional)' : 'Contraseña Inicial *'}
                </label>
                <div className="relative">
                  <Lock className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type={showPass ? 'text' : 'password'}
                    value={usrPassword}
                    onChange={(e) => setUsrPassword(e.target.value)}
                    placeholder={esEdicion ? 'Dejar vacío para mantener' : 'Mínimo 6 caracteres'}
                    className="w-full pl-8 pr-9 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm"
                    required={!esEdicion}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPass(!showPass)}
                    className="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
                  >
                    {showPass ? <EyeOff className="w-4 h-4" /> : <Eye className="w-4 h-4" />}
                  </button>
                </div>
              </div>
            </div>
          </div>

          <div className="flex justify-end gap-3 pt-2 border-t border-slate-100">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2.5 border border-slate-200 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="px-5 py-2.5 bg-blue-600 hover:bg-blue-700 text-white rounded-xl text-xs font-bold shadow-sm flex items-center gap-2"
            >
              <CheckCircle2 className="w-4 h-4" />
              {loading
                ? 'Guardando...'
                : esEdicion
                ? 'Guardar cambios'
                : 'Crear prestador y usuario'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
