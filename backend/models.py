from datetime import datetime
from flask_sqlalchemy import SQLAlchemy

db = SQLAlchemy()

from werkzeug.security import generate_password_hash, check_password_hash

class User(db.Model):
    __tablename__ = 'users'
    id = db.Column(db.Integer, primary_key=True)
    username = db.Column(db.String(80), unique=True, nullable=False)
    password_hash = db.Column(db.String(255), nullable=False, default=lambda: generate_password_hash('autohub123'))
    nombre_completo = db.Column(db.String(120), nullable=False)
    email = db.Column(db.String(120), unique=True, nullable=False)
    telefono = db.Column(db.String(50), nullable=True)
    rol = db.Column(db.String(50), nullable=False) # 'propietario', 'admin_taller', 'mecanico', 'provedor_asistencia', 'super_admin'
    taller_id = db.Column(db.Integer, db.ForeignKey('talleres.id'), nullable=True)
    proveedor_id = db.Column(db.Integer, db.ForeignKey('proveedores_asistencia.id'), nullable=True)
    avatar = db.Column(db.String(255), nullable=True)
    fecha_creacion = db.Column(db.DateTime, default=datetime.utcnow)

    def set_password(self, password):
        self.password_hash = generate_password_hash(password)

    def check_password(self, password):
        if not self.password_hash:
            return False
        return check_password_hash(self.password_hash, password)

    def to_dict(self):
        fecha_str = None
        if self.fecha_creacion:
            fecha_str = (
                self.fecha_creacion.strftime('%Y-%m-%d %H:%M')
                if hasattr(self.fecha_creacion, 'strftime')
                else str(self.fecha_creacion)
            )
        return {
            'id': self.id,
            'username': self.username,
            'nombre_completo': self.nombre_completo,
            'email': self.email,
            'telefono': self.telefono,
            'rol': self.rol,
            'taller_id': self.taller_id,
            'proveedor_id': self.proveedor_id,
            'avatar': self.avatar,
            'fecha_creacion': fecha_str
        }

class Taller(db.Model):
    __tablename__ = 'talleres'
    id = db.Column(db.Integer, primary_key=True)
    nombre = db.Column(db.String(150), nullable=False)
    direccion = db.Column(db.String(200), nullable=False)
    telefono = db.Column(db.String(50), nullable=False)
    email = db.Column(db.String(120), nullable=False)
    cuit = db.Column(db.String(30), nullable=True)
    especialidad = db.Column(db.String(150), default="Mecánica Integral")
    estado = db.Column(db.String(50), default="aprobado") # 'pendiente', 'aprobado', 'suspendido'
    calificacion_promedio = db.Column(db.Float, default=4.8)
    total_calificaciones = db.Column(db.Integer, default=0)
    horario_atencion = db.Column(db.String(100), default="Lun a Vie 08:00 - 18:00")
    latitud = db.Column(db.Float, default=-34.6037)
    longitud = db.Column(db.Float, default=-58.3816)

    def to_dict(self):
        try:
            admin_user = User.query.filter_by(taller_id=self.id, rol='admin_taller').first()
        except Exception:
            admin_user = None
        return {
            'id': self.id,
            'nombre': self.nombre,
            'direccion': self.direccion,
            'telefono': self.telefono,
            'email': self.email,
            'cuit': self.cuit,
            'especialidad': self.especialidad,
            'estado': self.estado,
            'calificacion_promedio': round(self.calificacion_promedio, 1) if self.calificacion_promedio is not None else 4.8,
            'total_calificaciones': self.total_calificaciones if self.total_calificaciones is not None else 0,
            'horario_atencion': self.horario_atencion,
            'latitud': self.latitud,
            'longitud': self.longitud,
            'admin_usuario': {
                'id': admin_user.id,
                'username': admin_user.username,
                'nombre_completo': admin_user.nombre_completo,
                'email': admin_user.email,
                'telefono': admin_user.telefono
            } if admin_user else None
        }

class ProveedorAsistencia(db.Model):
    __tablename__ = 'proveedores_asistencia'
    id = db.Column(db.Integer, primary_key=True)
    nombre = db.Column(db.String(150), nullable=False)
    telefono = db.Column(db.String(50), nullable=False)
    email = db.Column(db.String(120), nullable=False)
    tipos_servicio = db.Column(db.String(255), default="Grúa, Mecánica ligera, Batería, Neumáticos, Combustible")
    cobertura_zona = db.Column(db.String(150), default="AMBA y alrededores")
    estado = db.Column(db.String(50), default="disponible") # 'disponible', 'ocupado', 'inactivo'
    latitud = db.Column(db.Float, default=-34.6080)
    longitud = db.Column(db.Float, default=-58.3750)
    calificacion_promedio = db.Column(db.Float, default=4.9)
    unidades_disponibles = db.Column(db.Integer, default=4)

    def to_dict(self):
        return {
            'id': self.id,
            'nombre': self.nombre,
            'telefono': self.telefono,
            'email': self.email,
            'tipos_servicio': self.tipos_servicio,
            'cobertura_zona': self.cobertura_zona,
            'estado': self.estado,
            'latitud': self.latitud,
            'longitud': self.longitud,
            'calificacion_promedio': round(self.calificacion_promedio, 1),
            'unidades_disponibles': self.unidades_disponibles
        }

class Vehiculo(db.Model):
    __tablename__ = 'vehiculos'
    id = db.Column(db.Integer, primary_key=True)
    propietario_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    patente = db.Column(db.String(20), unique=True, nullable=False)
    marca = db.Column(db.String(50), nullable=False)
    modelo = db.Column(db.String(50), nullable=False)
    anio = db.Column(db.Integer, nullable=False)
    kilometraje = db.Column(db.Integer, default=0)
    combustible = db.Column(db.String(30), default="Nafta") # 'Nafta', 'Diesel', 'GNC', 'Híbrido', 'Eléctrico'
    poliza_seguro = db.Column(db.String(100), default="La Segunda - Todo Riesgo")
    color = db.Column(db.String(40), default="Gris")
    nro_chasis = db.Column(db.String(50), nullable=True)
    fecha_registro = db.Column(db.DateTime, default=datetime.utcnow)

    # Relationships
    propietario = db.relationship('User', backref=db.backref('vehiculos', lazy=True))

    def to_dict(self):
        return {
            'id': self.id,
            'propietario_id': self.propietario_id,
            'propietario_nombre': self.propietario.nombre_completo if self.propietario else 'N/A',
            'patente': self.patente,
            'marca': self.marca,
            'modelo': self.modelo,
            'anio': self.anio,
            'kilometraje': self.kilometraje,
            'combustible': self.combustible,
            'poliza_seguro': self.poliza_seguro,
            'color': self.color,
            'nro_chasis': self.nro_chasis,
            'fecha_registro': self.fecha_registro.strftime('%Y-%m-%d') if self.fecha_registro else None
        }

class Mantenimiento(db.Model):
    __tablename__ = 'mantenimientos'
    id = db.Column(db.Integer, primary_key=True)
    vehiculo_id = db.Column(db.Integer, db.ForeignKey('vehiculos.id'), nullable=False)
    usuario_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=True)
    taller_id = db.Column(db.Integer, db.ForeignKey('talleres.id'), nullable=True)
    tipo_servicio = db.Column(db.String(100), nullable=False) # e.g., 'Cambio de Aceite y Filtros', 'Frenos', 'Distribución'
    descripcion = db.Column(db.Text, nullable=True)
    fecha = db.Column(db.String(20), nullable=False)
    kilometraje = db.Column(db.Integer, nullable=False)
    proximo_kilometraje = db.Column(db.Integer, nullable=True)
    costo = db.Column(db.Float, default=0.0)
    taller_nombre = db.Column(db.String(150), default="Taller Oficial")

    vehiculo = db.relationship('Vehiculo', backref=db.backref('mantenimientos', cascade="all, delete-orphan", lazy=True))

    def to_dict(self):
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_patente': self.vehiculo.patente if self.vehiculo else 'N/A',
            'vehiculo_modelo': f"{self.vehiculo.marca} {self.vehiculo.modelo}" if self.vehiculo else 'N/A',
            'tipo_servicio': self.tipo_servicio,
            'descripcion': self.descripcion,
            'fecha': self.fecha,
            'kilometraje': self.kilometraje,
            'proximo_kilometraje': self.proximo_kilometraje,
            'costo': self.costo,
            'taller_id': self.taller_id,
            'taller_nombre': self.taller_nombre
        }


class NotificacionMantenimiento(db.Model):
    __tablename__ = 'notificaciones_mantenimiento'
    id = db.Column(db.Integer, primary_key=True)
    usuario_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    vehiculo_id = db.Column(db.Integer, db.ForeignKey('vehiculos.id', ondelete='CASCADE'), nullable=False)
    mantenimiento_id = db.Column(db.Integer, db.ForeignKey('mantenimientos.id', ondelete='CASCADE'), nullable=False)
    fecha_confirmacion = db.Column(db.DateTime, default=datetime.utcnow)
    __table_args__ = (
        db.UniqueConstraint('usuario_id', 'vehiculo_id', 'mantenimiento_id', name='uq_notificacion_mantenimiento'),
    )
    def to_dict(self):
        return {
            'id': self.id,
            'usuario_id': self.usuario_id,
            'vehiculo_id': self.vehiculo_id,
            'mantenimiento_id': self.mantenimiento_id,
            'fecha_confirmacion': self.fecha_confirmacion.strftime('%Y-%m-%d %H:%M:%S') if self.fecha_confirmacion else None
        }


class Presupuesto(db.Model):
    __tablename__ = 'presupuestos'
    id = db.Column(db.Integer, primary_key=True)
    vehiculo_id = db.Column(db.Integer, db.ForeignKey('vehiculos.id'), nullable=False)
    propietario_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    taller_id = db.Column(db.Integer, db.ForeignKey('talleres.id'), nullable=False)
    descripcion_problema = db.Column(db.Text, nullable=False)
    monto_estimado = db.Column(db.Float, default=0.0)
    detalle_items = db.Column(db.Text, nullable=True) # JSON or formatted string
    estado = db.Column(db.String(50), default="pendiente") # 'pendiente', 'cotizado', 'aceptado', 'rechazado'
    fecha_solicitud = db.Column(db.DateTime, default=datetime.utcnow)
    fecha_respuesta = db.Column(db.DateTime, nullable=True)

    vehiculo = db.relationship('Vehiculo', backref=db.backref('presupuestos', lazy=True))
    taller = db.relationship('Taller', backref=db.backref('presupuestos', lazy=True))
    propietario = db.relationship('User', backref=db.backref('presupuestos', lazy=True))

    def to_dict(self):
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_info': f"{self.vehiculo.marca} {self.vehiculo.modelo} ({self.vehiculo.patente})" if self.vehiculo else 'N/A',
            'propietario_id': self.propietario_id,
            'propietario_nombre': self.propietario.nombre_completo if self.propietario else 'N/A',
            'taller_id': self.taller_id,
            'taller_nombre': self.taller.nombre if self.taller else 'N/A',
            'descripcion_problema': self.descripcion_problema,
            'monto_estimado': self.monto_estimado,
            'detalle_items': self.detalle_items,
            'estado': self.estado,
            'fecha_solicitud': self.fecha_solicitud.strftime('%Y-%m-%d %H:%M') if self.fecha_solicitud else None,
            'fecha_respuesta': self.fecha_respuesta.strftime('%Y-%m-%d %H:%M') if self.fecha_respuesta else None
        }

class OrdenTrabajo(db.Model):
    __tablename__ = 'ordenes_trabajo'
    id = db.Column(db.Integer, primary_key=True)
    numero_orden = db.Column(db.String(50), unique=True, nullable=False)
    vehiculo_id = db.Column(db.Integer, db.ForeignKey('vehiculos.id'), nullable=False)
    taller_id = db.Column(db.Integer, db.ForeignKey('talleres.id'), nullable=False)
    mecanico_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=True)
    descripcion_problema = db.Column(db.Text, nullable=False)
    diagnostico = db.Column(db.Text, nullable=True)
    estado = db.Column(db.String(50), default="Ingresado") # 'Ingresado', 'En Diagnostico', 'En Reparacion', 'Esperando Repuestos', 'Finalizado', 'Entregado'
    costo_mano_obra = db.Column(db.Float, default=0.0)
    costo_repuestos = db.Column(db.Float, default=0.0)
    costo_total = db.Column(db.Float, default=0.0)
    repuestos_usados = db.Column(db.Text, nullable=True)
    fecha_ingreso = db.Column(db.DateTime, default=datetime.utcnow)
    fecha_estimada = db.Column(db.String(20), nullable=True)
    fecha_finalizacion = db.Column(db.DateTime, nullable=True)

    vehiculo = db.relationship('Vehiculo', backref=db.backref('ordenes_trabajo', lazy=True))
    taller = db.relationship('Taller', backref=db.backref('ordenes_trabajo', lazy=True))
    mecanico = db.relationship('User', backref=db.backref('ordenes_asignadas', lazy=True))

    def to_dict(self):
        return {
            'id': self.id,
            'numero_orden': self.numero_orden,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_info': f"{self.vehiculo.marca} {self.vehiculo.modelo} ({self.vehiculo.patente})" if self.vehiculo else 'N/A',
            'propietario_nombre': self.vehiculo.propietario.nombre_completo if self.vehiculo and self.vehiculo.propietario else 'N/A',
            'propietario_telefono': self.vehiculo.propietario.telefono if self.vehiculo and self.vehiculo.propietario else 'N/A',
            'taller_id': self.taller_id,
            'taller_nombre': self.taller.nombre if self.taller else 'N/A',
            'mecanico_id': self.mecanico_id,
            'mecanico_nombre': self.mecanico.nombre_completo if self.mecanico else 'Sin asignar',
            'descripcion_problema': self.descripcion_problema,
            'diagnostico': self.diagnostico,
            'estado': self.estado,
            'costo_mano_obra': self.costo_mano_obra,
            'costo_repuestos': self.costo_repuestos,
            'costo_total': self.costo_total,
            'repuestos_usados': self.repuestos_usados,
            'fecha_ingreso': self.fecha_ingreso.strftime('%Y-%m-%d %H:%M') if self.fecha_ingreso else None,
            'fecha_estimada': self.fecha_estimada,
            'fecha_finalizacion': self.fecha_finalizacion.strftime('%Y-%m-%d %H:%M') if self.fecha_finalizacion else None
        }

class InventarioRepuesto(db.Model):
    __tablename__ = 'inventario_repuestos'
    id = db.Column(db.Integer, primary_key=True)
    taller_id = db.Column(db.Integer, db.ForeignKey('talleres.id'), nullable=False)
    codigo = db.Column(db.String(50), nullable=False)
    nombre = db.Column(db.String(150), nullable=False)
    categoria = db.Column(db.String(80), default="Mantenimiento") # 'Filtros', 'Frenos', 'Lubricantes', 'Suspensión', 'Encendido'
    stock_actual = db.Column(db.Integer, default=0)
    stock_minimo = db.Column(db.Integer, default=5)
    precio_unitario = db.Column(db.Float, default=0.0)
    ubicacion = db.Column(db.String(50), default="Estante A1")

    taller = db.relationship('Taller', backref=db.backref('inventario', lazy=True))

    def to_dict(self):
        return {
            'id': self.id,
            'taller_id': self.taller_id,
            'codigo': self.codigo,
            'nombre': self.nombre,
            'categoria': self.categoria,
            'stock_actual': self.stock_actual,
            'stock_minimo': self.stock_minimo,
            'precio_unitario': self.precio_unitario,
            'ubicacion': self.ubicacion,
            'alerta_reposicion': self.stock_actual <= self.stock_minimo
        }

class SolicitudAsistencia(db.Model):
    __tablename__ = 'solicitudes_asistencia'
    id = db.Column(db.Integer, primary_key=True)
    vehiculo_id = db.Column(db.Integer, db.ForeignKey('vehiculos.id'), nullable=False)
    usuario_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    proveedor_id = db.Column(db.Integer, db.ForeignKey('proveedores_asistencia.id'), nullable=True)
    tipo_asistencia = db.Column(db.String(50), nullable=False) # 'Grúa', 'Mecánica Ligera', 'Batería', 'Neumático', 'Combustible', 'Cerrajería'
    descripcion = db.Column(db.Text, nullable=True)
    direccion_incidente = db.Column(db.String(200), nullable=False)
    latitud = db.Column(db.Float, default=-34.6037)
    longitud = db.Column(db.Float, default=-58.3816)
    estado = db.Column(db.String(50), default="solicitada") # 'solicitada', 'asignada', 'en_camino', 'en_lugar', 'finalizada', 'cancelada'
    telefono_contacto = db.Column(db.String(50), nullable=False)
    tiempo_estimado_min = db.Column(db.Integer, default=25)
    fecha_solicitud = db.Column(db.DateTime, default=datetime.utcnow)
    fecha_cierre = db.Column(db.DateTime, nullable=True)
    # Seguimiento del móvil (simulado): punto de partida y momento en que salió hacia el incidente
    movil_origen_latitud = db.Column(db.Float, nullable=True)
    movil_origen_longitud = db.Column(db.Float, nullable=True)
    fecha_en_camino = db.Column(db.DateTime, nullable=True)

    vehiculo = db.relationship('Vehiculo', backref=db.backref('asistencias', lazy=True))
    usuario = db.relationship('User', backref=db.backref('asistencias_solicitadas', lazy=True))
    proveedor = db.relationship('ProveedorAsistencia', backref=db.backref('asistencias_atendidas', lazy=True))

    def to_dict(self):
        proveedor_confirmado = self.estado != 'solicitada' and self.proveedor is not None
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_info': f"{self.vehiculo.marca} {self.vehiculo.modelo} ({self.vehiculo.patente})" if self.vehiculo else 'N/A',
            'usuario_id': self.usuario_id,
            'usuario_nombre': self.usuario.nombre_completo if self.usuario else 'N/A',
            'proveedor_id': self.proveedor_id,
            'proveedor_nombre': self.proveedor.nombre if proveedor_confirmado else 'Buscando auxilio cercano...',
            'proveedor_telefono': self.proveedor.telefono if proveedor_confirmado else None,
            'tipo_asistencia': self.tipo_asistencia,
            'descripcion': self.descripcion,
            'direccion_incidente': self.direccion_incidente,
            'latitud': self.latitud,
            'longitud': self.longitud,
            'estado': self.estado,
            'telefono_contacto': self.telefono_contacto,
            'tiempo_estimado_min': self.tiempo_estimado_min,
            'fecha_solicitud': self.fecha_solicitud.strftime('%Y-%m-%d %H:%M') if self.fecha_solicitud else None,
            'fecha_cierre': self.fecha_cierre.strftime('%Y-%m-%d %H:%M') if self.fecha_cierre else None,
            'seguimiento': self.seguimiento_dict()
        }

    def seguimiento_dict(self):
        """Datos para el mapa de seguimiento del móvil (simulación basada en el ETA)."""
        if self.estado == 'solicitada':
            return {
                'origen_latitud': None,
                'origen_longitud': None,
                'segundos_en_camino': None,
                'duracion_total_seg': (self.tiempo_estimado_min or 0) * 60,
            }

        origen_lat = self.movil_origen_latitud
        origen_lng = self.movil_origen_longitud
        if origen_lat is None or origen_lng is None:
            if self.proveedor:
                origen_lat, origen_lng = self.proveedor.latitud, self.proveedor.longitud
            else:
                origen_lat, origen_lng = None, None

        segundos_en_camino = None
        if self.estado == 'en_camino':
            inicio = self.fecha_en_camino or self.fecha_solicitud
            if inicio:
                segundos_en_camino = max(0, int((datetime.utcnow() - inicio).total_seconds()))

        return {
            'origen_latitud': origen_lat,
            'origen_longitud': origen_lng,
            'segundos_en_camino': segundos_en_camino,
            'duracion_total_seg': (self.tiempo_estimado_min or 0) * 60,
        }

class Calificacion(db.Model):
    __tablename__ = 'calificaciones'
    id = db.Column(db.Integer, primary_key=True)
    usuario_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    taller_id = db.Column(db.Integer, db.ForeignKey('talleres.id'), nullable=True)
    proveedor_id = db.Column(db.Integer, db.ForeignKey('proveedores_asistencia.id'), nullable=True)
    tipo_entidad = db.Column(db.String(50), nullable=False) # 'taller', 'asistencia'
    puntuacion = db.Column(db.Integer, nullable=False) # 1 a 5
    comentario = db.Column(db.Text, nullable=True)
    fecha = db.Column(db.DateTime, default=datetime.utcnow)
    moderado = db.Column(db.Boolean, default=False)
    reportado = db.Column(db.Boolean, default=False)

    usuario = db.relationship('User', backref=db.backref('calificaciones_hechas', lazy=True))
    taller = db.relationship('Taller', backref=db.backref('calificaciones', lazy=True))
    proveedor = db.relationship('ProveedorAsistencia', backref=db.backref('calificaciones', lazy=True))

    def to_dict(self):
        destino_nombre = "N/A"
        if self.tipo_entidad == 'taller' and self.taller:
            destino_nombre = self.taller.nombre
        elif self.tipo_entidad == 'asistencia' and self.proveedor:
            destino_nombre = self.proveedor.nombre

        return {
            'id': self.id,
            'usuario_id': self.usuario_id,
            'usuario_nombre': self.usuario.nombre_completo if self.usuario else 'Usuario',
            'taller_id': self.taller_id,
            'proveedor_id': self.proveedor_id,
            'tipo_entidad': self.tipo_entidad,
            'destino_nombre': destino_nombre,
            'puntuacion': self.puntuacion,
            'comentario': self.comentario,
            'fecha': self.fecha.strftime('%Y-%m-%d %H:%M') if self.fecha else None,
            'moderado': self.moderado,
            'reportado': self.reportado
        }
