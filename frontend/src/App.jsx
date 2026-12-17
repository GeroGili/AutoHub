import React, { useState, useEffect } from 'react';
import Navbar from './components/Navbar';
import AuthLandingView from './views/AuthLandingView';
import PropietarioView from './views/PropietarioView';
import AdminTallerView from './views/AdminTallerView';
import MecanicoView from './views/MecanicoView';
import AsistenciaView from './views/AsistenciaView';
import SuperAdminView from './views/SuperAdminView';
import PlanesView from './views/PlanesView';
import SosModal from './components/SosModal';
import LoginModal from './components/LoginModal';
import PerfilModal from './components/PerfilModal';
import { api } from './api';
import { ShieldCheck, HeartHandshake, Lock } from 'lucide-react';
import autohubIsotipo from './assets/autohub-isotipo.png';

export default function App() {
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
    if (currentUser.rol === 'provedor_asistencia' || currentUser.rol === 'proveedor_asistencia') {
      return 'asistencia';
    }
    if (currentUser.rol === 'super_admin') {
      return 'super_admin_estadisticas';
    }
    return currentUser.rol || 'propietario';
  });

  const [showSosModal, setShowSosModal] = useState(false);
  const [sosVehiculoId, setSosVehiculoId] = useState(null);
  const [showLoginModal, setShowLoginModal] = useState(false);
  const [showProfileModal, setShowProfileModal] = useState(false);
  const [vehiculos, setVehiculos] = useState([]);
  const [activeSosCount, setActiveSosCount] = useState(0);
  const [sosRefreshKey, setSosRefreshKey] = useState(0);
  const [mpReturnNotice, setMpReturnNotice] = useState(null);

  useEffect(() => {
    if (!currentUser?.id || currentUser.rol !== 'propietario') return;
    const params = new URLSearchParams(window.location.search);
    const mpStatus = params.get('mp_status');
    const pagoId = params.get('pago_id');
    const orderId = params.get('order_id') || params.get('id');
    const externalRef = params.get('external_reference');
    if (!mpStatus && !pagoId && !orderId) return;

    window.history.replaceState({}, '', window.location.pathname);
    setCurrentRole('planes');

    if (mpStatus === 'failure' && !pagoId && !orderId) {
      setMpReturnNotice({
        tipo: 'error',
        mensaje: 'El pago en Mercado Pago fue rechazado o cancelado. Podés intentar nuevamente.',
      });
      return;
    }

    api.confirmarOrdenMercadoPago({
      pago_id: pagoId ? Number(pagoId) : null,
      order_id: orderId || null,
      external_reference: externalRef || null,
      usuario_id: currentUser.id,
    })
      .then((res) => {
        if (res?.success && res?.user) {
          handleProfileUpdated(res.user);
          setMpReturnNotice({
            tipo: 'success',
            mensaje: `¡Pago confirmado por Mercado Pago! Ya tenés activo el Plan ${res.user.suscripcion?.nombre || ''}.`,
          });
        } else if (res?.estado === 'en_proceso') {
          setMpReturnNotice({
            tipo: 'info',
            mensaje: 'Tu pago está pendiente de acreditación en Mercado Pago. Cuando se acredite se activará automáticamente.',
          });
        } else {
          setMpReturnNotice({
            tipo: 'error',
            mensaje: res?.error || 'El pago no fue aprobado en Mercado Pago.',
          });
        }
      })
      .catch(() => {
        setMpReturnNotice({
          tipo: 'error',
          mensaje: 'No pudimos verificar el estado del pago al regresar de Mercado Pago.',
        });
      });
  }, [currentUser?.id]);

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

  const openSosModal = (vehiculoOrId = null) => {
    let targetId = null;
    if (vehiculoOrId && typeof vehiculoOrId === 'object' && 'id' in vehiculoOrId) {
      targetId = vehiculoOrId.id;
      setVehiculos((prev) =>
        prev.some((x) => x.id === targetId) ? prev : [...prev, vehiculoOrId]
      );
    } else if (typeof vehiculoOrId === 'number' || typeof vehiculoOrId === 'string') {
      targetId = vehiculoOrId;
    }
    setSosVehiculoId(targetId);
    setShowSosModal(true);
  };

  const handleLoginSuccess = (user) => {
    setCurrentUser(user);
    try {
      localStorage.setItem('autohub_user', JSON.stringify(user));
    } catch (e) {
      console.error(e);
    }

    if (user.rol === 'admin_taller') {
      setCurrentRole('admin_taller');
    } else if (user.rol === 'mecanico') {
      setCurrentRole('mecanico');
    } else if (user.rol === 'provedor_asistencia' || user.rol === 'proveedor_asistencia') {
      setCurrentRole('asistencia');
    } else if (user.rol === 'super_admin') {
      setCurrentRole('super_admin_estadisticas');
    } else {
      setCurrentRole('propietario');
    }
  };

  const handleProfileUpdated = (updatedUser) => {
    setCurrentUser(updatedUser);
    try {
      localStorage.setItem('autohub_user', JSON.stringify(updatedUser));
    } catch (e) {
      console.error(e);
    }
  };

  const handleLogout = () => {
    setCurrentUser(null);
    setShowProfileModal(false);
    try {
      localStorage.removeItem('autohub_user');
    } catch (e) {
      console.error(e);
    }
    setCurrentRole('login');
  };

  return (
    <div className="min-h-screen bg-slate-50 flex flex-col font-sans text-slate-800">

      <Navbar
        currentRole={currentRole}
        onSelectRole={setCurrentRole}
        onOpenSos={() => openSosModal(null)}
        activeSosCount={activeSosCount}
        currentUser={currentUser}
        onOpenLogin={() => setShowLoginModal(true)}
        onOpenProfile={() => setShowProfileModal(true)}
        onLogout={handleLogout}
      />

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 pt-6">
        {!currentUser ? (
          <AuthLandingView onLoginSuccess={handleLoginSuccess} />
        ) : (
          <>
            {(currentRole === 'propietario' || currentRole.startsWith('propietario_')) && (
              <PropietarioView
                currentUser={currentUser}
                activeSection={
                  currentRole === 'propietario_presupuestos'
                    ? 'presupuestos'
                    : currentRole === 'propietario_mapa'
                      ? 'mapa'
                      : 'vehiculos'
                }
                sosRefreshKey={sosRefreshKey}
                onOpenSos={openSosModal}
                onOpenProfile={() => setShowProfileModal(true)}
                onOpenPlanes={() => setCurrentRole('planes')}
              />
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
            {(currentRole === 'super_admin' || currentRole.startsWith('super_admin_')) && (
              <SuperAdminView
                currentUser={currentUser}
                activeSection={
                  currentRole === 'super_admin_talleres'
                    ? 'talleres'
                    : currentRole === 'super_admin_prestadores'
                      ? 'prestadores'
                      : 'estadisticas'
                }
              />
            )}
            {currentRole === 'planes' && (
              <PlanesView
                currentUser={currentUser}
                onUserUpdated={handleProfileUpdated}
                mpReturnNotice={mpReturnNotice}
                onClearMpNotice={() => setMpReturnNotice(null)}
              />
            )}
          </>
        )}
      </main>

      {showSosModal && (
        <SosModal
          vehiculos={vehiculos}
          activeVehiculoId={sosVehiculoId}
          currentUser={currentUser}
          onClose={() => {
            setShowSosModal(false);
            setSosVehiculoId(null);
          }}
          onSuccess={() => {
            refreshVehiclesAndSos();
            setSosRefreshKey((prev) => prev + 1);
          }}
        />
      )}

      <LoginModal
        isOpen={showLoginModal}
        onClose={() => setShowLoginModal(false)}
        onLoginSuccess={handleLoginSuccess}
      />

      {showProfileModal && currentUser && (
        <PerfilModal
          currentUser={currentUser}
          onClose={() => setShowProfileModal(false)}
          onProfileUpdated={handleProfileUpdated}
        />
      )}

      {/* Footer */}
      <footer className="bg-slate-900 text-slate-400 border-t border-slate-800 py-10 mt-14 text-xs">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="grid grid-cols-1 md:grid-cols-4 gap-8 mb-8">
            <div className="md:col-span-2 space-y-3">
              <div className="flex items-center gap-2.5">
                <div className="w-8 h-8 rounded-lg bg-white p-1 flex items-center justify-center">
                  <img src={autohubIsotipo} alt="AutoHub" className="w-full h-full object-contain" />
                </div>
                <div className="text-xl font-bold tracking-tight">
                  <span className="text-white">Auto</span>
                  <span className="text-blue-400">Hub</span>
                </div>
              </div>
              <p className="text-slate-400 text-xs max-w-md leading-relaxed">
                Asistencia en ruta, talleres mecánicos cercanos e historial digital de tu vehículo en un solo lugar. Operando en CABA y AMBA.
              </p>
              <div className="flex items-center gap-2 text-slate-400 text-xs">
                <ShieldCheck className="w-4 h-4 text-emerald-400 flex-shrink-0" />
                <span>Información resguardada y vinculada a tu cuenta personal</span>
              </div>
            </div>

            <div>
              <h4 className="font-semibold text-white text-xs mb-3">Quiénes usan AutoHub</h4>
              <ul className="space-y-1.5 text-slate-400">
                <li>Propietarios y conductores</li>
                <li>Talleres mecánicos y repuestos</li>
                <li>Mecánicos de taller</li>
                <li>Grúas y auxilio vial 24 hs</li>
              </ul>
            </div>

            <div>
              <h4 className="font-semibold text-white text-xs mb-3">Tu cuenta</h4>
              <div className="space-y-2">
                {currentUser ? (
                  <div className="text-slate-300 space-y-1.5">
                    <div>
                      Sesión activa: <strong className="text-white">{currentUser.nombre_completo}</strong>
                    </div>
                    <div className="flex items-center gap-3 pt-1">
                      <button
                        type="button"
                        onClick={() => setShowProfileModal(true)}
                        className="text-blue-400 hover:text-blue-300 font-medium"
                      >
                        Ver mi perfil
                      </button>
                      <button
                        type="button"
                        onClick={handleLogout}
                        className="text-red-400 hover:text-red-300 font-medium"
                      >
                        Cerrar sesión
                      </button>
                    </div>
                  </div>
                ) : (
                  <div className="space-y-2">
                    <div className="flex items-center gap-1.5 text-slate-300">
                      <Lock className="w-3.5 h-3.5 text-slate-400" />
                      <span>Ingresá para ver tus autos y solicitudes.</span>
                    </div>
                    <button
                      type="button"
                      onClick={() => setShowLoginModal(true)}
                      className="text-blue-400 hover:text-blue-300 font-medium"
                    >
                      Iniciar sesión o crear cuenta →
                    </button>
                  </div>
                )}
              </div>
            </div>
          </div>

          <div className="pt-6 border-t border-slate-800 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-slate-500">
            <div>© 2026 AutoHub. Todos los derechos reservados.</div>
            <div className="flex items-center gap-1.5 text-slate-400">
              <HeartHandshake className="w-3.5 h-3.5 text-red-500" />
              <span>Cuidado vehicular y auxilio en ruta</span>
            </div>
          </div>
        </div>
      </footer>

    </div>
  );
}
