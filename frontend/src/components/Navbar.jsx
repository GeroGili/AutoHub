import React from 'react';
import { 
  Shield, Wrench, Truck, User, Building2, BarChart3, 
  AlertOctagon, LogIn, LogOut, KeyRound, Sparkles 
} from 'lucide-react';

const ROLES = [
  { id: 'propietario', label: 'Propietario', icon: User, desc: 'Juan Pérez' },
  { id: 'admin_taller', label: 'Admin Taller', icon: Building2, desc: 'Taller San Martín' },
  { id: 'mecanico', label: 'Mecánico', icon: Wrench, desc: 'Lucas Gómez' },
  { id: 'asistencia', label: 'Asistencia SOS', icon: Truck, desc: 'Grúas 24hs' },
  { id: 'super_admin', label: 'Super Admin', icon: Shield, desc: 'Control Global' },
  { id: 'comparativa', label: 'Competidores', icon: BarChart3, desc: 'Diferencial Tesis' },
];

export default function Navbar({ 
  currentRole, 
  onSelectRole, 
  onOpenSos, 
  activeSosCount = 0,
  currentUser = null,
  onOpenLogin,
  onLogout
}) {
  return (
    <header className="sticky top-0 z-40 bg-slate-900/95 backdrop-blur-md border-b border-slate-800 text-white shadow-xl">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-20">
          
          {/* Brand Logo */}
          <div className="flex items-center gap-3 cursor-pointer" onClick={() => onSelectRole('propietario')}>
            <div className="relative">
              <div className="w-11 h-11 rounded-2xl bg-gradient-to-tr from-blue-600 via-indigo-600 to-amber-500 flex items-center justify-center shadow-lg shadow-blue-600/30">
                <AlertOctagon className="w-6 h-6 text-white" />
              </div>
              <span className="absolute -top-1 -right-1 flex h-3 w-3">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-blue-400 opacity-75"></span>
                <span className="relative inline-flex rounded-full h-3 w-3 bg-blue-500"></span>
              </span>
            </div>
            <div>
              <div className="flex items-center gap-1.5">
                <span className="text-2xl font-black tracking-tight text-white">Auto</span>
                <span className="text-2xl font-black tracking-tight text-blue-500">Hub</span>
                <span className="text-[10px] bg-blue-950/80 text-blue-400 border border-blue-800/60 font-extrabold px-1.5 py-0.5 rounded ml-1">
                  PRO
                </span>
              </div>
              <p className="text-[11px] text-slate-400 font-medium tracking-wide">
                Historial, Mantenimiento & Auxilio Vial
              </p>
            </div>
          </div>

          {/* Right Action buttons: User / Login & SOS Button */}
          <div className="flex items-center gap-3">
            
            {/* User Profile / Login status */}
            {currentUser ? (
              <div className="flex items-center gap-2 bg-slate-800/90 border border-slate-700/80 rounded-2xl px-3 py-1.5">
                <img 
                  src={currentUser.avatar || "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=80"} 
                  alt={currentUser.nombre_completo}
                  className="w-8 h-8 rounded-xl object-cover border border-slate-600"
                />
                <div className="hidden sm:block text-left pr-1">
                  <div className="text-xs font-bold text-white truncate max-w-[130px]">
                    {currentUser.nombre_completo}
                  </div>
                  <div className="text-[10px] text-blue-400 font-semibold uppercase tracking-wider">
                    {currentUser.rol.replace('_', ' ')}
                  </div>
                </div>
                <button
                  onClick={onOpenLogin}
                  className="p-1.5 text-slate-400 hover:text-white rounded-lg hover:bg-slate-700 transition-colors"
                  title="Cambiar Usuario / Iniciar Sesión"
                >
                  <KeyRound className="w-4 h-4 text-amber-400" />
                </button>
                <button
                  onClick={onLogout}
                  className="p-1.5 text-slate-400 hover:text-red-400 rounded-lg hover:bg-slate-700 transition-colors"
                  title="Cerrar Sesión"
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </div>
            ) : (
              <button
                onClick={onOpenLogin}
                className="flex items-center gap-1.5 bg-slate-800 hover:bg-slate-700 text-white font-bold text-xs px-3.5 py-2.5 rounded-xl border border-slate-700 transition-colors"
              >
                <LogIn className="w-4 h-4 text-blue-400" />
                <span>Ingresar</span>
              </button>
            )}

            {/* Quick SOS Trigger Button */}
            <button
              onClick={onOpenSos}
              className="relative group flex items-center gap-2 bg-gradient-to-r from-red-600 via-red-500 to-rose-600 hover:from-red-700 hover:to-rose-700 text-white font-extrabold px-4 py-2.5 rounded-xl shadow-lg shadow-red-600/40 transition-all transform active:scale-95"
            >
              <span className="relative flex h-2.5 w-2.5">
                <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-white opacity-90"></span>
                <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-white"></span>
              </span>
              <span className="text-xs sm:text-sm tracking-wide">¡BOTÓN SOS!</span>
              {activeSosCount > 0 && (
                <span className="bg-white text-red-700 text-[11px] font-black px-1.5 py-0.2 rounded-full">
                  {activeSosCount}
                </span>
              )}
            </button>
          </div>

        </div>

        {/* Navigation Bar - Filtered strictly by User Role */}
        <div className="flex items-center justify-between gap-1.5 pb-3 overflow-x-auto no-scrollbar border-t border-slate-800/80 pt-2.5">
          <div className="flex items-center gap-2">
            <span className="text-[10px] uppercase font-bold text-slate-400 tracking-wider mr-1 hidden md:inline">
              {currentUser ? 'Tu Panel Autorizado:' : 'Acceso Público:'}
            </span>
            {(() => {
              const userRoleMapping = {
                'propietario': 'propietario',
                'admin_taller': 'admin_taller',
                'mecanico': 'mecanico',
                'provedor_asistencia': 'asistencia',
                'super_admin': 'super_admin'
              };

              const visibleRoles = currentUser
                ? (currentUser.rol === 'super_admin'
                    ? ROLES
                    : ROLES.filter(r => r.id === userRoleMapping[currentUser.rol] || r.id === 'comparativa'))
                : ROLES.filter(r => r.id === 'comparativa');

              return visibleRoles.map((role) => {
                const Icon = role.icon;
                const isActive = currentRole === role.id;
                return (
                  <button
                    key={role.id}
                    onClick={() => onSelectRole(role.id)}
                    className={`flex items-center gap-2 px-3.5 py-1.5 rounded-xl text-xs font-semibold whitespace-nowrap transition-all ${
                      isActive
                        ? 'bg-blue-600 text-white shadow-md shadow-blue-600/30 ring-1 ring-blue-400/30'
                        : 'text-slate-300 hover:text-white hover:bg-slate-800/70'
                    }`}
                  >
                    <Icon className={`w-3.5 h-3.5 ${isActive ? 'text-white' : 'text-slate-400'}`} />
                    <span>{role.label}</span>
                    <span className={`text-[10px] hidden sm:inline ${isActive ? 'text-blue-100' : 'text-slate-500'}`}>
                      ({role.desc})
                    </span>
                  </button>
                );
              });
            })()}
          </div>

          {!currentUser && (
            <button
              onClick={onOpenLogin}
              className="text-[11px] font-bold text-amber-400 hover:text-amber-300 flex items-center gap-1 ml-auto"
            >
              🔒 Iniciar Sesión para ver tus autos y talleres →
            </button>
          )}
        </div>

      </div>
    </header>
  );
}
