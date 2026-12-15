import React, { useState } from 'react';
import { Tags, Plus, Pencil, Power, Trash2, X } from 'lucide-react';
import { api } from '../api';

const TIPO_BADGE = {
  taller: { label: 'Talleres', cls: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  prestador: { label: 'Prestadores SOS', cls: 'bg-red-50 text-red-700 border-red-200' },
  ambos: { label: 'Talleres y SOS', cls: 'bg-amber-50 text-amber-800 border-amber-200' },
};

export default function RubrosManager({
  currentUser,
  rubros = [],
  tipoVista = 'taller', // 'taller' | 'prestador'
  onChanged,
}) {
  const esPrestador = tipoVista === 'prestador';
  const [nombre, setNombre] = useState('');
  const [descripcion, setDescripcion] = useState('');
  const [tipo, setTipo] = useState(tipoVista);
  const [editandoId, setEditandoId] = useState(null);
  const [guardando, setGuardando] = useState(false);
  const [mensaje, setMensaje] = useState('');
  const [error, setError] = useState('');

  const rubrosVisibles = rubros.filter((r) => {
    const t = r.tipo || 'taller';
    return t === tipoVista || t === 'ambos';
  });

  const resetForm = () => {
    setEditandoId(null);
    setNombre('');
    setDescripcion('');
    setTipo(tipoVista);
  };

  const handleGuardar = async (e) => {
    e.preventDefault();
    setError('');
    setMensaje('');
    const nombreLimpio = nombre.trim();
    if (!nombreLimpio) {
      setError('Ingresá un nombre para el rubro.');
      return;
    }
    try {
      setGuardando(true);
      const payload = {
        admin_user_id: currentUser?.id,
        nombre: nombreLimpio,
        descripcion: descripcion.trim(),
        tipo,
      };
      const res = editandoId
        ? await api.updateRubro(editandoId, payload)
        : await api.addRubro({ ...payload, activo: true });
      if (res?.error) {
        setError(res.error);
        return;
      }
      setMensaje(res?.message || (editandoId ? 'Rubro actualizado.' : 'Rubro creado correctamente.'));
      resetForm();
      await onChanged?.();
    } catch (err) {
      console.error(err);
      setError('No se pudo guardar el rubro.');
    } finally {
      setGuardando(false);
    }
  };

  const handleToggleActivo = async (r) => {
    setError('');
    setMensaje('');
    try {
      const res = await api.updateRubro(r.id, {
        admin_user_id: currentUser?.id,
        activo: !r.activo,
      });
      if (res?.error) {
        setError(res.error);
        return;
      }
      setMensaje(`Rubro "${r.nombre}" ${!r.activo ? 'activado' : 'desactivado'}.`);
      await onChanged?.();
    } catch (err) {
      console.error(err);
      setError('No se pudo cambiar el estado del rubro.');
    }
  };

  const handleEliminar = async (r) => {
    setError('');
    setMensaje('');
    try {
      const res = await api.deleteRubro(r.id, currentUser?.id);
      if (res?.error) {
        setError(res.error);
        return;
      }
      setMensaje(res?.message || `Rubro "${r.nombre}" eliminado.`);
      if (editandoId === r.id) resetForm();
      await onChanged?.();
    } catch (err) {
      console.error(err);
      setError('No se pudo eliminar el rubro.');
    }
  };

  return (
    <div className="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm space-y-4">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-slate-100">
        <div>
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Tags className={`w-5 h-5 ${esPrestador ? 'text-red-600' : 'text-indigo-600'}`} />
            {esPrestador
              ? 'Clasificador de Rubros de Prestadores de Auxilio (SOS)'
              : 'Clasificador de Rubros de Talleres'}
          </h2>
          <p className="text-xs text-slate-500">
            {esPrestador
              ? 'Catálogo administrado por Super Admin. Se selecciona antes de cargar los tipos de servicio en el alta de prestadores SOS.'
              : 'Catálogo maestro administrado únicamente por Super Admin. Se selecciona antes de cargar la especialidad en el alta de talleres.'}
          </p>
        </div>
        <span className={`text-xs border px-3 py-1.5 rounded-xl font-semibold tabular-nums self-start sm:self-auto ${
          esPrestador ? 'bg-red-50 text-red-700 border-red-200' : 'bg-indigo-50 text-indigo-700 border-indigo-200'
        }`}>
          Activos: {rubrosVisibles.filter((r) => r.activo).length} / {rubrosVisibles.length}
        </span>
      </div>

      <form onSubmit={handleGuardar} className="grid grid-cols-1 md:grid-cols-12 gap-3 items-end bg-slate-50 border border-slate-200 rounded-xl p-3.5">
        <div className="md:col-span-3">
          <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
            {editandoId ? 'Modificar nombre *' : 'Nuevo rubro *'}
          </label>
          <input
            type="text"
            value={nombre}
            onChange={(e) => setNombre(e.target.value)}
            placeholder={esPrestador ? 'Ej: Rescate Pesado / Flotas' : 'Ej: Inyección Diesel, Detailing...'}
            maxLength={100}
            className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
            required
          />
        </div>
        <div className="md:col-span-4">
          <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
            Descripción breve (opcional)
          </label>
          <input
            type="text"
            value={descripcion}
            onChange={(e) => setDescripcion(e.target.value)}
            placeholder="Detalle de servicios cubiertos"
            maxLength={255}
            className="w-full px-3 py-2 bg-white border border-slate-300 rounded-xl text-xs font-medium focus:ring-2 focus:ring-indigo-500 focus:outline-none"
          />
        </div>
        <div className="md:col-span-2">
          <label className="block text-[11px] font-bold text-slate-700 uppercase mb-1">
            Aplica a
          </label>
          <select
            value={tipo}
            onChange={(e) => setTipo(e.target.value)}
            className="w-full px-2.5 py-2 bg-white border border-slate-300 rounded-xl text-xs font-semibold text-slate-700 focus:ring-2 focus:ring-indigo-500 focus:outline-none"
          >
            <option value={tipoVista}>
              {esPrestador ? 'Solo Prestadores' : 'Solo Talleres'}
            </option>
            <option value="ambos">Talleres y Prestadores</option>
          </select>
        </div>
        <div className="md:col-span-3 flex items-center gap-2">
          <button
            type="submit"
            disabled={guardando}
            className={`flex-1 inline-flex items-center justify-center gap-1.5 text-white px-3.5 py-2 rounded-xl text-xs font-semibold shadow-sm transition-colors disabled:opacity-60 ${
              esPrestador ? 'bg-red-600 hover:bg-red-700' : 'bg-indigo-600 hover:bg-indigo-700'
            }`}
          >
            <Plus className="w-3.5 h-3.5" />
            {guardando ? 'Guardando...' : (editandoId ? 'Guardar rubro' : 'Agregar rubro')}
          </button>
          {editandoId && (
            <button
              type="button"
              onClick={() => { resetForm(); setError(''); }}
              className="p-2 bg-white hover:bg-slate-100 text-slate-600 border border-slate-300 rounded-xl"
              title="Cancelar edición"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>
      </form>

      {mensaje && (
        <div className="p-3 bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold rounded-xl flex items-center justify-between">
          <span>✓ {mensaje}</span>
          <button onClick={() => setMensaje('')} className="text-emerald-600 hover:text-emerald-900 font-black">✕</button>
        </div>
      )}

      {error && (
        <div className="p-3 bg-rose-50 border border-rose-200 text-rose-700 text-xs font-bold rounded-xl flex items-center justify-between">
          <span>⚠ {error}</span>
          <button onClick={() => setError('')} className="text-rose-600 hover:text-rose-900 font-black">✕</button>
        </div>
      )}

      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
        {rubrosVisibles.map((r) => {
          const usoTotal = r.uso_count ?? ((r.talleres_count || 0) + (r.proveedores_count || 0));
          const tipoInfo = TIPO_BADGE[r.tipo || 'taller'] || TIPO_BADGE.taller;
          return (
            <div
              key={r.id}
              className={`border rounded-xl p-3.5 flex flex-col justify-between gap-2.5 transition-colors ${
                r.activo ? 'bg-white border-slate-200' : 'bg-slate-50 border-slate-200 opacity-75'
              }`}
            >
              <div>
                <div className="flex items-start justify-between gap-2">
                  <div className="font-bold text-slate-900 text-xs">{r.nombre}</div>
                  <div className="flex items-center gap-1 shrink-0">
                    {r.tipo === 'ambos' && (
                      <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full border ${tipoInfo.cls}`}>
                        Compartido
                      </span>
                    )}
                    <span className={`text-[10px] font-bold px-2 py-0.5 rounded-full uppercase ${
                      r.activo ? 'bg-emerald-100 text-emerald-800' : 'bg-slate-200 text-slate-600'
                    }`}>
                      {r.activo ? 'Activo' : 'Inactivo'}
                    </span>
                  </div>
                </div>
                {r.descripcion && (
                  <p className="text-[11px] text-slate-500 mt-1 leading-snug">{r.descripcion}</p>
                )}
              </div>

              <div className="flex items-center justify-between pt-2 border-t border-slate-100 gap-2">
                <span className="text-[11px] text-slate-500 font-semibold tabular-nums">
                  {esPrestador
                    ? `${r.proveedores_count || 0} prestador${(r.proveedores_count || 0) === 1 ? '' : 'es'}`
                    : `${r.talleres_count || 0} taller${(r.talleres_count || 0) === 1 ? '' : 'es'}`}
                  {r.tipo === 'ambos' && ` (${usoTotal} total)`}
                </span>
                <div className="flex items-center gap-1">
                  <button
                    type="button"
                    onClick={() => {
                      setError('');
                      setMensaje('');
                      setEditandoId(r.id);
                      setNombre(r.nombre);
                      setDescripcion(r.descripcion || '');
                      setTipo(r.tipo || tipoVista);
                    }}
                    className="px-2 py-1 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-lg text-[11px] font-semibold inline-flex items-center gap-1"
                  >
                    <Pencil className="w-3 h-3" /> Editar
                  </button>
                  <button
                    type="button"
                    onClick={() => handleToggleActivo(r)}
                    className={`px-2 py-1 rounded-lg text-[11px] font-semibold inline-flex items-center gap-1 ${
                      r.activo
                        ? 'bg-amber-50 hover:bg-amber-100 text-amber-800 border border-amber-200'
                        : 'bg-emerald-50 hover:bg-emerald-100 text-emerald-700 border border-emerald-200'
                    }`}
                  >
                    <Power className="w-3 h-3" /> {r.activo ? 'Desactivar' : 'Activar'}
                  </button>
                  <button
                    type="button"
                    onClick={() => handleEliminar(r)}
                    disabled={usoTotal > 0}
                    title={usoTotal > 0 ? 'Tiene registros asignados; no se puede eliminar' : 'Eliminar rubro'}
                    className={`p-1.5 rounded-lg text-[11px] font-semibold ${
                      usoTotal > 0
                        ? 'bg-slate-100 text-slate-300 cursor-not-allowed'
                        : 'bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200'
                    }`}
                  >
                    <Trash2 className="w-3 h-3" />
                  </button>
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
