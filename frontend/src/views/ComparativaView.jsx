import React from 'react';
import { 
  Check, X, AlertTriangle, ShieldCheck, Zap, Layers, 
  TrendingUp, Users, Smartphone, FileSpreadsheet, Building2
} from 'lucide-react';

const COMPARATIVA_DATA = [
  {
    criterio: 'Historial Digital Centralizado',
    drivvo: true,
    aca: false,
    tallerApp: 'Solo en el taller',
    papel: false,
    carsos: true,
    detalle: 'AutoHub acompaña al vehículo toda su vida útil y es portable entre talleres.'
  },
  {
    criterio: 'Conexión Directa con Talleres Mecánicos',
    drivvo: false,
    aca: false,
    tallerApp: true,
    papel: false,
    carsos: true,
    detalle: 'Los talleres cargan diagnósticos y órdenes de trabajo digitales que actualizan el historial.'
  },
  {
    criterio: 'Solicitud de Asistencia y Auxilio Vial (SOS)',
    drivvo: false,
    aca: true,
    tallerApp: false,
    papel: false,
    carsos: true,
    detalle: 'Botón de emergencia con despacho inmediato por geolocalización y trazabilidad en vivo.'
  },
  {
    criterio: 'Solicitud y Gestión de Presupuestos',
    drivvo: false,
    aca: false,
    tallerApp: 'Interno',
    papel: 'Manual/Chat',
    carsos: true,
    detalle: 'El propietario solicita cotización a múltiples talleres y la acepta/rechaza online.'
  },
  {
    criterio: 'Órdenes de Trabajo & Control de Inventario',
    drivvo: false,
    aca: false,
    tallerApp: true,
    papel: false,
    carsos: true,
    detalle: 'Mecánicos imputan repuestos y avanzan etapas (Diagnóstico, Espera Repuestos, Finalizado).'
  },
  {
    criterio: 'Alertas Predictivas por Kilometraje',
    drivvo: true,
    aca: false,
    tallerApp: false,
    papel: false,
    carsos: true,
    detalle: 'Calcula automáticamente cuándo corresponde el próximo service según kilometraje cargado.'
  },
  {
    criterio: 'Calificación de Talleres y Auxilios',
    drivvo: false,
    aca: false,
    tallerApp: false,
    papel: false,
    carsos: true,
    detalle: 'Red de confianza auditada por Super Admin para asegurar excelencia en el servicio.'
  },
];

export default function ComparativaView() {
  return (
    <div className="space-y-8 pb-12">
      
      {/* Header Presentación Tesis */}
      <div className="bg-gradient-to-r from-slate-900 via-indigo-950 to-slate-900 text-white rounded-3xl p-6 sm:p-8 shadow-xl border border-indigo-900/40">
        <div className="flex items-center gap-3 mb-2">
          <span className="bg-indigo-500/20 text-indigo-300 text-xs font-bold px-3 py-1 rounded-full border border-indigo-500/30">
            Investigación de Mercado & Propuesta de Valor
          </span>
          <span className="text-xs text-slate-400">Proyecto de Tesis • Analista de Sistemas</span>
        </div>
        <h1 className="text-2xl sm:text-3xl font-black">
          Diferencial Competitivo: ¿Por qué AutoHub?
        </h1>
        <p className="text-sm text-slate-300 mt-2 max-w-3xl leading-relaxed">
          A diferencia de las soluciones aisladas existentes en el mercado argentino, <strong>AutoHub</strong> unifica en un solo ecosistema a los tres actores fundamentales de la vida del automotor: el <strong>Propietario</strong>, el <strong>Taller Mecánico</strong> y el <strong>Proveedor de Asistencia en Emergencias</strong>.
        </p>
      </div>

      {/* Matriz Comparativa */}
      <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm space-y-4">
        <h2 className="text-lg font-black text-slate-900">
          Matriz de Comparación con Soluciones del Mercado
        </h2>
        <p className="text-xs text-slate-500">
          Evaluación directa basada en el relevamiento de competidores (Drivvo, ACA Móvil, TallerApp y Métodos Tradicionales).
        </p>

        <div className="overflow-x-auto">
          <table className="w-full text-left text-xs">
            <thead className="bg-slate-50 border-b border-slate-200 text-slate-700 font-bold uppercase tracking-wider">
              <tr>
                <th className="p-3.5">Funcionalidad Clave</th>
                <th className="p-3.5 text-center">Drivvo</th>
                <th className="p-3.5 text-center">ACA Móvil</th>
                <th className="p-3.5 text-center">TallerApp</th>
                <th className="p-3.5 text-center">Papel / WhatsApp</th>
                <th className="p-3.5 text-center bg-blue-50 text-blue-900 font-black">AutoHub (Propuesta)</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {COMPARATIVA_DATA.map((row, idx) => (
                <tr key={idx} className="hover:bg-slate-50/50 transition-colors">
                  <td className="p-3.5 font-bold text-slate-800">
                    <div>{row.criterio}</div>
                    <div className="text-[11px] font-normal text-slate-500 mt-0.5">{row.detalle}</div>
                  </td>
                  
                  {/* Drivvo */}
                  <td className="p-3.5 text-center">
                    {row.drivvo === true ? (
                      <span className="inline-flex p-1 bg-emerald-100 text-emerald-700 rounded-full"><Check className="w-3.5 h-3.5" /></span>
                    ) : (
                      <span className="inline-flex p-1 bg-slate-100 text-slate-400 rounded-full"><X className="w-3.5 h-3.5" /></span>
                    )}
                  </td>

                  {/* ACA Movil */}
                  <td className="p-3.5 text-center">
                    {row.aca === true ? (
                      <span className="inline-flex p-1 bg-emerald-100 text-emerald-700 rounded-full"><Check className="w-3.5 h-3.5" /></span>
                    ) : (
                      <span className="inline-flex p-1 bg-slate-100 text-slate-400 rounded-full"><X className="w-3.5 h-3.5" /></span>
                    )}
                  </td>

                  {/* TallerApp */}
                  <td className="p-3.5 text-center">
                    {typeof row.tallerApp === 'string' ? (
                      <span className="text-[10px] bg-amber-50 text-amber-800 border border-amber-200 px-2 py-0.5 rounded font-medium">{row.tallerApp}</span>
                    ) : row.tallerApp ? (
                      <span className="inline-flex p-1 bg-emerald-100 text-emerald-700 rounded-full"><Check className="w-3.5 h-3.5" /></span>
                    ) : (
                      <span className="inline-flex p-1 bg-slate-100 text-slate-400 rounded-full"><X className="w-3.5 h-3.5" /></span>
                    )}
                  </td>

                  {/* Papel */}
                  <td className="p-3.5 text-center">
                    {typeof row.papel === 'string' ? (
                      <span className="text-[10px] bg-slate-100 text-slate-600 px-2 py-0.5 rounded font-medium">{row.papel}</span>
                    ) : row.papel ? (
                      <span className="inline-flex p-1 bg-emerald-100 text-emerald-700 rounded-full"><Check className="w-3.5 h-3.5" /></span>
                    ) : (
                      <span className="inline-flex p-1 bg-slate-100 text-slate-400 rounded-full"><X className="w-3.5 h-3.5" /></span>
                    )}
                  </td>

                  {/* AutoHub */}
                  <td className="p-3.5 text-center bg-blue-50/70 border-x border-blue-200">
                    <span className="inline-flex items-center gap-1 px-2.5 py-1 bg-blue-600 text-white rounded-xl font-black text-[11px] shadow-sm">
                      <Check className="w-3.5 h-3.5" /> 100% Integrado
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      {/* Los 3 Pilares del Ecosistema */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm flex flex-col justify-between">
          <div>
            <div className="w-12 h-12 bg-blue-100 text-blue-600 rounded-2xl flex items-center justify-center font-black mb-4">
              <Smartphone className="w-6 h-6" />
            </div>
            <h3 className="font-black text-slate-900 text-lg mb-2">Para el Propietario</h3>
            <p className="text-xs text-slate-600 leading-relaxed">
              Elimina los comprobantes en papel que se extravían. Toda la historia clínica del vehículo en la palma de la mano, alertas automáticas para no olvidar mantenimientos críticos y auxilio inmediato ante una panne.
            </p>
          </div>
          <div className="mt-4 pt-3 border-t border-slate-100 text-xs font-bold text-blue-600">
            Valor de reventa protegido con historial demostrable.
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm flex flex-col justify-between">
          <div>
            <div className="w-12 h-12 bg-indigo-100 text-indigo-600 rounded-2xl flex items-center justify-center font-black mb-4">
              <Building2 className="w-6 h-6" />
            </div>
            <h3 className="font-black text-slate-900 text-lg mb-2">Para el Taller Mecánico</h3>
            <p className="text-xs text-slate-600 leading-relaxed">
              Digitaliza la atención a clientes, emisión de presupuestos y órdenes de trabajo. Reduce tiempos muertos y fideliza clientes al registrar directamente los servicios realizados en su historial oficial.
            </p>
          </div>
          <div className="mt-4 pt-3 border-t border-slate-100 text-xs font-bold text-indigo-600">
            Fidelización y control de inventario de repuestos.
          </div>
        </div>

        <div className="bg-white border border-slate-200 rounded-3xl p-6 shadow-sm flex flex-col justify-between">
          <div>
            <div className="w-12 h-12 bg-red-100 text-red-600 rounded-2xl flex items-center justify-center font-black mb-4">
              <Zap className="w-6 h-6" />
            </div>
            <h3 className="font-black text-slate-900 text-lg mb-2">Para el Auxilio Vial</h3>
            <p className="text-xs text-slate-600 leading-relaxed">
              Despacho centralizado de solicitudes de grúa, puente de batería, gomería y combustible. Conexión de geolocalización exacta del conductor varado con el móvil de auxilio más cercano.
            </p>
          </div>
          <div className="mt-4 pt-3 border-t border-slate-100 text-xs font-bold text-red-600">
            Respuesta en minutos con trazabilidad en vivo.
          </div>
        </div>
      </div>

    </div>
  );
}
