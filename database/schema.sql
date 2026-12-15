-- ==============================================================================
-- AutoHub - Schema de Base de Datos Relacional (DDL)
-- Plataforma Integral de Mantenimiento y Asistencia Vehicular
-- Compatible con: PostgreSQL (Supabase, Neon, Railway, RDS), MySQL, SQLite
-- ==============================================================================

-- 0. TABLA: Rubros de Talleres y Prestadores (Clasificador administrado por Super Admin)
CREATE TABLE IF NOT EXISTS rubros (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(100) UNIQUE NOT NULL,
    descripcion VARCHAR(255),
    tipo VARCHAR(30) NOT NULL DEFAULT 'taller', -- 'taller', 'prestador', 'ambos'
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 1. TABLA: Talleres Mecánicos
CREATE TABLE IF NOT EXISTS talleres (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    direccion VARCHAR(200) NOT NULL,
    telefono VARCHAR(50) NOT NULL,
    email VARCHAR(120) NOT NULL,
    cuit VARCHAR(30),
    rubro_id INTEGER REFERENCES rubros(id) ON DELETE SET NULL,
    especialidad VARCHAR(150) DEFAULT 'Mecánica Integral',
    estado VARCHAR(50) DEFAULT 'aprobado', -- 'aprobado', 'pendiente', 'suspendido'
    calificacion_promedio NUMERIC(3, 1) DEFAULT 4.8,
    total_calificaciones INTEGER DEFAULT 0,
    horario_atencion VARCHAR(100) DEFAULT 'Lun a Vie 08:00 - 18:00',
    latitud NUMERIC(10, 6) DEFAULT -34.6037,
    longitud NUMERIC(10, 6) DEFAULT -58.3816
);

-- 2. TABLA: Proveedores de Asistencia en Emergencia (Grúas / Auxilio)
CREATE TABLE IF NOT EXISTS proveedores_asistencia (
    id SERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    telefono VARCHAR(50) NOT NULL,
    email VARCHAR(120) NOT NULL,
    rubro_id INTEGER REFERENCES rubros(id) ON DELETE SET NULL,
    tipos_servicio VARCHAR(255) DEFAULT 'Grúa, Mecánica ligera, Batería, Neumáticos, Combustible',
    cobertura_zona VARCHAR(150) DEFAULT 'AMBA y alrededores',
    estado VARCHAR(50) DEFAULT 'disponible', -- 'disponible', 'ocupado', 'inactivo'
    latitud NUMERIC(10, 6) DEFAULT -34.6080,
    longitud NUMERIC(10, 6) DEFAULT -58.3750,
    calificacion_promedio NUMERIC(3, 1) DEFAULT 4.9,
    unidades_disponibles INTEGER DEFAULT 4
);

-- 2b. TABLA: Catálogo de Planes y Suscripciones
CREATE TABLE IF NOT EXISTS suscripciones (
    id SERIAL PRIMARY KEY,
    codigo VARCHAR(50) UNIQUE NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    publico VARCHAR(30) NOT NULL,                -- 'propietario', 'prestador', 'enterprise', 'super_admin'
    limite_vehiculos INTEGER,                    -- NULL = Ilimitados
    limite_eventos_mes INTEGER,                  -- NULL = Ilimitados
    limite_servicios INTEGER,                    -- NULL = Ilimitados
    incluye_estadisticas BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_sucursales BOOLEAN NOT NULL DEFAULT FALSE,
    incluye_integraciones BOOLEAN NOT NULL DEFAULT FALSE,
    descripcion TEXT,
    precio_mensual NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    solo_super_admin BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 3. TABLA: Usuarios y Roles del Sistema
CREATE TABLE IF NOT EXISTS users (
    id SERIAL PRIMARY KEY,
    username VARCHAR(80) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    nombre_completo VARCHAR(120) NOT NULL,
    email VARCHAR(120) UNIQUE NOT NULL,
    telefono VARCHAR(50),
    rol VARCHAR(50) NOT NULL, -- 'propietario', 'admin_taller', 'mecanico', 'provedor_asistencia', 'super_admin'
    taller_id INTEGER REFERENCES talleres(id) ON DELETE SET NULL,
    proveedor_id INTEGER REFERENCES proveedores_asistencia(id) ON DELETE SET NULL,
    suscripcion_id INTEGER REFERENCES suscripciones(id) ON DELETE SET NULL,
    avatar VARCHAR(255),
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 4. TABLA: Vehículos de los Propietarios
CREATE TABLE IF NOT EXISTS vehiculos (
    id SERIAL PRIMARY KEY,
    propietario_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    patente VARCHAR(20) UNIQUE NOT NULL,
    marca VARCHAR(50) NOT NULL,
    modelo VARCHAR(50) NOT NULL,
    anio INTEGER NOT NULL,
    kilometraje INTEGER DEFAULT 0,
    combustible VARCHAR(30) DEFAULT 'Nafta', -- 'Nafta', 'Diesel', 'GNC', 'Híbrido', 'Eléctrico'
    poliza_seguro VARCHAR(100) DEFAULT 'La Segunda - Todo Riesgo',
    color VARCHAR(40) DEFAULT 'Gris',
    nro_chasis VARCHAR(50),
    fecha_registro TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 5. TABLA: Mantenimientos Preventivos y Services
CREATE TABLE IF NOT EXISTS mantenimientos (
    id SERIAL PRIMARY KEY,
    vehiculo_id INTEGER NOT NULL REFERENCES vehiculos(id) ON DELETE CASCADE,
    usuario_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    taller_id INTEGER REFERENCES talleres(id) ON DELETE SET NULL,
    taller_nombre VARCHAR(150) DEFAULT 'Taller Oficial',
    tipo_servicio VARCHAR(120) NOT NULL,
    descripcion TEXT,
    fecha VARCHAR(20) NOT NULL,
    kilometraje INTEGER NOT NULL,
    proximo_kilometraje INTEGER,
    costo NUMERIC(12, 2) DEFAULT 0.00
);

-- 6. TABLA: Presupuestos y Cotizaciones
CREATE TABLE IF NOT EXISTS presupuestos (
    id SERIAL PRIMARY KEY,
    vehiculo_id INTEGER NOT NULL REFERENCES vehiculos(id) ON DELETE CASCADE,
    propietario_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    taller_id INTEGER NOT NULL REFERENCES talleres(id) ON DELETE CASCADE,
    descripcion_problema TEXT NOT NULL,
    monto_estimado NUMERIC(12, 2) DEFAULT 0.00,
    detalle_items TEXT,
    estado VARCHAR(50) DEFAULT 'pendiente', -- 'pendiente', 'cotizado', 'aceptado', 'rechazado'
    fecha_solicitud TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_respuesta TIMESTAMP
);

-- 7. TABLA: Órdenes de Trabajo (Taller & Mecánico)
CREATE TABLE IF NOT EXISTS ordenes_trabajo (
    id SERIAL PRIMARY KEY,
    numero_orden VARCHAR(50) UNIQUE NOT NULL,
    vehiculo_id INTEGER NOT NULL REFERENCES vehiculos(id) ON DELETE CASCADE,
    taller_id INTEGER NOT NULL REFERENCES talleres(id) ON DELETE CASCADE,
    mecanico_id INTEGER REFERENCES users(id) ON DELETE SET NULL,
    descripcion_problema TEXT NOT NULL,
    diagnostico TEXT,
    estado VARCHAR(50) DEFAULT 'Ingresado', -- 'Ingresado', 'En Diagnostico', 'En Reparacion', 'Esperando Repuestos', 'Finalizado', 'Entregado'
    costo_mano_obra NUMERIC(12, 2) DEFAULT 0.00,
    costo_repuestos NUMERIC(12, 2) DEFAULT 0.00,
    costo_total NUMERIC(12, 2) DEFAULT 0.00,
    repuestos_usados TEXT,
    fecha_ingreso TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_estimada VARCHAR(50),
    fecha_finalizacion TIMESTAMP
);

-- 8. TABLA: Inventario de Repuestos y Reposición
CREATE TABLE IF NOT EXISTS inventario_repuestos (
    id SERIAL PRIMARY KEY,
    taller_id INTEGER NOT NULL REFERENCES talleres(id) ON DELETE CASCADE,
    codigo VARCHAR(50) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    categoria VARCHAR(80) DEFAULT 'Mantenimiento',
    stock_actual INTEGER DEFAULT 0,
    stock_minimo INTEGER DEFAULT 5,
    precio_unitario NUMERIC(12, 2) DEFAULT 0.00,
    ubicacion VARCHAR(50) DEFAULT 'Estante A1'
);

-- 9. TABLA: Solicitudes de Asistencia Vial de Emergencia (SOS)
CREATE TABLE IF NOT EXISTS solicitudes_asistencia (
    id SERIAL PRIMARY KEY,
    vehiculo_id INTEGER NOT NULL REFERENCES vehiculos(id) ON DELETE CASCADE,
    usuario_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    proveedor_id INTEGER REFERENCES proveedores_asistencia(id) ON DELETE SET NULL,
    tipo_asistencia VARCHAR(50) NOT NULL, -- 'Grúa', 'Mecánica Ligera', 'Batería', 'Neumático', 'Combustible', 'Cerrajería'
    descripcion TEXT,
    direccion_incidente VARCHAR(200) NOT NULL,
    latitud NUMERIC(10, 6) DEFAULT -34.6037,
    longitud NUMERIC(10, 6) DEFAULT -58.3816,
    estado VARCHAR(50) DEFAULT 'solicitada', -- 'solicitada', 'asignada', 'en_camino', 'en_lugar', 'finalizada', 'cancelada'
    telefono_contacto VARCHAR(50) NOT NULL,
    tiempo_estimado_min INTEGER DEFAULT 20,
    fecha_solicitud TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_cierre TIMESTAMP,
    movil_origen_latitud NUMERIC(10, 6), -- Punto de partida del móvil (seguimiento en mapa)
    movil_origen_longitud NUMERIC(10, 6),
    fecha_en_camino TIMESTAMP -- Momento en que el móvil salió hacia el incidente
);

-- 10. TABLA: Calificaciones y Reseñas
CREATE TABLE IF NOT EXISTS calificaciones (
    id SERIAL PRIMARY KEY,
    usuario_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    taller_id INTEGER REFERENCES talleres(id) ON DELETE SET NULL,
    proveedor_id INTEGER REFERENCES proveedores_asistencia(id) ON DELETE SET NULL,
    tipo_entidad VARCHAR(50) NOT NULL, -- 'taller', 'asistencia'
    puntuacion INTEGER NOT NULL CHECK (puntuacion >= 1 AND puntuacion <= 5),
    comentario TEXT,
    fecha TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    moderado BOOLEAN DEFAULT TRUE,
    reportado BOOLEAN DEFAULT FALSE
);

-- 12. TABLA: Pagos y Auditoría de Suscripciones (Mercado Pago Orders API)
CREATE TABLE IF NOT EXISTS pagos_suscripcion (
    id SERIAL PRIMARY KEY,
    usuario_id INTEGER NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    suscripcion_id INTEGER NOT NULL REFERENCES suscripciones(id) ON DELETE RESTRICT,
    monto NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    moneda VARCHAR(10) NOT NULL DEFAULT 'ARS',
    estado VARCHAR(30) NOT NULL DEFAULT 'pendiente', -- 'pendiente', 'aprobado', 'rechazado', 'cancelado', 'en_proceso'
    mp_order_id VARCHAR(120) UNIQUE,
    mp_payment_id VARCHAR(120),
    detalle_estado TEXT,
    es_simulacion BOOLEAN NOT NULL DEFAULT FALSE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_aprobacion TIMESTAMP
);

-- Índices para optimización de consultas
CREATE INDEX IF NOT EXISTS idx_vehiculos_propietario ON vehiculos(propietario_id);
CREATE INDEX IF NOT EXISTS idx_vehiculos_patente ON vehiculos(patente);
CREATE INDEX IF NOT EXISTS idx_mantenimientos_vehiculo ON mantenimientos(vehiculo_id);
CREATE INDEX IF NOT EXISTS idx_ordenes_taller ON ordenes_trabajo(taller_id);
CREATE INDEX IF NOT EXISTS idx_ordenes_mecanico ON ordenes_trabajo(mecanico_id);
CREATE INDEX IF NOT EXISTS idx_asistencias_estado ON solicitudes_asistencia(estado);
CREATE INDEX IF NOT EXISTS idx_inventario_taller ON inventario_repuestos(taller_id);
CREATE INDEX IF NOT EXISTS idx_users_suscripcion ON users(suscripcion_id);
CREATE INDEX IF NOT EXISTS idx_pagos_suscripcion_usuario ON pagos_suscripcion(usuario_id);
CREATE INDEX IF NOT EXISTS idx_pagos_suscripcion_estado ON pagos_suscripcion(estado);
CREATE INDEX IF NOT EXISTS idx_talleres_rubro ON talleres(rubro_id);
CREATE INDEX IF NOT EXISTS idx_proveedores_rubro ON proveedores_asistencia(rubro_id);

-- Validación de exclusividad del plan Super Admin (PostgreSQL)
CREATE OR REPLACE FUNCTION validar_suscripcion_super_admin()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.suscripcion_id IS NOT NULL AND EXISTS (
        SELECT 1 FROM suscripciones
        WHERE id = NEW.suscripcion_id AND solo_super_admin = TRUE
    ) AND NEW.rol <> 'super_admin' THEN
        RAISE EXCEPTION 'La suscripción Super Admin solo puede asignarse a usuarios con rol super_admin';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_validar_suscripcion_super_admin ON users;
CREATE TRIGGER trg_validar_suscripcion_super_admin
BEFORE INSERT OR UPDATE OF suscripcion_id, rol ON users
FOR EACH ROW EXECUTE FUNCTION validar_suscripcion_super_admin();
