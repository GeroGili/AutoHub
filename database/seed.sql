-- ==============================================================================
-- CarSOS - Seed Data (DML)
-- Inserción de datos iniciales representativos del mercado automotor argentino
-- Contraseña por defecto para todos los usuarios: carsos123
-- Hash: pbkdf2:sha256:600000$bvI740LMQWPeSaVO$a12f9a47d6b9a553865828aa3b26b03a9a3522026187c1f38ef65cb232841a3d
-- ==============================================================================

-- 1. TALLERES MECÁNICOS
INSERT INTO talleres (id, nombre, direccion, telefono, email, cuit, especialidad, estado, calificacion_promedio, total_calificaciones, horario_atencion, latitud, longitud)
VALUES 
(1, 'Taller Mecánico San Martín', 'Av. San Martín 2850, CABA', '+54 11 4522-8900', 'contacto@tallersanmartin.com.ar', '30-71458921-8', 'Inyección Electrónica, Frenos y Distribución', 'aprobado', 4.9, 48, 'Lun a Vie 08:00 - 18:30 / Sáb 08:30 - 13:00', -34.594200, -58.468200),
(2, 'Centro Automotriz Belgrano', 'Av. Cabildo 1820, CABA', '+54 11 4785-1234', 'info@automotrizbelgrano.com.ar', '30-68954122-3', 'Mecánica General, Suspensión y Alineación 3D', 'aprobado', 4.7, 32, 'Lun a Vie 08:30 - 19:00', -34.561500, -58.456300),
(3, 'Mecánica Integral Norte', 'Av. Maipú 950, Vicente López', '+54 11 4791-5566', 'admin@mecanicanorte.com.ar', '33-78451296-9', 'Motores y Cajas Automáticas', 'pendiente', 4.5, 14, 'Lun a Vie 08:00 - 18:00', -34.531200, -58.478900)
ON CONFLICT (id) DO NOTHING;

-- 2. PROVEEDORES DE ASISTENCIA (GRÚAS Y AUXILIO VIAL)
INSERT INTO proveedores_asistencia (id, nombre, telefono, email, tipos_servicio, cobertura_zona, estado, latitud, longitud, calificacion_promedio, unidades_disponibles)
VALUES 
(1, 'Grúas & Auxilio Rápido 24hs', '+54 11 3344-9988', 'emergencias@gruasrapidas24.com', 'Grúa de plataforma, Mecánica ligera, Remolque pesado', 'CABA, Zona Norte y Zona Oeste', 'disponible', -34.582100, -58.420100, 4.9, 5),
(2, 'Auxilio Baterías & Gomería Móvil Express', '+54 11 2233-7766', 'soporte@auxilioexpress.com', 'Batería descargada (arrancador/cambio in situ), Neumático pinchado, Carga de combustible', 'CABA y Primer cordón del conurbano', 'disponible', -34.615000, -58.433000, 4.8, 3)
ON CONFLICT (id) DO NOTHING;

-- 3. USUARIOS (Password: carsos123)
INSERT INTO users (id, username, password_hash, nombre_completo, email, telefono, rol, taller_id, proveedor_id, avatar)
VALUES
(1, 'juan_perez', 'pbkdf2:sha256:600000$bvI740LMQWPeSaVO$a12f9a47d6b9a553865828aa3b26b03a9a3522026187c1f38ef65cb232841a3d', 'Juan Carlos Pérez', 'juan.perez@email.com', '+54 11 5566-7788', 'propietario', NULL, NULL, 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=120'),
(2, 'admin_martin', 'pbkdf2:sha256:600000$bvI740LMQWPeSaVO$a12f9a47d6b9a553865828aa3b26b03a9a3522026187c1f38ef65cb232841a3d', 'Martín Rodríguez', 'martin@tallersanmartin.com.ar', '+54 11 4522-8900', 'admin_taller', 1, NULL, 'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120'),
(3, 'mecanico_lucas', 'pbkdf2:sha256:600000$bvI740LMQWPeSaVO$a12f9a47d6b9a553865828aa3b26b03a9a3522026187c1f38ef65cb232841a3d', 'Lucas Gómez', 'lucas.mecanica@tallersanmartin.com.ar', '+54 11 6789-0123', 'mecanico', 1, NULL, 'https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120'),
(4, 'auxilio_remolque', 'pbkdf2:sha256:600000$bvI740LMQWPeSaVO$a12f9a47d6b9a553865828aa3b26b03a9a3522026187c1f38ef65cb232841a3d', 'Carlos Méndez (Operador Auxilio)', 'operaciones@gruasrapidas24.com', '+54 11 3344-9988', 'provedor_asistencia', NULL, 1, 'https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=120'),
(5, 'super_admin', 'pbkdf2:sha256:600000$bvI740LMQWPeSaVO$a12f9a47d6b9a553865828aa3b26b03a9a3522026187c1f38ef65cb232841a3d', 'Lic. Fernando Torres (Super Admin)', 'admin@carsos.com.ar', '+54 11 4000-1000', 'super_admin', NULL, NULL, 'https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=120')
ON CONFLICT (id) DO NOTHING;

-- 4. VEHÍCULOS
INSERT INTO vehiculos (id, propietario_id, patente, marca, modelo, anio, kilometraje, combustible, poliza_seguro, color, nro_chasis)
VALUES
(1, 1, 'AC 452 XY', 'Ford', 'Fiesta Kinetic Titanium', 2018, 69200, 'Nafta', 'La Segunda - Todo Riesgo Premium (Póliza #88921)', 'Gris Grafito', '8AFB1982736412'),
(2, 1, 'AE 789 OP', 'Toyota', 'Hilux 2.8 D-4D 4x4', 2021, 45600, 'Diesel', 'Federación Patronal - Terceros Completo', 'Blanco Polar', '8AJF8273649182'),
(3, 1, 'AA 123 CD', 'Volkswagen', 'Gol Trend Highline 1.6', 2016, 112400, 'Nafta', 'San Cristóbal - Cobertura C', 'Rojo Flash', '8AWZZZ8129038')
ON CONFLICT (id) DO NOTHING;

-- 5. MANTENIMIENTOS PREVENTIVOS
INSERT INTO mantenimientos (id, vehiculo_id, usuario_id, taller_id, taller_nombre, tipo_servicio, descripcion, fecha, kilometraje, proximo_kilometraje, costo)
VALUES
(1, 1, 1, 1, 'Taller Mecánico San Martín', 'Service Oficial 60.000 KM (Aceite sintético + 4 filtros)', 'Cambio de aceite Castrol Magnatec 5W30, filtro de aceite, filtro de aire motor, filtro de habitáculo y filtro de combustible.', '2025-11-15', 60100, 70000, 125000.00),
(2, 1, 1, 1, 'Taller Mecánico San Martín', 'Pastillas de Freno Delanteras y Líquido DOT4', 'Reemplazo de pastillas de freno Bosch cerámicas y purgado completo de líquido de frenos.', '2026-03-10', 65000, 85000, 85000.00),
(3, 2, 1, 2, 'Centro Automotriz Belgrano', 'Service Preventivo 40.000 KM + Alineación 3D', 'Aceite sintético 5W40 para diésel, engrase general de cardán y tren delantero, alineación computarizada y balanceo.', '2026-01-20', 40200, 50000, 185000.00)
ON CONFLICT (id) DO NOTHING;

-- 6. INVENTARIO DE REPUESTOS
INSERT INTO inventario_repuestos (id, taller_id, codigo, nombre, categoria, stock_actual, stock_minimo, precio_unitario, ubicacion)
VALUES
(1, 1, 'ACE-5W30-4L', 'Aceite Castrol Magnatec 5W30 (Bidón 4L)', 'Lubricantes', 14, 5, 48500.00, 'Estantería A1'),
(2, 1, 'FIL-MOT-FIE', 'Filtro de Aceite Mann W712/73 (Ford/VW)', 'Filtros', 8, 4, 14200.00, 'Estantería B2'),
(3, 1, 'PAS-FRN-DEL', 'Pastillas de Freno Bosch Delanteras (Ford Fiesta/Ka)', 'Frenos', 2, 3, 42000.00, 'Gavetero C3'),
(4, 1, 'COR-DIS-KIT', 'Kit Distribución Gates + Bomba de Agua (Sigma 1.6)', 'Motor', 3, 2, 135000.00, 'Estantería D1'),
(5, 1, 'BUJ-IRID-NGK', 'Bujías Iridium NGK Laser (Juego x4)', 'Encendido', 1, 3, 38000.00, 'Gavetero C1'),
(6, 1, 'LIQ-DOT4-1L', 'Líquido de Frenos Wagner DOT4 (1 Litro)', 'Fluidos', 10, 4, 12500.00, 'Estantería A3'),
(7, 1, 'LIQ-REF-50', 'Líquido Refrigerante Tir Organico Rosa 50/50', 'Fluidos', 15, 6, 16000.00, 'Estantería A4')
ON CONFLICT (id) DO NOTHING;

-- 7. ÓRDENES DE TRABAJO
INSERT INTO ordenes_trabajo (id, numero_orden, vehiculo_id, taller_id, mecanico_id, descripcion_problema, diagnostico, estado, costo_mano_obra, costo_repuestos, costo_total, repuestos_usados, fecha_estimada)
VALUES
(1, 'OT-2026-00104', 1, 1, 3, 'El cliente reporta zumbido en tren delantero al frenar y luz de check intermitente.', 'Desgaste normal en pastillas de freno delanteras al 15% restante. Se escanea ECU y arroja código P0133 (sensor de oxígeno con respuesta lenta). Se limpiaron contactos y probó sin fallas.', 'Finalizado', 35000.00, 50000.00, 85000.00, 'Pastillas Bosch Cerámicas + Limpia Inyectores', '2026-03-11'),
(2, 'OT-2026-00128', 3, 1, 3, 'Pérdida de líquido refrigerante por base del termostato y pedal de embrague con recorrido muy alto.', 'Cuerpo termostato plástico con fisura por fatiga térmica. Embrague con desgaste avanzado en disco y crapodina hidráulica.', 'En Reparacion', 95000.00, 140000.00, 235000.00, 'Kit embrague Valeo 1.6 + Cuerpo termostato de aluminio + Refrigerante rosa', '2026-10-04')
ON CONFLICT (id) DO NOTHING;

-- 8. PRESUPUESTOS
INSERT INTO presupuestos (id, vehiculo_id, propietario_id, taller_id, descripcion_problema, monto_estimado, detalle_items, estado)
VALUES
(1, 1, 1, 1, 'Cotización para cambio de kit de distribución completo y bomba de agua a los 70.000 KM.', 210000.00, '1. Kit Correa y Tensor Gates original ($135.000)\n2. Bomba de agua Dolz ($45.000)\n3. Mano de obra calificada y puesta a punto ($30.000)', 'aceptado'),
(2, 2, 1, 2, 'Instalación de barra de enganche reforzada para trailer y conector eléctrico homologado.', 175000.00, '1. Enganche Bacco Bracco 3500kg ($120.000)\n2. Módulo electrónico can-bus para luces ($25.000)\n3. Mano de obra de instalación y fijación ($30.000)', 'cotizado')
ON CONFLICT (id) DO NOTHING;

-- 9. SOLICITUDES DE ASISTENCIA SOS
INSERT INTO solicitudes_asistencia (id, vehiculo_id, usuario_id, proveedor_id, tipo_asistencia, descripcion, direccion_incidente, latitud, longitud, estado, telefono_contacto, tiempo_estimado_min)
VALUES
(1, 1, 1, 1, 'Grúa', 'Rotura de manguera de radiador y pérdida total de refrigerante. El vehículo no enciende para evitar recalentamiento.', 'Av. del Libertador 4200 (frente al Rosedal), Palermo, CABA', -34.571000, -58.418000, 'finalizada', '+54 11 5566-7788', 20),
(2, 3, 1, 2, 'Batería', 'Dejé las luces encendidas durante 3 horas y la batería se descargó por completo. Necesito puente de arranque.', 'Av. Corrientes 1450, San Nicolás, CABA', -34.604500, -58.387200, 'en_camino', '+54 11 5566-7788', 15)
ON CONFLICT (id) DO NOTHING;

-- 10. CALIFICACIONES
INSERT INTO calificaciones (id, usuario_id, taller_id, proveedor_id, tipo_entidad, puntuacion, comentario, moderado, reportado)
VALUES
(1, 1, 1, NULL, 'taller', 5, 'Excelente atención de Martín y Lucas. El trabajo en el Ford Fiesta quedó impecable y me mostraron los repuestos viejos cambiados.', TRUE, FALSE),
(2, 1, NULL, 1, 'asistencia', 5, 'La grúa llegó en 18 minutos clavados. El chofer fue muy cuidadoso al subir el auto y me llevó directo al taller.', TRUE, FALSE)
ON CONFLICT (id) DO NOTHING;
