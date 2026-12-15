from datetime import datetime
from django.db import models


def _fmt_dt(val, fmt='%Y-%m-%d %H:%M'):
    if val is None:
        return None
    if hasattr(val, 'strftime'):
        return val.strftime(fmt)
    return str(val)


class Rubro(models.Model):
    nombre = models.CharField(max_length=100, unique=True)
    descripcion = models.CharField(max_length=255, null=True, blank=True)
    tipo = models.CharField(max_length=30, default='taller')  # taller, prestador, ambos
    activo = models.BooleanField(default=True)
    fecha_creacion = models.DateTimeField(null=True, blank=True)

    class Meta:
        db_table = 'rubros'
        managed = False

    def __str__(self):
        return self.nombre

    def to_dict(self):
        return {
            'id': self.id,
            'nombre': self.nombre,
            'descripcion': self.descripcion or '',
            'tipo': self.tipo or 'taller',
            'activo': bool(self.activo),
            'fecha_creacion': _fmt_dt(self.fecha_creacion),
        }


class Taller(models.Model):
    nombre = models.CharField(max_length=150)
    direccion = models.CharField(max_length=200)
    telefono = models.CharField(max_length=50)
    email = models.CharField(max_length=120)
    cuit = models.CharField(max_length=30, null=True, blank=True)
    rubro = models.ForeignKey(
        Rubro,
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        db_column='rubro_id',
        related_name='talleres',
    )
    especialidad = models.CharField(max_length=150, default='Mecánica Integral')
    estado = models.CharField(max_length=50, default='aprobado')  # pendiente, aprobado, suspendido
    calificacion_promedio = models.FloatField(default=4.8)
    total_calificaciones = models.IntegerField(default=0)
    horario_atencion = models.CharField(max_length=100, default='Lun a Vie 08:00 - 18:00')
    latitud = models.FloatField(default=-34.6037)
    longitud = models.FloatField(default=-58.3816)

    class Meta:
        db_table = 'talleres'
        managed = False

    def __str__(self):
        return self.nombre

    def to_dict(self):
        admin_usuario = None
        try:
            admin = self.usuarios.filter(rol='admin_taller').first()
            if admin:
                admin_usuario = {
                    'id': admin.id,
                    'username': admin.username,
                    'nombre_completo': admin.nombre_completo,
                    'email': admin.email,
                    'telefono': admin.telefono,
                }
        except Exception:
            admin_usuario = None

        rubro_nombre = None
        if self.rubro_id:
            try:
                rubro_nombre = self.rubro.nombre if self.rubro else None
            except Exception:
                rubro_nombre = None

        return {
            'id': self.id,
            'nombre': self.nombre,
            'direccion': self.direccion,
            'telefono': self.telefono,
            'email': self.email,
            'cuit': self.cuit,
            'rubro_id': self.rubro_id,
            'rubro_nombre': rubro_nombre,
            'especialidad': self.especialidad,
            'estado': self.estado,
            'calificacion_promedio': round(self.calificacion_promedio, 1) if self.calificacion_promedio is not None else 4.8,
            'total_calificaciones': self.total_calificaciones if self.total_calificaciones is not None else 0,
            'horario_atencion': self.horario_atencion,
            'latitud': self.latitud,
            'longitud': self.longitud,
            'admin_usuario': admin_usuario,
        }


class Presupuesto(models.Model):
    vehiculo = models.ForeignKey(
        'vehiculos.Vehiculo',
        db_column='vehiculo_id',
        on_delete=models.CASCADE,
        related_name='presupuestos',
    )
    propietario = models.ForeignKey(
        'accounts.User',
        db_column='propietario_id',
        on_delete=models.CASCADE,
        related_name='presupuestos',
    )
    taller = models.ForeignKey(
        Taller,
        db_column='taller_id',
        on_delete=models.CASCADE,
        related_name='presupuestos',
    )
    descripcion_problema = models.TextField()
    monto_estimado = models.FloatField(default=0.0)
    detalle_items = models.TextField(null=True, blank=True)
    estado = models.CharField(max_length=50, default='pendiente')  # pendiente, enviado, aprobado, rechazado
    fecha_solicitud = models.DateTimeField(default=datetime.utcnow)
    fecha_respuesta = models.DateTimeField(null=True, blank=True)

    class Meta:
        db_table = 'presupuestos'
        managed = False

    def to_dict(self):
        v_info = (
            f"{self.vehiculo.marca} {self.vehiculo.modelo} ({self.vehiculo.patente})"
            if self.vehiculo_id and self.vehiculo
            else 'N/A'
        )
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_info': v_info,
            'vehiculo_patente': self.vehiculo.patente if self.vehiculo_id else 'S/D',
            'vehiculo_modelo': f"{self.vehiculo.marca} {self.vehiculo.modelo}" if self.vehiculo_id else 'Desconocido',
            'propietario_id': self.propietario_id,
            'propietario_nombre': self.propietario.nombre_completo if self.propietario_id else 'Usuario',
            'taller_id': self.taller_id,
            'taller_nombre': self.taller.nombre if self.taller_id else 'Taller',
            'descripcion_problema': self.descripcion_problema,
            'monto_estimado': self.monto_estimado,
            'detalle_items': self.detalle_items,
            'estado': self.estado,
            'fecha_solicitud': _fmt_dt(self.fecha_solicitud),
            'fecha_respuesta': _fmt_dt(self.fecha_respuesta),
        }


class OrdenTrabajo(models.Model):
    numero_orden = models.CharField(max_length=50, unique=True)
    vehiculo = models.ForeignKey(
        'vehiculos.Vehiculo',
        db_column='vehiculo_id',
        on_delete=models.CASCADE,
        related_name='ordenes_trabajo',
    )
    taller = models.ForeignKey(
        Taller,
        db_column='taller_id',
        on_delete=models.CASCADE,
        related_name='ordenes_trabajo',
    )
    mecanico = models.ForeignKey(
        'accounts.User',
        db_column='mecanico_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='ordenes_asignadas',
    )
    descripcion_problema = models.TextField()
    diagnostico = models.TextField(null=True, blank=True)
    estado = models.CharField(max_length=50, default='Ingresado')
    costo_mano_obra = models.FloatField(default=0.0)
    costo_repuestos = models.FloatField(default=0.0)
    costo_total = models.FloatField(default=0.0)
    repuestos_usados = models.TextField(null=True, blank=True)
    fecha_ingreso = models.DateTimeField(default=datetime.utcnow)
    fecha_estimada = models.CharField(max_length=50, null=True, blank=True)
    fecha_finalizacion = models.DateTimeField(null=True, blank=True)

    class Meta:
        db_table = 'ordenes_trabajo'
        managed = False

    def to_dict(self):
        v_obj = self.vehiculo if self.vehiculo_id else None
        prop_obj = v_obj.propietario if v_obj and v_obj.propietario_id else None
        return {
            'id': self.id,
            'numero_orden': self.numero_orden,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_info': f"{v_obj.marca} {v_obj.modelo} ({v_obj.patente})" if v_obj else 'N/A',
            'vehiculo_patente': v_obj.patente if v_obj else 'S/D',
            'vehiculo_modelo': f"{v_obj.marca} {v_obj.modelo}" if v_obj else 'Vehículo',
            'propietario_nombre': prop_obj.nombre_completo if prop_obj else 'N/A',
            'propietario_telefono': prop_obj.telefono if prop_obj else 'N/A',
            'taller_id': self.taller_id,
            'taller_nombre': self.taller.nombre if self.taller_id else 'Taller',
            'mecanico_id': self.mecanico_id,
            'mecanico_nombre': self.mecanico.nombre_completo if self.mecanico_id and self.mecanico else 'Sin asignar',
            'descripcion_problema': self.descripcion_problema,
            'diagnostico': self.diagnostico,
            'estado': self.estado,
            'costo_mano_obra': self.costo_mano_obra,
            'costo_repuestos': self.costo_repuestos,
            'costo_total': self.costo_total,
            'repuestos_usados': self.repuestos_usados,
            'fecha_ingreso': _fmt_dt(self.fecha_ingreso),
            'fecha_estimada': self.fecha_estimada,
            'fecha_finalizacion': _fmt_dt(self.fecha_finalizacion),
        }


class InventarioRepuesto(models.Model):
    taller = models.ForeignKey(
        Taller,
        db_column='taller_id',
        on_delete=models.CASCADE,
        related_name='inventario',
    )
    codigo = models.CharField(max_length=50)
    nombre = models.CharField(max_length=150)
    categoria = models.CharField(max_length=80, default='Mantenimiento')
    stock_actual = models.IntegerField(default=0)
    stock_minimo = models.IntegerField(default=5)
    precio_unitario = models.FloatField(default=0.0)
    ubicacion = models.CharField(max_length=50, default='Estante A1')

    class Meta:
        db_table = 'inventario_repuestos'
        managed = False

    def to_dict(self):
        stock_act = self.stock_actual if self.stock_actual is not None else 0
        stock_min = self.stock_minimo if self.stock_minimo is not None else 5
        return {
            'id': self.id,
            'taller_id': self.taller_id,
            'codigo': self.codigo,
            'nombre': self.nombre,
            'categoria': self.categoria,
            'stock_actual': stock_act,
            'stock_minimo': stock_min,
            'precio_unitario': self.precio_unitario,
            'ubicacion': self.ubicacion,
            'alerta_reposicion': stock_act <= stock_min,
        }


class Calificacion(models.Model):
    usuario = models.ForeignKey(
        'accounts.User',
        db_column='usuario_id',
        on_delete=models.CASCADE,
        related_name='calificaciones_dadas',
    )
    taller = models.ForeignKey(
        Taller,
        db_column='taller_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='calificaciones',
    )
    proveedor = models.ForeignKey(
        'asistencias.ProveedorAsistencia',
        db_column='proveedor_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='calificaciones',
    )
    tipo_entidad = models.CharField(max_length=50)  # taller o proveedor_asistencia
    puntuacion = models.IntegerField()
    comentario = models.TextField(null=True, blank=True)
    fecha = models.DateTimeField(default=datetime.utcnow)
    moderado = models.BooleanField(default=False)
    reportado = models.BooleanField(default=False)

    class Meta:
        db_table = 'calificaciones'
        managed = False

    def to_dict(self):
        destino_nombre = 'General'
        if self.taller_id and self.taller:
            destino_nombre = self.taller.nombre
        elif self.proveedor_id and self.proveedor:
            destino_nombre = self.proveedor.nombre

        return {
            'id': self.id,
            'usuario_id': self.usuario_id,
            'usuario_nombre': self.usuario.nombre_completo if self.usuario_id else 'Anónimo',
            'taller_id': self.taller_id,
            'proveedor_id': self.proveedor_id,
            'destino_nombre': destino_nombre,
            'tipo_entidad': self.tipo_entidad,
            'puntuacion': self.puntuacion,
            'comentario': self.comentario,
            'fecha': _fmt_dt(self.fecha),
            'moderado': self.moderado,
            'reportado': self.reportado,
        }
