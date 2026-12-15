// API Client for AutoHub Backend

const BASE_URL = '/api';

export const api = {
  // Auth
  async login(credentials) {
    const res = await fetch(`${BASE_URL}/auth/login`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(credentials)
    });
    return res.json();
  },
  async register(data) {
    const res = await fetch(`${BASE_URL}/auth/register`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async loginWithGoogle(payload) {
    const body = typeof payload === 'string' ? { credential: payload } : (payload || {});
    const res = await fetch(`${BASE_URL}/auth/google`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body)
    });
    return res.json();
  },
  async getMe(userId = null) {
    const url = userId ? `${BASE_URL}/auth/me?user_id=${userId}` : `${BASE_URL}/auth/me`;
    const res = await fetch(url);
    return res.json();
  },
  async cambiarPassword(data) {
    const res = await fetch(`${BASE_URL}/auth/cambiar-password`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Stats
  async getStats() {
    const res = await fetch(`${BASE_URL}/dashboard/stats`);
    return res.json();
  },

  // Users
  async getUsers(rol = null, tallerId = null) {
    let params = [];
    if (rol) params.push(`rol=${rol}`);
    if (tallerId) params.push(`taller_id=${tallerId}`);
    const url = `${BASE_URL}/users${params.length ? '?' + params.join('&') : ''}`;
    const res = await fetch(url);
    return res.json();
  },
  async getUser(userId) {
    const res = await fetch(`${BASE_URL}/users/${userId}`);
    return res.json();
  },
  async updateUser(userId, data) {
    const res = await fetch(`${BASE_URL}/users/${userId}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async addMecanico(data) {
    const res = await fetch(`${BASE_URL}/mecanicos`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Vehiculos
  async getVehiculos(propietarioId = null) {
    const url = propietarioId ? `${BASE_URL}/vehiculos?propietario_id=${propietarioId}` : `${BASE_URL}/vehiculos`;
    const res = await fetch(url);
    return res.json();
  },
  async addVehiculo(data) {
    const res = await fetch(`${BASE_URL}/vehiculos`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateVehiculo(id, data) {
    const res = await fetch(`${BASE_URL}/vehiculos/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async deleteVehiculo(id) {
    const res = await fetch(`${BASE_URL}/vehiculos/${id}`, {
      method: 'DELETE'
    });
    return res.json();
  },

  // Historial Vehicular
  async getHistorial(vehiculoId) {
    const res = await fetch(`${BASE_URL}/historial/${vehiculoId}`);
    return res.json();
  },

  // Mantenimientos
  async getMantenimientos(vehiculoId = null) {
    const url = vehiculoId ? `${BASE_URL}/mantenimientos?vehiculo_id=${vehiculoId}` : `${BASE_URL}/mantenimientos`;
    const res = await fetch(url);
    return res.json();
  },
  async addMantenimiento(data) {
    const res = await fetch(`${BASE_URL}/mantenimientos`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Notificaciones de Mantenimiento
  async getNotificacionesMantenimiento(usuarioId) {
    const res = await fetch(`${BASE_URL}/notificaciones-mantenimiento?usuario_id=${usuarioId}`);
    if (!res.ok) throw new Error('No se pudieron obtener las notificaciones');
    return res.json();
  },
  async confirmarNotificacionesMantenimiento(usuarioId, vehiculoId, mantenimientoIds) {
    const res = await fetch(`${BASE_URL}/notificaciones-mantenimiento/realizado`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        usuario_id: usuarioId,
        vehiculo_id: vehiculoId,
        mantenimiento_ids: mantenimientoIds
      })
    });
    if (!res.ok) throw new Error('No se pudo confirmar la notificación');
    return res.json();
  },



  // Presupuestos
  async getPresupuestos(tallerId = null, propietarioId = null) {
    let params = [];
    if (tallerId) params.push(`taller_id=${tallerId}`);
    if (propietarioId) params.push(`propietario_id=${propietarioId}`);
    const url = `${BASE_URL}/presupuestos${params.length ? '?' + params.join('&') : ''}`;
    const res = await fetch(url);
    return res.json();
  },
  async addPresupuesto(data) {
    const res = await fetch(`${BASE_URL}/presupuestos`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updatePresupuesto(id, data) {
    const res = await fetch(`${BASE_URL}/presupuestos/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Ordenes de Trabajo
  async getOrdenes(tallerId = null, mecanicoId = null) {
    let params = [];
    if (tallerId) params.push(`taller_id=${tallerId}`);
    if (mecanicoId) params.push(`mecanico_id=${mecanicoId}`);
    const url = `${BASE_URL}/ordenes${params.length ? '?' + params.join('&') : ''}`;
    const res = await fetch(url);
    return res.json();
  },
  async addOrden(data) {
    const res = await fetch(`${BASE_URL}/ordenes`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateOrden(id, data) {
    const res = await fetch(`${BASE_URL}/ordenes/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Inventario
  async getInventario(tallerId = null) {
    const url = tallerId ? `${BASE_URL}/inventario?taller_id=${tallerId}` : `${BASE_URL}/inventario`;
    const res = await fetch(url);
    return res.json();
  },
  async addInventario(data) {
    const res = await fetch(`${BASE_URL}/inventario`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateInventario(id, data) {
    const res = await fetch(`${BASE_URL}/inventario/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Asistencia SOS
  async getAsistencias(proveedorId = null, usuarioId = null) {
    let params = [];
    if (proveedorId) params.push(`proveedor_id=${proveedorId}`);
    if (usuarioId) params.push(`usuario_id=${usuarioId}`);
    const url = `${BASE_URL}/asistencias${params.length ? '?' + params.join('&') : ''}`;
    const res = await fetch(url);
    return res.json();
  },
  async solicitarAsistencia(data) {
    const res = await fetch(`${BASE_URL}/asistencias`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateAsistencia(id, data) {
    const res = await fetch(`${BASE_URL}/asistencias/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Talleres
  async getTalleres(estado = null) {
    const url = estado ? `${BASE_URL}/talleres?estado=${estado}` : `${BASE_URL}/talleres`;
    const res = await fetch(url);
    return res.json();
  },
  async addTaller(data) {
    const res = await fetch(`${BASE_URL}/talleres`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateTaller(id, data) {
    const res = await fetch(`${BASE_URL}/talleres/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Rubros de Talleres y Prestadores
  async getRubros(soloActivos = false, tipo = null) {
    const params = new URLSearchParams();
    if (soloActivos) params.set('solo_activos', 'true');
    if (tipo) params.set('tipo', tipo);
    const qs = params.toString();
    const url = qs ? `${BASE_URL}/rubros?${qs}` : `${BASE_URL}/rubros`;
    const res = await fetch(url);
    return res.json();
  },
  async addRubro(data) {
    const res = await fetch(`${BASE_URL}/rubros`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateRubro(id, data) {
    const res = await fetch(`${BASE_URL}/rubros/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async deleteRubro(id, adminUserId) {
    const res = await fetch(`${BASE_URL}/rubros/${id}?admin_user_id=${encodeURIComponent(adminUserId)}`, {
      method: 'DELETE',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ admin_user_id: adminUserId })
    });
    return res.json();
  },

  // Proveedores
  async getProveedores() {
    const res = await fetch(`${BASE_URL}/proveedores`);
    return res.json();
  },
  async addProveedor(data) {
    const res = await fetch(`${BASE_URL}/proveedores`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async updateProveedor(id, data) {
    const res = await fetch(`${BASE_URL}/proveedores/${id}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Calificaciones
  async getCalificaciones(tallerId = null, tipo = null) {
    let params = [];
    if (tallerId) params.push(`taller_id=${tallerId}`);
    if (tipo) params.push(`tipo=${tipo}`);
    const url = `${BASE_URL}/calificaciones${params.length ? '?' + params.join('&') : ''}`;
    const res = await fetch(url);
    return res.json();
  },
  async addCalificacion(data) {
    const res = await fetch(`${BASE_URL}/calificaciones`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async moderarCalificacion(id, data) {
    const res = await fetch(`${BASE_URL}/calificaciones/${id}/moderar`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },

  // Suscripciones y Consumo Mensual
  async getSuscripciones(userId = null, publico = null) {
    const params = [];
    if (userId) params.push(`user_id=${userId}`);
    if (publico) params.push(`publico=${encodeURIComponent(publico)}`);
    const url = `${BASE_URL}/suscripciones${params.length ? '?' + params.join('&') : ''}`;
    const res = await fetch(url);
    return res.json();
  },
  async getConsumoUsuario(userId, mes = null) {
    const url = mes
      ? `${BASE_URL}/users/${userId}/consumo?mes=${encodeURIComponent(mes)}`
      : `${BASE_URL}/users/${userId}/consumo`;
    const res = await fetch(url);
    return res.json();
  },
  async updateUserSuscripcion(userId, data) {
    const res = await fetch(`${BASE_URL}/users/${userId}/suscripcion`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async getSuperAdminUsoSuscripciones(adminUserId, filters = {}) {
    const params = new URLSearchParams();
    if (adminUserId) params.set('admin_user_id', adminUserId);
    if (filters.mes) params.set('mes', filters.mes);
    if (filters.rol) params.set('rol', filters.rol);
    if (filters.plan_codigo) params.set('plan_codigo', filters.plan_codigo);
    if (filters.estado_cupo) params.set('estado_cupo', filters.estado_cupo);
    if (filters.search) params.set('search', filters.search);
    const res = await fetch(`${BASE_URL}/superadmin/suscripciones-uso?${params.toString()}`);
    return res.json();
  },
  async updateSuscripcionPlan(planId, data) {
    const res = await fetch(`${BASE_URL}/suscripciones/${planId}`, {
      method: 'PUT',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async upgradePlanPropietario(userId, data) {
    const res = await fetch(`${BASE_URL}/users/${userId}/upgrade-plan`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async crearOrdenMercadoPago(data) {
    const res = await fetch(`${BASE_URL}/pagos/mercadopago/orden`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async confirmarOrdenMercadoPago(data) {
    const res = await fetch(`${BASE_URL}/pagos/mercadopago/confirmar`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(data)
    });
    return res.json();
  },
  async getHistorialPagos(usuarioId = null, adminUserId = null) {
    const params = new URLSearchParams();
    if (usuarioId) params.set('usuario_id', usuarioId);
    if (adminUserId) params.set('admin_user_id', adminUserId);
    const res = await fetch(`${BASE_URL}/pagos/historial?${params.toString()}`);
    return res.json();
  }
};
