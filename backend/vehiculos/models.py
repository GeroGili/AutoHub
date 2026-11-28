from datetime import datetime
from django.db import models


def _fmt_dt(val, fmt='%Y-%m-%d'):
    if val is None:
        return None
    if hasattr(val, 'strftime'):
        return val.strftime(fmt)
    return str(val)


class Vehiculo(models.Model):
    propietario = models.ForeignKey(
        'accounts.User',
        db_column='propietario_id',
        on_delete=models.CASCADE,
        related_name='vehiculos',
    )
    patente = models.CharField(max_length=20, unique=True)
    marca = models.CharField(max_length=50)
    modelo = models.CharField(max_length=50)
    anio = models.IntegerField()
    kilometraje = models.IntegerField(default=0)
    combustible = models.CharField(max_length=30, default='Nafta')
    poliza_seguro = models.CharField(max_length=100, default='La Segunda - Todo Riesgo')
    color = models.CharField(max_length=40, default='Gris')
    nro_chasis = models.CharField(max_length=50, null=True, blank=True)
    fecha_registro = models.DateTimeField(default=datetime.utcnow)

    class Meta:
        db_table = 'vehiculos'
        managed = False

    def __str__(self):
        return f"{self.patente} - {self.marca} {self.modelo}"

    def to_dict(self):
        return {
            'id': self.id,
            'propietario_id': self.propietario_id,
            'propietario_nombre': self.propietario.nombre_completo if self.propietario_id else 'Desconocido',
            'patente': self.patente,
            'marca': self.marca,
            'modelo': self.modelo,
            'anio': self.anio,
            'kilometraje': self.kilometraje,
            'combustible': self.combustible,
            'poliza_seguro': self.poliza_seguro,
            'color': self.color,
            'nro_chasis': self.nro_chasis,
            'fecha_registro': _fmt_dt(self.fecha_registro, '%Y-%m-%d'),
        }


class Mantenimiento(models.Model):
    vehiculo = models.ForeignKey(
        Vehiculo,
        db_column='vehiculo_id',
        on_delete=models.CASCADE,
        related_name='mantenimientos',
    )
    usuario = models.ForeignKey(
        'accounts.User',
        db_column='usuario_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='mantenimientos_registrados',
    )
    taller = models.ForeignKey(
        'talleres.Taller',
        db_column='taller_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='mantenimientos',
    )
    tipo_servicio = models.CharField(max_length=100)
    descripcion = models.TextField(null=True, blank=True)
    fecha = models.CharField(max_length=20)
    kilometraje = models.IntegerField()
    proximo_kilometraje = models.IntegerField(null=True, blank=True)
    costo = models.FloatField(default=0.0)
    taller_nombre = models.CharField(max_length=150, default='Taller Oficial')

    class Meta:
        db_table = 'mantenimientos'
        managed = False

    def to_dict(self):
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_patente': self.vehiculo.patente if self.vehiculo_id else 'S/D',
            'vehiculo_modelo': f"{self.vehiculo.marca} {self.vehiculo.modelo}" if self.vehiculo_id else 'Desconocido',
            'tipo_servicio': self.tipo_servicio,
            'descripcion': self.descripcion,
            'fecha': self.fecha,
            'kilometraje': self.kilometraje,
            'proximo_kilometraje': self.proximo_kilometraje,
            'costo': self.costo,
            'taller_id': self.taller_id,
            'taller_nombre': self.taller_nombre,
        }


class NotificacionMantenimiento(models.Model):
    usuario = models.ForeignKey(
        'accounts.User',
        db_column='usuario_id',
        on_delete=models.CASCADE,
        related_name='notificaciones_mantenimiento',
    )
    vehiculo = models.ForeignKey(
        Vehiculo,
        db_column='vehiculo_id',
        on_delete=models.CASCADE,
        related_name='notificaciones_mantenimiento',
    )
    mantenimiento = models.ForeignKey(
        Mantenimiento,
        db_column='mantenimiento_id',
        on_delete=models.CASCADE,
        related_name='notificaciones_confirmadas',
    )
    fecha_confirmacion = models.DateTimeField(default=datetime.utcnow)

    class Meta:
        db_table = 'notificaciones_mantenimiento'
        managed = False
