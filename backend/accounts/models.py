from datetime import datetime
from django.db import models
from werkzeug.security import generate_password_hash, check_password_hash


def _fmt_dt(val, fmt='%Y-%m-%d %H:%M'):
    if val is None:
        return None
    if hasattr(val, 'strftime'):
        return val.strftime(fmt)
    return str(val)


class User(models.Model):
    username = models.CharField(max_length=80, unique=True)
    password_hash = models.CharField(max_length=255)
    nombre_completo = models.CharField(max_length=120)
    email = models.CharField(max_length=120, unique=True)
    telefono = models.CharField(max_length=50, null=True, blank=True)
    rol = models.CharField(max_length=50)  # propietario, mecanico, admin_taller, proveedor_asistencia, superadmin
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
            'fecha_creacion': _fmt_dt(self.fecha_creacion),
        }
