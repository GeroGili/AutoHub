from datetime import datetime
from django.db import models
from werkzeug.security import generate_password_hash, check_password_hash


def _fmt_dt(val, fmt='%Y-%m-%d %H:%M'):
    if val is None:
        return None
    if hasattr(val, 'strftime'):
        return val.strftime(fmt)
    return str(val)


class Suscripcion(models.Model):
    codigo = models.CharField(max_length=50, unique=True)
    nombre = models.CharField(max_length=80)
    publico = models.CharField(max_length=30)
    limite_vehiculos = models.IntegerField(null=True, blank=True)
    limite_eventos_mes = models.IntegerField(null=True, blank=True)
    limite_servicios = models.IntegerField(null=True, blank=True)
    incluye_estadisticas = models.BooleanField(default=False)
    incluye_sucursales = models.BooleanField(default=False)
    incluye_integraciones = models.BooleanField(default=False)
    descripcion = models.TextField(null=True, blank=True)
    precio_mensual = models.FloatField(default=0.0)
    activo = models.BooleanField(default=True)
    solo_super_admin = models.BooleanField(default=False)
    fecha_creacion = models.DateTimeField(default=datetime.utcnow)

    class Meta:
        db_table = 'suscripciones'
        managed = False

    def __str__(self):
        return f"{self.publico} - {self.nombre} ({self.codigo})"

    def to_dict(self):
        return {
            'id': self.id,
            'codigo': self.codigo,
            'nombre': self.nombre,
            'publico': self.publico,
            'limite_vehiculos': self.limite_vehiculos,
            'limite_eventos_mes': self.limite_eventos_mes,
            'limite_servicios': self.limite_servicios,
            'incluye_estadisticas': bool(self.incluye_estadisticas),
            'incluye_sucursales': bool(self.incluye_sucursales),
            'incluye_integraciones': bool(self.incluye_integraciones),
            'descripcion': self.descripcion,
            'precio_mensual': float(self.precio_mensual or 0),
            'activo': bool(self.activo),
            'solo_super_admin': bool(self.solo_super_admin),
        }


class User(models.Model):
    username = models.CharField(max_length=80, unique=True)
    password_hash = models.CharField(max_length=255)
    nombre_completo = models.CharField(max_length=120)
    email = models.CharField(max_length=120, unique=True)
    telefono = models.CharField(max_length=50, null=True, blank=True)
    rol = models.CharField(max_length=50)  # propietario, mecanico, admin_taller, provedor_asistencia, super_admin
    taller = models.ForeignKey(
        'talleres.Taller',
        db_column='taller_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='usuarios',
    )
    proveedor = models.ForeignKey(
        'asistencias.ProveedorAsistencia',
        db_column='proveedor_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='usuarios',
    )
    suscripcion = models.ForeignKey(
        Suscripcion,
        db_column='suscripcion_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='usuarios',
    )
    avatar = models.CharField(max_length=255, null=True, blank=True)
    fecha_creacion = models.DateTimeField(default=datetime.utcnow)

    class Meta:
        db_table = 'users'
        managed = False

    def __str__(self):
        return f"{self.username} ({self.rol})"

    def set_password(self, password):
        self.password_hash = generate_password_hash(password)

    def check_password(self, password):
        return check_password_hash(self.password_hash, password)

    def to_dict(self):
        suscripcion_data = None
        if self.suscripcion_id:
            try:
                if self.suscripcion:
                    suscripcion_data = self.suscripcion.to_dict()
            except Exception:
                suscripcion_data = None

        return {
            'id': self.id,
            'username': self.username,
            'nombre_completo': self.nombre_completo,
            'email': self.email,
            'telefono': self.telefono,
            'rol': self.rol,
            'taller_id': self.taller_id,
            'proveedor_id': self.proveedor_id,
            'suscripcion_id': self.suscripcion_id,
            'suscripcion': suscripcion_data,
            'avatar': self.avatar,
            'fecha_creacion': _fmt_dt(self.fecha_creacion),
        }


class PagoSuscripcion(models.Model):
    usuario = models.ForeignKey(
        User,
        db_column='usuario_id',
        on_delete=models.CASCADE,
        related_name='pagos_suscripcion',
    )
    suscripcion = models.ForeignKey(
        Suscripcion,
        db_column='suscripcion_id',
        on_delete=models.PROTECT,
        related_name='pagos',
    )
    monto = models.FloatField(default=0.0)
    moneda = models.CharField(max_length=10, default='ARS')
    estado = models.CharField(max_length=30, default='pendiente')
    mp_order_id = models.CharField(max_length=120, unique=True, null=True, blank=True)
    mp_payment_id = models.CharField(max_length=120, null=True, blank=True)
    detalle_estado = models.TextField(null=True, blank=True)
    es_simulacion = models.BooleanField(default=False)
    fecha_creacion = models.DateTimeField(default=datetime.utcnow)
    fecha_aprobacion = models.DateTimeField(null=True, blank=True)

    class Meta:
        db_table = 'pagos_suscripcion'
        managed = False

    def __str__(self):
        return f"Pago #{self.id} - {self.usuario_id} -> {self.suscripcion_id} ({self.estado})"

    def to_dict(self):
        plan_nombre = None
        plan_codigo = None
        try:
            if self.suscripcion_id and self.suscripcion:
                plan_nombre = self.suscripcion.nombre
                plan_codigo = self.suscripcion.codigo
        except Exception:
            pass

        usuario_nombre = None
        try:
            if self.usuario_id and self.usuario:
                usuario_nombre = self.usuario.nombre_completo
        except Exception:
            pass

        return {
            'id': self.id,
            'usuario_id': self.usuario_id,
            'usuario_nombre': usuario_nombre,
            'suscripcion_id': self.suscripcion_id,
            'plan_codigo': plan_codigo,
            'plan_nombre': plan_nombre,
            'monto': float(self.monto or 0),
            'moneda': self.moneda,
            'estado': self.estado,
            'mp_order_id': self.mp_order_id,
            'mp_payment_id': self.mp_payment_id,
            'detalle_estado': self.detalle_estado,
            'es_simulacion': bool(self.es_simulacion),
            'fecha_creacion': _fmt_dt(self.fecha_creacion),
            'fecha_aprobacion': _fmt_dt(self.fecha_aprobacion),
        }
