import React, { useState, useEffect } from 'react';
import Navbar from './components/Navbar';
import AuthLandingView from './views/AuthLandingView';
import PropietarioView from './views/PropietarioView';
import AdminTallerView from './views/AdminTallerView';
import MecanicoView from './views/MecanicoView';
import AsistenciaView from './views/AsistenciaView';
import SuperAdminView from './views/SuperAdminView';
import ComparativaView from './views/ComparativaView';
import SosModal from './components/SosModal';
import LoginModal from './components/LoginModal';
import { api } from './api';
import { ShieldCheck, HeartHandshake } from 'lucide-react';

export default function App() {
  // Authentication State: Null by default unless already logged in via localStorage
  const [currentUser, setCurrentUser] = useState(() => {
    try {
      const saved = localStorage.getItem('autohub_user') || localStorage.getItem('carsos_user');
      return saved ? JSON.parse(saved) : null;
    } catch {
      return null;
    }
  });

  const [currentRole, setCurrentRole] = useState(() => {
    if (!currentUser) return 'login';
    return currentUser.rol === 'provedor_asistencia' ? 'asistencia' : (currentUser.rol || 'propietario');
  });

  const [showSosModal, setShowSosModal] = useState(false);
  const [showLoginModal, setShowLoginModal] = useState(false);
  const [vehiculos, setVehiculos] = useState([]);
  const [activeSosCount, setActiveSosCount] = useState(0);

  useEffect(() => {
    if (currentUser) {
      refreshVehiclesAndSos();
      const interval = setInterval(refreshVehiclesAndSos, 10000);
      return () => clearInterval(interval);
    }
  }, [currentUser]);

  const refreshVehiclesAndSos = async () => {
    if (!currentUser) return;
    try {
      const ownerId = currentUser.rol === 'propietario' ? currentUser.id : null;
      const [vData, aData] = await Promise.all([
        api.getVehiculos(ownerId),
        api.getAsistencias()
      ]);
      setVehiculos(vData);
      const active = aData.filter(a => ['solicitada', 'asignada', 'en_camino', 'en_lugar'].includes(a.estado));
      setActiveSosCount(active.length);
    } catch (err) {
      console.error('Error sincronizando estado general:', err);
    }
  };

  const handleLoginSuccess = (user) => {
    setCurrentUser(user);
    try {
      localStorage.setItem('autohub_user', JSON.stringify(user));
    } catch (e) {
      console.error(e);
    }

    // Auto-switch view strictly to the logged-in user's role
    if (user.rol === 'admin_taller') {
      setCurrentRole('admin_taller');
    } else if (user.rol === 'mecanico') {
      setCurrentRole('mecanico');
    } else if (user.rol === 'provedor_asistencia') {
      setCurrentRole('asistencia');
    } else if (user.rol === 'super_admin') {
      setCurrentRole('super_admin');
    } else {
      setCurrentRole('propietario');
    }
  };

  const handleLogout = () => {
    setCurrentUser(null);
    try {
      localStorage.removeItem('autohub_user');
      localStorage.removeItem('carsos_user');
    } catch (e) {
      console.error(e);
    }
    setCurrentRole('login');
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col font-sans text-slate-800">
      
      {/* Top Navigation Bar with Role Switcher & Login Status */}
      <Navbar
        currentRole={currentRole}
        onSelectRole={setCurrentRole}
        onOpenSos={() => setShowSosModal(true)}
        activeSosCount={activeSosCount}
        currentUser={currentUser}
        onOpenLogin={() => setShowLoginModal(true)}
        onLogout={handleLogout}
      />

      {/* Main Content Area - Protected by Authentication */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 pt-6">
        {!currentUser ? (
          currentRole === 'comparativa' ? (
            <ComparativaView />
          ) : (
            <AuthLandingView
              onLoginSuccess={handleLoginSuccess}
              onExploreCompetitors={() => setCurrentRole('comparativa')}
            />
          )
        ) : (
          <>
            {currentRole === 'propietario' && (
              <PropietarioView currentUser={currentUser} onOpenSos={() => setShowSosModal(true)} />
            )}
            {currentRole === 'admin_taller' && (
              <AdminTallerView currentUser={currentUser} />
            )}
            {currentRole === 'mecanico' && (
              <MecanicoView currentUser={currentUser} />
            )}
            {currentRole === 'asistencia' && (
              <AsistenciaView currentUser={currentUser} />
            )}
            {currentRole === 'super_admin' && (
              <SuperAdminView currentUser={currentUser} />
            )}
            {currentRole === 'comparativa' && (
              <ComparativaView />
            )}
          </>
        )}
      </main>

      {/* SOS Modal Accessible From Anywhere */}
      {showSosModal && (
        <SosModal
          vehiculos={vehiculos}
          onClose={() => setShowSosModal(false)}
          onSuccess={() => {
            refreshVehiclesAndSos();
          }}
        />
      )}

      {/* Login & Register Modal (when triggered via Navbar) */}
      <LoginModal
        isOpen={showLoginModal}
        onClose={() => setShowLoginModal(false)}
        onLoginSuccess={handleLoginSuccess}
      />

      {/* Footer */}
      <footer className="bg-slate-900 text-slate-400 border-t border-slate-800 py-10 mt-12 text-xs">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 md:grid-cols-4 gap-8 mb-8">
            <div className="md:col-span-2 space-y-3">
              <div className="flex items-center gap-2">
                <span className="text-xl font-black text-white">Car</span>
                <span className="text-xl font-black text-red-500">SOS</span>
                <span className="text-[10px] bg-red-950 text-red-400 font-extrabold px-1.5 py-0.5 rounded border border-red-800">
                  ACCESO PROTEGIDO
                </span>
              </div>
              <p className="text-slate-400 text-xs max-w-md leading-relaxed">
                Plataforma integral de gestión, mantenimiento preventivo y auxilio vehicular. Control de acceso por roles (RBAC) con datos segmentados por usuario.
              </p>
              <div className="flex items-center gap-2 text-slate-500 text-[11px]">
                <ShieldCheck className="w-4 h-4 text-emerald-500" />
                Base de datos local segura (SQLite con hash) y scripts para nube en <code>database/</code>.
              </div>
            </div>

            <div>
              <h4 className="font-bold text-white text-xs uppercase tracking-wider mb-3">Roles de Acceso</h4>
              <ul className="space-y-2 text-slate-400">
                <li>• Propietario de Vehículo</li>
                <li>• Administrador de Taller</li>
                <li>• Mecánico Especialista</li>
                <li>• Proveedor de Auxilio SOS</li>
                <li>• Super Administrador</li>
              </ul>
            </div>

            <div>
              <h4 className="font-bold text-white text-xs uppercase tracking-wider mb-3">Sesión Activa</h4>
              <div className="space-y-2">
                {currentUser ? (
                  <div className="text-slate-300">
                    <div>Logueado como: <strong className="text-white">{currentUser.nombre_completo}</strong></div>
                    <div className="text-[11px] text-blue-400">Rol: {currentUser.rol}</div>
                    <button 
                      onClick={handleLogout} 
                      className="mt-2 text-red-400 hover:text-red-300 font-bold block"
                    >
                      Cerrar Sesión
                    </button>
                  </div>
                ) : (
                  <div className="text-amber-400 font-semibold">
                    🔒 No autenticado. Iniciá sesión para acceder a tu panel.
                  </div>
                )}
              </div>
            </div>
          </div>

          <div className="pt-6 border-t border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4 text-[11px] text-slate-500">
            <div>
              © 2026 AutoHub Inc. Todos los derechos reservados.
            </div>
            <div className="flex items-center gap-4">
              <span className="flex items-center gap-1"><HeartHandshake className="w-3.5 h-3.5 text-red-500" /> Seguridad, Privacidad y Trazabilidad Vial</span>
            </div>
          </div>
        </div>
      </footer>

    </div>
  );
}
