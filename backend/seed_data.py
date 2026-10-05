from datetime import datetime, timedelta
from models import db, User, Taller, ProveedorAsistencia, Vehiculo, Mantenimiento, Presupuesto, OrdenTrabajo, InventarioRepuesto, SolicitudAsistencia, Calificacion

def populate_database():
    # Only seed if users table is empty
    if User.query.first():
        print("Database already seeded.")
        return

    print("Seeding CarSOS database with realistic data...")

    # 1. Talleres
    taller1 = Taller(
        nombre="Taller Mecánico San Martín",
        direccion="Av. San Martín 2850, CABA",
        telefono="+54 11 4522-8900",
        email="contacto@tallersanmartin.com.ar",
        cuit="30-71458921-8",
        especialidad="Inyección Electrónica, Frenos y Distribución",
        estado="aprobado",
        calificacion_promedio=4.9,
        total_calificaciones=48,
        horario_atencion="Lun a Vie 08:00 - 18:30 / Sáb 08:30 - 13:00",
        latitud=-34.5942,
        longitud=-58.4682
    )
    taller2 = Taller(
        nombre="Centro Automotriz Belgrano",
        direccion="Av. Cabildo 1820, CABA",
        telefono="+54 11 4785-1234",
        email="info@automotrizbelgrano.com.ar",
        cuit="30-68954122-3",
        especialidad="Mecánica General, Suspensión y Alineación 3D",
        estado="aprobado",
        calificacion_promedio=4.7,
        total_calificaciones=32,
        horario_atencion="Lun a Vie 08:30 - 19:00",
        latitud=-34.5615,
        longitud=-58.4563
    )
    taller3 = Taller(
        nombre="Mecánica Integral Norte",
        direccion="Av. Maipú 950, Vicente López",
        telefono="+54 11 4791-5566",
        email="admin@mecanicanorte.com.ar",
        cuit="33-78451296-9",
        especialidad="Motores y Cajas Automáticas",
        estado="pendiente", # Pending approval for Super Admin demo
        calificacion_promedio=4.5,
        total_calificaciones=14,
        horario_atencion="Lun a Vie 08:00 - 18:00",
        latitud=-34.5312,
        longitud=-58.4789
    )
    db.session.add_all([taller1, taller2, taller3])
    db.session.commit()

    # 2. Proveedores Asistencia
    prov1 = ProveedorAsistencia(
        nombre="Grúas & Auxilio Rápido 24hs",
        telefono="+54 11 3344-9988",
        email="emergencias@gruasrapidas24.com",
        tipos_servicio="Grúa de plataforma, Mecánica ligera, Remolque pesado",
        cobertura_zona="CABA, Zona Norte y Zona Oeste",
        estado="disponible",
        latitud=-34.5821,
        longitud=-58.4201,
        calificacion_promedio=4.9,
        unidades_disponibles=5
    )
    prov2 = ProveedorAsistencia(
        nombre="Auxilio Baterías & Gomería Móvil Express",
        telefono="+54 11 2233-7766",
        email="soporte@auxilioexpress.com",
        tipos_servicio="Batería descargada (arrancador/cambio in situ), Neumático pinchado, Carga de combustible",
        cobertura_zona="CABA y Primer cordón del conurbano",
        estado="disponible",
        latitud=-34.6150,
        longitud=-58.4330,
        calificacion_promedio=4.8,
        unidades_disponibles=3
    )
    db.session.add_all([prov1, prov2])
    db.session.commit()

    # 3. Usuarios (Todos los roles del diagrama de casos de uso)
    u_propietario = User(
        username="juan_perez",
        nombre_completo="Juan Carlos Pérez",
        email="juan.perez@email.com",
        telefono="+54 11 5566-7788",
        rol="propietario",
        avatar="https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=120"
    )
    u_admin_taller = User(
        username="admin_martin",
        nombre_completo="Martín Rodríguez",
        email="martin@tallersanmartin.com.ar",
        telefono="+54 11 4522-8900",
        rol="admin_taller",
        taller_id=taller1.id,
        avatar="https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=120"
    )
    u_mecanico = User(
        username="mecanico_lucas",
        nombre_completo="Lucas Gómez",
        email="lucas.mecanica@tallersanmartin.com.ar",
        telefono="+54 11 6789-0123",
        rol="mecanico",
        taller_id=taller1.id,
        avatar="https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?w=120"
    )
    u_asistencia = User(
        username="auxilio_remolque",
        nombre_completo="Carlos Méndez (Operador Auxilio)",
        email="operaciones@gruasrapidas24.com",
        telefono="+54 11 3344-9988",
        rol="provedor_asistencia",
        proveedor_id=prov1.id,
        avatar="https://images.unsplash.com/photo-1500648767791-00dcc994a43e?w=120"
    )
    u_super_admin = User(
        username="super_admin",
        nombre_completo="Lic. Fernando Torres (Super Admin)",
        email="admin@carsos.com.ar",
        telefono="+54 11 4000-1000",
        rol="super_admin",
        avatar="https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?w=120"
    )
    u_propietario.set_password("carsos123")
    u_admin_taller.set_password("carsos123")
    u_mecanico.set_password("carsos123")
    u_asistencia.set_password("carsos123")
    u_super_admin.set_password("carsos123")

    db.session.add_all([u_propietario, u_admin_taller, u_mecanico, u_asistencia, u_super_admin])
    db.session.commit()

    # 4. Vehículos del Propietario
    v1 = Vehiculo(
        propietario_id=u_propietario.id,
        patente="AC 452 XY",
        marca="Ford",
        modelo="Fiesta Kinetic Titanium",
        anio=2018,
        kilometraje=69200,
        combustible="Nafta",
        poliza_seguro="La Segunda - Todo Riesgo Premium (Póliza #88921)",
        color="Gris Grafito",
        nro_chasis="8AFB1982736412"
    )
    v2 = Vehiculo(
        propietario_id=u_propietario.id,
        patente="AE 789 OP",
        marca="Toyota",
        modelo="Hilux 2.8 D-4D 4x4",
        anio=2021,
        kilometraje=45600,
        combustible="Diesel",
        poliza_seguro="Federación Patronal - Terceros Completo",
        color="Blanco Polar",
        nro_chasis="8AJF8273649182"
    )
    v3 = Vehiculo(
        propietario_id=u_propietario.id,
        patente="AA 123 CD",
        marca="Volkswagen",
        modelo="Gol Trend Highline 1.6",
        anio=2016,
        kilometraje=112400,
        combustible="Nafta",
        poliza_seguro="San Cristóbal - Cobertura C",
        color="Rojo Flash",
        nro_chasis="8AWZZZ8129038"
    )
    db.session.add_all([v1, v2, v3])
    db.session.commit()

    # 5. Mantenimientos (Historial de services y alertas de km)
    m1 = Mantenimiento(
        vehiculo_id=v1.id,
        usuario_id=u_propietario.id,
        taller_id=taller1.id,
        taller_nombre=taller1.nombre,
        tipo_servicio="Service Oficial 60.000 KM (Aceite sintético + 4 filtros)",
        descripcion="Cambio de aceite Castrol Magnatec 5W30, filtro de aceite, filtro de aire motor, filtro de habitáculo y filtro de combustible.",
        fecha="2025-11-15",
        kilometraje=60100,
        proximo_kilometraje=70000, # Near 69,200 km -> Triggers Proximity Alert!
        costo=125000.0
    )
    m2 = Mantenimiento(
        vehiculo_id=v1.id,
        usuario_id=u_propietario.id,
        taller_id=taller1.id,
        taller_nombre=taller1.nombre,
        tipo_servicio="Pastillas de Freno Delanteras y Líquido DOT4",
        descripcion="Reemplazo de pastillas de freno Bosch cerámicas y purgado completo de líquido de frenos.",
        fecha="2026-03-10",
        kilometraje=65000,
        proximo_kilometraje=85000,
        costo=85000.0
    )
    m3 = Mantenimiento(
        vehiculo_id=v2.id,
        usuario_id=u_propietario.id,
        taller_id=taller2.id,
        taller_nombre=taller2.nombre,
        tipo_servicio="Service Preventivo 40.000 KM + Alineación 3D",
        descripcion="Aceite sintético 5W40 para diésel, engrase general de cardán y tren delantero, alineación computarizada y balanceo de 4 ruedas.",
        fecha="2026-01-20",
        kilometraje=40200,
        proximo_kilometraje=50000,
        costo=185000.0
    )
    db.session.add_all([m1, m2, m3])
    db.session.commit()

    # 6. Inventario de Repuestos (para Taller San Martín)
    repuestos = [
        InventarioRepuesto(taller_id=taller1.id, codigo="ACE-5W30-4L", nombre="Aceite Castrol Magnatec 5W30 (Bidón 4L)", categoria="Lubricantes", stock_actual=14, stock_minimo=5, precio_unitario=48500.0, ubicacion="Estantería A1"),
        InventarioRepuesto(taller_id=taller1.id, codigo="FIL-MOT-FIE", nombre="Filtro de Aceite Mann W712/73 (Ford/VW)", categoria="Filtros", stock_actual=8, stock_minimo=4, precio_unitario=14200.0, ubicacion="Estantería B2"),
        InventarioRepuesto(taller_id=taller1.id, codigo="PAS-FRN-DEL", nombre="Pastillas de Freno Bosch Delanteras (Ford Fiesta/Ka)", categoria="Frenos", stock_actual=2, stock_minimo=3, precio_unitario=42000.0, ubicacion="Gavetero C3"), # Under min stock!
        InventarioRepuesto(taller_id=taller1.id, codigo="COR-DIS-KIT", nombre="Kit Distribución Gates + Bomba de Agua (Sigma 1.6)", categoria="Motor", stock_actual=3, stock_minimo=2, precio_unitario=135000.0, ubicacion="Estantería D1"),
        InventarioRepuesto(taller_id=taller1.id, codigo="BUJ-IRID-NGK", nombre="Bujías Iridium NGK Laser (Juego x4)", categoria="Encendido", stock_actual=1, stock_minimo=3, precio_unitario=38000.0, ubicacion="Gavetero C1"), # Under min stock!
        InventarioRepuesto(taller_id=taller1.id, codigo="LIQ-DOT4-1L", nombre="Líquido de Frenos Wagner DOT4 (1 Litro)", categoria="Fluidos", stock_actual=10, stock_minimo=4, precio_unitario=12500.0, ubicacion="Estantería A3"),
        InventarioRepuesto(taller_id=taller1.id, codigo="LIQ-REF-50", nombre="Líquido Refrigerante Tir Organico Rosa 50/50", categoria="Fluidos", stock_actual=15, stock_minimo=6, precio_unitario=16000.0, ubicacion="Estantería A4")
    ]
    db.session.add_all(repuestos)
    db.session.commit()

    # 7. Órdenes de Trabajo (Taller & Mecánico)
    ot1 = OrdenTrabajo(
        numero_orden="OT-2026-00104",
        vehiculo_id=v1.id,
        taller_id=taller1.id,
        mecanico_id=u_mecanico.id,
        descripcion_problema="El cliente reporta zumbido en tren delantero al frenar y luz de check intermitente.",
        diagnostico="Desgaste normal en pastillas de freno delanteras al 15% restante. Se escanea ECU y arroja código P0133 (sensor de oxígeno con respuesta lenta). Se limpiaron contactos y probó sin fallas.",
        estado="Finalizado",
        costo_mano_obra=35000.0,
        costo_repuestos=50000.0,
        costo_total=85000.0,
        repuestos_usados="Pastillas Bosch Cerámicas + Limpia Inyectores",
        fecha_ingreso=datetime.utcnow() - timedelta(days=20),
        fecha_estimada="2026-03-11",
        fecha_finalizacion=datetime.utcnow() - timedelta(days=19)
    )
    ot2 = OrdenTrabajo(
        numero_orden="OT-2026-00128",
        vehiculo_id=v3.id,
        taller_id=taller1.id,
        mecanico_id=u_mecanico.id,
        descripcion_problema="Pérdida de líquido refrigerante por base del termostato y pedal de embrague con recorrido muy alto.",
        diagnostico="Cuerpo termostato plástico con fisura por fatiga térmica. Embrague con desgaste avanzado en disco y crapodina hidráulica.",
        estado="En Reparacion",
        costo_mano_obra=95000.0,
        costo_repuestos=140000.0,
        costo_total=235000.0,
        repuestos_usados="Kit embrague Valeo 1.6 + Cuerpo termostato de aluminio + Refrigerante rosa",
        fecha_ingreso=datetime.utcnow() - timedelta(days=2),
        fecha_estimada="2026-10-04",
        fecha_finalizacion=None
    )
    db.session.add_all([ot1, ot2])
    db.session.commit()

    # 8. Presupuestos (Cotizaciones solicitadas por Propietario a Talleres)
    p1 = Presupuesto(
        vehiculo_id=v1.id,
        propietario_id=u_propietario.id,
        taller_id=taller1.id,
        descripcion_problema="Cotización para cambio de kit de distribución completo y bomba de agua a los 70.000 KM.",
        monto_estimado=210000.0,
        detalle_items="1. Kit Correa y Tensor Gates original ($135.000)\n2. Bomba de agua Dolz ($45.000)\n3. Mano de obra calificada y puesta a punto ($30.000)",
        estado="aceptado",
        fecha_solicitud=datetime.utcnow() - timedelta(days=5),
        fecha_respuesta=datetime.utcnow() - timedelta(days=4)
    )
    p2 = Presupuesto(
        vehiculo_id=v2.id,
        propietario_id=u_propietario.id,
        taller_id=taller2.id,
        descripcion_problema="Instalación de barra de enganche reforzada para trailer y conector eléctrico homologado.",
        monto_estimado=175000.0,
        detalle_items="1. Enganche Bacco Bracco 3500kg ($120.000)\n2. Módulo electrónico can-bus para luces ($25.000)\n3. Mano de obra de instalación y fijación ($30.000)",
        estado="cotizado",
        fecha_solicitud=datetime.utcnow() - timedelta(days=1),
        fecha_respuesta=datetime.utcnow() - timedelta(hours=6)
    )
    db.session.add_all([p1, p2])
    db.session.commit()

    # 9. Solicitudes de Asistencia de Emergencia (SOS)
    sos1 = SolicitudAsistencia(
        vehiculo_id=v1.id,
        usuario_id=u_propietario.id,
        proveedor_id=prov1.id,
        tipo_asistencia="Grúa",
        descripcion="Rotura de manguera de radiador y pérdida total de refrigerante. El vehículo no enciende para evitar recalentamiento.",
        direccion_incidente="Av. del Libertador 4200 (frente al Rosedal), Palermo, CABA",
        latitud=-34.5710,
        longitud=-58.4180,
        estado="finalizada",
        telefono_contacto="+54 11 5566-7788",
        tiempo_estimado_min=20,
        fecha_solicitud=datetime.utcnow() - timedelta(days=15),
        fecha_cierre=datetime.utcnow() - timedelta(days=15, hours=-1)
    )
    sos2 = SolicitudAsistencia(
        vehiculo_id=v3.id,
        usuario_id=u_propietario.id,
        proveedor_id=prov2.id,
        tipo_asistencia="Batería",
        descripcion="Dejé las luces encendidas durante 3 horas y la batería se descargó por completo. Necesito puente de arranque.",
        direccion_incidente="Av. Corrientes 1450, San Nicolás, CABA",
        latitud=-34.6045,
        longitud=-58.3872,
        estado="en_camino",
        telefono_contacto="+54 11 5566-7788",
        tiempo_estimado_min=15,
        fecha_solicitud=datetime.utcnow() - timedelta(minutes=18),
        fecha_cierre=None
    )
    db.session.add_all([sos1, sos2])
    db.session.commit()

    # 10. Calificaciones de Servicio
    cal1 = Calificacion(
        usuario_id=u_propietario.id,
        taller_id=taller1.id,
        tipo_entidad="taller",
        puntuacion=5,
        comentario="Excelente atención de Martín y Lucas. El trabajo en el Ford Fiesta quedó impecable y me mostraron los repuestos viejos cambiados.",
        fecha=datetime.utcnow() - timedelta(days=18),
        moderado=True,
        reportado=False
    )
    cal2 = Calificacion(
        usuario_id=u_propietario.id,
        proveedor_id=prov1.id,
        tipo_entidad="asistencia",
        puntuacion=5,
        comentario="La grúa llegó en 18 minutos clavados. El chofer fue muy cuidadoso al subir el auto y me llevó directo al taller.",
        fecha=datetime.utcnow() - timedelta(days=14),
        moderado=True,
        reportado=False
    )
    db.session.add_all([cal1, cal2])
    db.session.commit()

    print("Seed data successfully inserted!")
