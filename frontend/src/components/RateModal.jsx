import React, { useState } from 'react';
import { Star, MessageSquare, Award, X } from 'lucide-react';
import { api } from '../api';

export default function RateModal({ target, onClose, onSuccess }) {
  // target: { tipo: 'taller' | 'asistencia', id: number, nombre: string }
  const [puntuacion, setPuntuacion] = useState(5);
  const [comentario, setComentario] = useState('');
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    try {
      setLoading(true);
      await api.addCalificacion({
        taller_id: target?.tipo === 'taller' ? target.id : null,
        proveedor_id: target?.tipo === 'asistencia' ? target.id : null,
        tipo_entidad: target?.tipo || 'taller',
        puntuacion,
        comentario
      });
      if (onSuccess) onSuccess();
      onClose();
    } catch (err) {
      console.error(err);
      alert('Error al enviar la calificación.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-[2px] p-4 overflow-y-auto">
      <div className="bg-white rounded-2xl shadow-xl border border-slate-200 max-w-md w-full overflow-hidden">
        <div className="px-6 py-4 border-b border-slate-200 flex items-center justify-between">
          <div className="flex items-center gap-3">
            <div className="p-2 bg-amber-50 border border-amber-200 rounded-xl text-amber-500">
              <Star className="w-5 h-5 fill-amber-400" />
            </div>
            <div>
              <h2 className="text-lg font-bold text-slate-900">Calificar servicio</h2>
              <p className="text-xs text-slate-500">
                Compartí tu experiencia con la comunidad AutoHub
              </p>
            </div>
          </div>
          <button onClick={onClose} className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100 transition-colors">
            <X className="w-5 h-5" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div className="text-center pb-2">
            <span className="text-xs font-bold text-slate-500 uppercase tracking-wider block mb-1">
              Calificando a:
            </span>
            <div className="font-extrabold text-slate-800 text-lg">
              {target?.nombre || 'Proveedor del Servicio'}
            </div>
          </div>

          {/* Star selector */}
          <div className="flex justify-center gap-2 py-2">
            {[1, 2, 3, 4, 5].map((star) => (
              <button
                type="button"
                key={star}
                onClick={() => setPuntuacion(star)}
                className="p-1 transition-transform hover:scale-110 focus:outline-none"
              >
                <Star
                  className={`w-8 h-8 ${
                    star <= puntuacion
                      ? 'text-amber-400 fill-amber-400 drop-shadow'
                      : 'text-slate-300'
                  }`}
                />
              </button>
            ))}
          </div>
          <div className="text-center text-xs font-semibold text-amber-600">
            {puntuacion === 5 && '¡Excelente servicio! Muy recomendado'}
            {puntuacion === 4 && 'Muy bueno, conforme con el trabajo'}
            {puntuacion === 3 && 'Aceptable, con aspectos a mejorar'}
            {puntuacion === 2 && 'Regular, no cumplió expectativas'}
            {puntuacion === 1 && 'Malo, insatisfecho con la atención'}
          </div>

          <div>
            <label className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1">
              Comentario o Reseña
            </label>
            <textarea
              rows={3}
              value={comentario}
              onChange={(e) => setComentario(e.target.value)}
              placeholder="Contanos tu experiencia, tiempos de respuesta, trato y calidad..."
              className="w-full px-3 py-2 bg-slate-50 border border-slate-300 rounded-xl text-sm focus:ring-2 focus:ring-amber-500 focus:outline-none"
              required
            />
          </div>

          <div className="pt-2 flex gap-3">
            <button
              type="button"
              onClick={onClose}
              className="w-1/3 py-2.5 border border-slate-300 rounded-xl text-slate-700 font-semibold text-sm hover:bg-slate-50"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="w-2/3 py-2.5 bg-amber-500 hover:bg-amber-600 text-slate-950 font-bold rounded-xl text-sm shadow-md transition-all flex items-center justify-center gap-2"
            >
              {loading ? (
                <div className="w-4 h-4 border-2 border-slate-950 border-t-transparent rounded-full animate-spin" />
              ) : (
                'Publicar Calificación'
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
