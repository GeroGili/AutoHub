import React, { useEffect, useState } from 'react';
import {
  Building2, User, Mail, Phone, MapPin, FileText, Clock, Star,
  Lock, Eye, EyeOff, Navigation, CheckCircle2, X, Wrench, Tags
} from 'lucide-react';
import { api } from '../api';
import { buscarCoordenadasPorDireccion } from '../config/mapbox';

export default function CrearTallerModal({ tallerEditar = null, rubrosIniciales = null, onClose, onSuccess }) {
  const esEdicion = Boolean(tallerEditar);
  const adminPrevio = tallerEditar?.admin_usuario || null;

  // Catálogo de rubros administrados por Super Admin
  const [rubros, setRubros] = useState(Array.isArray(rubrosIniciales) ? rubrosIniciales : []);
  const [loadingRubros, setLoadingRubros] = useState(!Array.isArray(rubrosIniciales));

  // Campos de la tabla public.talleres
  const [nombre, setNombre] = useState(tallerEditar?.nombre || '');
  const [cuit, setCuit] = useState(tallerEditar?.cuit || '');
  const [rubroId, setRubroId] = useState(
    tallerEditar?.rubro_id != null ? String(tallerEditar.rubro_id) : ''
  );
  const [especialidad, setEspecialidad] = useState(
    tallerEditar?.especialidad || ''
  );
  const [direccion, setDireccion] = useState(tallerEditar?.direccion || '');
  const [telefono, setTelefono] = useState(tallerEditar?.telefono || '');
  const [email, setEmail] = useState(tallerEditar?.email || '');
  const [horarioAtencion, setHorarioAtencion] = useState(
    tallerEditar?.horario_atencion || 'Lun a Vie 08:00 - 18:30 / Sáb 08:30 - 13:00'
  );
  const [estado, setEstado] = useState(tallerEditar?.estado || 'aprobado');
  const [calificacionPromedio, setCalificacionPromedio] = useState(
    tallerEditar?.calificacion_promedio != null ? String(tallerEditar.calificacion_promedio) : '4.9'
  );
  const [totalCalificaciones, setTotalCalificaciones] = useState(
    tallerEditar?.total_calificaciones != null ? String(tallerEditar.total_calificaciones) : '0'
  );
  const [latitud, setLatitud] = useState(
    tallerEditar?.latitud != null ? String(tallerEditar.latitud) : '-34.594200'
  );
  const [longitud, setLongitud] = useState(
    tallerEditar?.longitud != null ? String(tallerEditar.longitud) : '-58.468200'
  );
  const [buscandoCoord, setBuscandoCoord] = useState(false);

  // Campos del Usuario Administrador del Taller (tabla public.users)
  const [adminNombre, setAdminNombre] = useState(adminPrevio?.nombre_completo || '');
  const [adminUsername, setAdminUsername] = useState(adminPrevio?.username || '');
  const [adminEmail, setAdminEmail] = useState(adminPrevio?.email || '');
  const [adminTelefono, setAdminTelefono] = useState(adminPrevio?.telefono || '');
  const [adminPassword, setAdminPassword] = useState(esEdicion ? '' : 'autohub123');
  const [showPass, setShowPass] = useState(false);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    let mounted = true;
    const cargarRubros = async () => {
      try {
        const data = await api.getRubros(false, 'taller');
        if (mounted && Array.isArray(data)) {
          setRubros(data);
        }
      } catch (err) {
        console.error('Error cargando rubros:', err);
      } finally {
        if (mounted) setLoadingRubros(false);
      }
    };
    cargarRubros();
    return () => { mounted = false; };
  }, []);

  const rubrosDisponibles = rubros.filter((r) => {
    const t = r.tipo || 'taller';
    const aplica = t === 'taller' || t === 'ambos';
    return aplica && (r.activo || (esEdicion && String(r.id) === String(rubroId)));
  });
  const rubroSeleccionado = rubrosDisponibles.find((r) => String(r.id) === String(rubroId)) || null;

  const geocodificarDireccion = async () => {
    if (!direccion.trim()) {
      setError('Escribí primero la dirección del taller para buscar sus coordenadas.');
      return;
    }
    setError('');
    setBuscandoCoord(true);
    try {
      const resultado = await buscarCoordenadasPorDireccion(direccion.trim());
      if (resultado) {
        setLatitud(resultado.lat.toFixed(6));
        setLongitud(resultado.lng.toFixed(6));
      } else {
        setError('No se encontraron coordenadas exactas para esa dirección. Podés ingresarlas manualmente.');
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
      setError('Debés seleccionar un rubro antes de cargar la especialidad.');
      return;
    }
    if (!especialidad.trim()) {
      setError('La especialidad del taller es obligatoria.');
      return;
    }

    try {
      setLoading(true);
      const payload = {
        nombre,
        direccion,
        telefono,
        email,
        cuit,
        rubro_id: parseInt(rubroId, 10),
        especialidad: especialidad.trim(),
        estado,
        calificacion_promedio: parseFloat(calificacionPromedio),
        total_calificaciones: parseInt(totalCalificaciones, 10) || 0,
        horario_atencion: horarioAtencion,
        latitud: parseFloat(latitud),
        longitud: parseFloat(longitud),
        admin_usuario: {
          nombre_completo: adminNombre,
          username: adminUsername,
          email: adminEmail,
          telefono: adminTelefono || telefono,
          password: adminPassword,
        },
      };

      const res = esEdicion
        ? await api.updateTaller(tallerEditar.id, payload)
        : await api.addTaller(payload);

      if (res.error) {
        setError(res.error);
        return;
      }

      onSuccess?.(res);
    } catch (err) {
      console.error(err);
      setError('Error de conexión al intentar guardar el taller.');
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
            <div className="w-10 h-10 rounded-xl bg-blue-50 border border-blue-200 flex items-center justify-center text-blue-600">
              <Building2 className="w-5 h-5" />
            </div>
            <div>
              <span className="text-xs font-medium text-blue-700">
                {esEdicion ? 'Edición de taller' : 'Alta de taller'}
              </span>
              <h2 className="text-lg font-bold text-slate-900 leading-tight">
                {esEdicion ? `Modificar taller: ${tallerEditar.nombre}` : 'Nuevo taller y usuario administrador'}
              </h2>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="text-slate-400 hover:text-slate-700 p-1.5 rounded-lg hover:bg-slate-100 transition-colors"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-6 max-h-[82vh] overflow-y-auto">
          {error && (
            <div className="p-3.5 bg-red-50 border border-red-200 text-red-700 text-xs font-bold rounded-xl">
              {error}
            </div>
          )}

          {/* SECCIÓN 1: DATOS DEL TALLER MECÁNICO */}
          <div className="space-y-4">
            <div className="flex items-center gap-2 pb-2 border-b border-slate-200">
              <Wrench className="w-4 h-4 text-indigo-600" />
              <h3 className="text-xs font-black uppercase tracking-wider text-slate-800">
                1. Datos del Establecimiento (Tabla Talleres)
              </h3>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
              <div className="sm:col-span-2">
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Nombre del Taller *
                </label>
                <input
                  type="text"
                  value={nombre}
                  onChange={(e) => setNombre(e.target.value)}
                  placeholder="Ej: Taller Mecánico San Martín"
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  CUIT *
                </label>
                <input
                  type="text"
                  value={cuit}
                  onChange={(e) => setCuit(e.target.value)}
                  placeholder="Ej: 30-71458921-8"
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono font-semibold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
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
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-semibold text-slate-800 focus:ring-2 focus:ring-indigo-500 focus:outline-none disabled:bg-slate-100"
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
                  Especialidad *
                </label>
                <input
                  type="text"
                  value={especialidad}
                  onChange={(e) => setEspecialidad(e.target.value)}
                  disabled={!rubroId}
                  placeholder={
                    rubroSeleccionado
                      ? `Especialidad dentro de ${rubroSeleccionado.nombre}`
                      : 'Seleccioná primero un rubro para habilitar'
                  }
                  className={`w-full px-3 py-2 border rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none ${
                    rubroId
                      ? 'bg-slate-50 border-slate-300 text-slate-900'
                      : 'bg-slate-100 border-slate-200 text-slate-400 cursor-not-allowed'
                  }`}
                  required
                />
                {!rubroId && (
                  <p className="text-[10px] text-amber-700 font-semibold mt-1">
                    Elegí primero el rubro del taller para cargar su especialidad.
                  </p>
                )}
              </div>
            </div>

            <div>
              <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                Horario de Atención *
              </label>
              <div className="relative">
                <Clock className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                <input
                  type="text"
                  value={horarioAtencion}
                  onChange={(e) => setHorarioAtencion(e.target.value)}
                  placeholder="Lun a Vie 08:00 - 18:30 / Sáb 08:30 - 13:00"
                  className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Teléfono del Taller *
                </label>
                <div className="relative">
                  <Phone className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="text"
                    value={telefono}
                    onChange={(e) => setTelefono(e.target.value)}
                    placeholder="+54 11 4522-8900"
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Email Institucional *
                </label>
                <div className="relative">
                  <Mail className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="contacto@taller.com.ar"
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Estado Inicial
                </label>
                <select
                  value={estado}
                  onChange={(e) => setEstado(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-bold text-slate-800 focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                >
                  <option value="aprobado">Aprobado (Activo)</option>
                  <option value="pendiente">Pendiente</option>
                  <option value="suspendido">Suspendido</option>
                </select>
              </div>
            </div>

            {/* Dirección + Coordenadas y Calificación */}
            <div className="grid grid-cols-1 sm:grid-cols-12 gap-3.5">
              <div className="sm:col-span-6">
                <div className="flex items-center justify-between mb-1">
                  <label className="text-[11px] font-bold text-slate-700 uppercase">
                    Dirección Postal *
                  </label>
                  <button
                    type="button"
                    onClick={geocodificarDireccion}
                    disabled={buscandoCoord}
                    className="text-[11px] font-bold text-indigo-600 hover:underline flex items-center gap-1 disabled:opacity-50"
                  >
                    <Navigation className="w-3 h-3" />
                    {buscandoCoord ? 'Buscando...' : 'Autocompletar Lat/Lng'}
                  </button>
                </div>
                <div className="relative">
                  <MapPin className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type="text"
                    value={direccion}
                    onChange={(e) => setDireccion(e.target.value)}
                    placeholder="Ej: Av. San Martín 2850, CABA"
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                    required
                  />
                </div>
              </div>

              <div className="sm:col-span-3">
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Latitud
                </label>
                <input
                  type="number"
                  step="any"
                  value={latitud}
                  onChange={(e) => setLatitud(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required
                />
              </div>

              <div className="sm:col-span-3">
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Longitud
                </label>
                <input
                  type="number"
                  step="any"
                  value={longitud}
                  onChange={(e) => setLongitud(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-mono focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required
                />
              </div>
            </div>

            {/* Calificación promedio y total calificaciones (editables) */}
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Calificación Promedio (1.0 a 5.0)
                </label>
                <div className="relative">
                  <Star className="w-3.5 h-3.5 text-amber-500 absolute left-3 top-2.5" />
                  <input
                    type="number"
                    step="0.1"
                    min="1"
                    max="5"
                    value={calificacionPromedio}
                    onChange={(e) => setCalificacionPromedio(e.target.value)}
                    className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-bold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                    required
                  />
                </div>
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Total de Calificaciones Iniciales
                </label>
                <input
                  type="number"
                  min="0"
                  step="1"
                  value={totalCalificaciones}
                  onChange={(e) => setTotalCalificaciones(e.target.value)}
                  className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-xs font-bold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required
                />
              </div>
            </div>
          </div>

          {/* SECCIÓN 2: USUARIO ADMINISTRADOR ASIGNADO AL TALLER */}
          <div className="bg-indigo-50/60 border border-indigo-200/80 rounded-2xl p-4 space-y-4">
            <div className="flex items-center justify-between pb-2 border-b border-indigo-200/70">
              <div className="flex items-center gap-2">
                <User className="w-4 h-4 text-indigo-600" />
                <h3 className="text-xs font-black uppercase tracking-wider text-indigo-950">
                  {esEdicion && !adminPrevio
                    ? '2. Asignar Usuario Administrador (Opcional)'
                    : '2. Usuario Administrador Asignado a este Taller'}
                </h3>
              </div>
              <span className="text-[10px] font-bold bg-indigo-100 text-indigo-700 px-2 py-0.5 rounded-full">
                Rol: admin_taller
              </span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Nombre y Apellido del Responsable {(!esEdicion || adminPrevio) ? '*' : ''}
                </label>
                <input
                  type="text"
                  value={adminNombre}
                  onChange={(e) => setAdminNombre(e.target.value)}
                  placeholder="Ej: Martín Rodríguez"
                  className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required={!esEdicion || Boolean(adminPrevio)}
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Nombre de Usuario (Username) {(!esEdicion || adminPrevio) ? '*' : ''}
                </label>
                <input
                  type="text"
                  value={adminUsername}
                  onChange={(e) => setAdminUsername(e.target.value)}
                  placeholder="Ej: admin_sanmartin"
                  className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-mono font-semibold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required={!esEdicion || Boolean(adminPrevio)}
                />
              </div>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3.5">
              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Email de Inicio de Sesión {(!esEdicion || adminPrevio) ? '*' : ''}
                </label>
                <input
                  type="email"
                  value={adminEmail}
                  onChange={(e) => setAdminEmail(e.target.value)}
                  placeholder="martin@tallersanmartin.com.ar"
                  className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                  required={!esEdicion || Boolean(adminPrevio)}
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  Teléfono del Admin (Opcional)
                </label>
                <input
                  type="text"
                  value={adminTelefono}
                  onChange={(e) => setAdminTelefono(e.target.value)}
                  placeholder="Usa el del taller si queda vacío"
                  className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                />
              </div>

              <div>
                <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
                  {esEdicion ? 'Nueva Contraseña (Opcional)' : 'Contraseña Inicial *'}
                </label>
                <div className="relative">
                  <Lock className="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
                  <input
                    type={showPass ? 'text' : 'password'}
                    value={adminPassword}
                    onChange={(e) => setAdminPassword(e.target.value)}
                    placeholder={esEdicion ? 'Dejar vacío para no cambiar' : 'Contraseña de acceso'}
                    className="w-full pl-8 pr-9 py-2 bg-white border border-slate-300 rounded-xl text-xs font-semibold focus:ring-2 focus:ring-indigo-500 focus:outline-none"
                    required={!esEdicion}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPass(!showPass)}
                    className="absolute right-2.5 top-2.5 text-slate-400 hover:text-slate-600"
                  >
                    {showPass ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                  </button>
                </div>
              </div>
            </div>
          </div>

          {/* Botones de Acción */}
          <div className="flex items-center justify-end gap-3 pt-2 border-t border-slate-200">
            <button
              type="button"
              onClick={onClose}
              className="px-5 py-2.5 border border-slate-300 rounded-xl text-xs font-bold text-slate-700 hover:bg-slate-100 transition-colors"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="px-6 py-2.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-xl text-xs font-black shadow-lg shadow-indigo-600/30 transition-all flex items-center gap-2 disabled:opacity-50"
            >
              {loading ? (
                <div className="w-4 h-4 border-2 border-white border-t-transparent rounded-full animate-spin" />
              ) : (
                <>
                  <CheckCircle2 className="w-4 h-4" />
                  {esEdicion ? 'Guardar Cambios' : 'Crear Taller y Generar Admin'}
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
