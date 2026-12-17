import React from 'react';
import {
  Shield, Wrench, Truck, User, Building2, BarChart3,
  LogIn, LogOut, KeyRound, LifeBuoy, ArrowRight, Crown, FileText, MapPin
} from 'lucide-react';
import autohubIsotipo from '../assets/autohub-isotipo.png';
import autohubWordmark from '../assets/autohub-wordmark.png';

const ROLES = [
  { id: 'propietario', label: 'Mis vehículos', icon: User },
  { id: 'admin_taller', label: 'Gestión de taller', icon: Building2 },
  { id: 'mecanico', label: 'Taller en rampa', icon: Wrench },
  { id: 'asistencia', label: 'Central de auxilio', icon: Truck },
  { id: 'super_admin', label: 'Administración', icon: Shield },
  { id: 'planes', label: 'Planes', icon: Crown },
];

const PROPIETARIO_ROLES = [
  { id: 'propietario', label: 'Mis vehículos', icon: User },
  { id: 'propietario_presupuestos', label: 'Mis presupuestos', icon: FileText },
  { id: 'propietario_mapa', label: 'Mapa de servicios', icon: MapPin },
  { id: 'planes', label: 'Planes', icon: Crown },
];

const SUPER_ADMIN_ROLES = [
  { id: 'propietario', label: 'Mis vehículos', icon: User },
  { id: 'super_admin_estadisticas', label: 'Estadísticas', icon: BarChart3 },
  { id: 'super_admin_talleres', label: 'Talleres', icon: Building2 },
  { id: 'super_admin_prestadores', label: 'Prestadores de auxilio', icon: Truck },
  { id: 'planes', label: 'Planes', icon: Crown },
];

const ROLE_SUBTITLE = {
  propietario: 'Propietario',
  admin_taller: 'Admin de taller',
  mecanico: 'Mecánico',
  provedor_asistencia: 'Auxilio vial',
  proveedor_asistencia: 'Auxilio vial',
  super_admin: 'Administrador',
};

function getInitials(name = '') {
  const parts = name.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) return 'U';
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase();
}

export default function Navbar({
  currentRole,
  onSelectRole,
  onOpenSos,
  activeSosCount = 0,
  currentUser = null,
  onOpenLogin,
  onOpenProfile,
  onLogout
}) {
  const userRoleMapping = {
    propietario: 'propietario',
    admin_taller: 'admin_taller',
    mecanico: 'mecanico',
    provedor_asistencia: 'asistencia',
    proveedor_asistencia: 'asistencia',
    super_admin: 'super_admin_estadisticas',
  };

  const visibleRoles = currentUser
    ? (currentUser.rol === 'super_admin'
        ? SUPER_ADMIN_ROLES
        : currentUser.rol === 'propietario'
          ? PROPIETARIO_ROLES
          : ROLES.filter((r) => r.id === userRoleMapping[currentUser.rol]))
    : [];

  const homeRole = currentUser ? (userRoleMapping[currentUser.rol] || 'propietario') : 'login';

  return (
    <header className="sticky top-0 z-40 bg-white/95 backdrop-blur border-b border-slate-200 text-slate-900">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="flex items-center justify-between h-16 sm:h-[72px] gap-3">

          {/* Marca oficial AutoHub */}
          <button
            type="button"
            onClick={() => onSelectRole(homeRole)}
            className="flex items-center gap-2.5 text-left group focus:outline-none"
          >
            <img
              src={autohubIsotipo}
              alt="AutoHub"
              className="h-9 w-9 sm:h-10 sm:w-10 object-contain flex-shrink-0"
            />
            <div className="flex flex-col">
              <img
                src={autohubWordmark}
                alt="AutoHub"
                className="h-5 sm:h-6 w-auto object-contain object-left"
              />
              <span className="hidden md:block text-[11px] text-slate-500 font-medium leading-tight mt-0.5">
                Mantenimiento y auxilio vehicular
              </span>
            </div>
          </button>

          {/* Acciones de usuario y Asistencia SOS */}
          <div className="flex items-center gap-2 sm:gap-3">
            {currentUser ? (
              <div className="flex items-center gap-1.5 sm:gap-2 bg-slate-50 border border-slate-200 rounded-xl px-2 sm:px-2.5 py-1">
                <button
                  type="button"
                  onClick={onOpenProfile}
                  className="flex items-center gap-2 rounded-lg px-1.5 py-1 hover:bg-white transition-colors text-left"
                  title="Ver mi perfil"
                >
                  <div className="w-7 h-7 rounded-lg bg-slate-900 text-white text-[11px] font-bold flex items-center justify-center flex-shrink-0">
                    {getInitials(currentUser.nombre_completo)}
                  </div>
                  <div className="hidden sm:block pr-1">
                    <div className="text-xs font-semibold text-slate-900 truncate max-w-[130px] leading-tight">
                      {currentUser.nombre_completo}
                    </div>
                    <div className="text-[11px] text-slate-500 leading-tight">
                      {ROLE_SUBTITLE[currentUser.rol] || currentUser.rol}
                    </div>
                  </div>
                </button>

                <button
                  type="button"
                  onClick={onOpenProfile}
                  className="hidden md:inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg bg-white border border-slate-200 hover:border-blue-300 hover:text-blue-700 text-xs font-medium text-slate-700 transition-colors"
                >
                  <User className="w-3.5 h-3.5 text-blue-600" />
                  <span>Ver mi perfil</span>
                </button>

                <button
                  type="button"
                  onClick={onOpenProfile}
                  className="md:hidden p-1.5 text-slate-600 hover:text-blue-700 rounded-lg hover:bg-white transition-colors"
                  title="Ver mi perfil"
                  aria-label="Ver mi perfil"
                >
                  <User className="w-4 h-4" />
                </button>

                <button
                  type="button"
                  onClick={onOpenLogin}
                  className="p-1.5 text-slate-500 hover:text-slate-900 rounded-lg hover:bg-white transition-colors"
                  title="Cambiar de cuenta"
                  aria-label="Cambiar de cuenta"
                >
                  <KeyRound className="w-4 h-4" />
                </button>

                <button
                  type="button"
                  onClick={onLogout}
                  className="p-1.5 text-slate-500 hover:text-red-600 rounded-lg hover:bg-white transition-colors"
                  title="Cerrar sesión"
                  aria-label="Cerrar sesión"
                >
                  <LogOut className="w-4 h-4" />
                </button>
              </div>
            ) : (
              <button
                type="button"
                onClick={onOpenLogin}
                className="flex items-center gap-1.5 bg-slate-900 hover:bg-slate-800 text-white font-semibold text-xs px-3.5 py-2 rounded-xl transition-colors"
              >
                <LogIn className="w-3.5 h-3.5" />
                <span>Ingresar</span>
              </button>
            )}

            {/* Asistencia SOS */}
            <button
              type="button"
              onClick={onOpenSos}
              className="flex items-center gap-2 bg-red-600 hover:bg-red-700 text-white font-semibold px-3.5 sm:px-4 py-2 rounded-xl shadow-sm transition-colors active:scale-[0.98]"
            >
              <LifeBuoy className="w-4 h-4 flex-shrink-0" />
              <span className="text-xs sm:text-sm">Asistencia SOS</span>
              {activeSosCount > 0 && (
                <span className="bg-white text-red-700 text-[11px] font-bold px-1.5 py-0.5 rounded-full tabular-nums leading-none">
                  {activeSosCount}
                </span>
              )}
            </button>
          </div>
        </div>

        {/* Sub-barra de navegación */}
        <div className="flex items-center justify-between gap-2 pb-2.5 pt-2 border-t border-slate-100 overflow-x-auto no-scrollbar">
          <div className="flex items-center gap-1.5">
            {visibleRoles.map((role) => {
              const Icon = role.icon;
              const isActive = currentRole === role.id;
              return (
                <button
                  key={role.id}
                  type="button"
                  onClick={() => onSelectRole(role.id)}
                  className={`flex items-center gap-1.5 px-3 py-1.5 rounded-lg text-xs font-medium whitespace-nowrap transition-colors ${
                    isActive
                      ? 'bg-blue-50 text-blue-700 border border-blue-200 font-semibold'
                      : 'text-slate-600 hover:text-slate-900 hover:bg-slate-100 border border-transparent'
                  }`}
                >
                  <Icon className={`w-3.5 h-3.5 ${isActive ? 'text-blue-600' : 'text-slate-400'}`} />
                  <span>{role.label}</span>
                </button>
              );
            })}
          </div>

          {!currentUser && (
            <button
              type="button"
              onClick={onOpenLogin}
              className="text-xs font-medium text-blue-600 hover:text-blue-700 flex items-center gap-1 whitespace-nowrap ml-auto"
            >
              <span>Iniciá sesión para gestionar tus vehículos</span>
              <ArrowRight className="w-3.5 h-3.5" />
            </button>
          )}
        </div>
      </div>
    </header>
  );
}
