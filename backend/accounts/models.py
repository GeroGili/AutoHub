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
