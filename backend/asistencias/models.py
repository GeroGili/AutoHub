from datetime import datetime
from django.db import models


def _fmt_dt(val, fmt='%Y-%m-%d %H:%M'):
    if val is None:
        return None
    if hasattr(val, 'strftime'):
        return val.strftime(fmt)
    return str(val)


class ProveedorAsistencia(models.Model):
    nombre = models.CharField(max_length=150)
    telefono = models.CharField(max_length=50)
    email = models.CharField(max_length=120)
    tipos_servicio = models.CharField(max_length=200)
    cobertura_zona = models.CharField(max_length=150)
    estado = models.CharField(max_length=50, default='disponible')  # disponible, ocupado, fuera_servicio
    latitud = models.FloatField(default=-34.6080)
    longitud = models.FloatField(default=-58.3750)
    calificacion_promedio = models.FloatField(default=4.9)
    unidades_disponibles = models.IntegerField(default=4)

    class Meta:
        db_table = 'proveedores_asistencia'
        managed = False

    def __str__(self):
        return self.nombre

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
            'calificacion_promedio': round(self.calificacion_promedio, 1) if self.calificacion_promedio is not None else 4.9,
            'unidades_disponibles': self.unidades_disponibles,
        }


class SolicitudAsistencia(models.Model):
    vehiculo = models.ForeignKey(
        'vehiculos.Vehiculo',
        db_column='vehiculo_id',
        on_delete=models.CASCADE,
        related_name='asistencias',
    )
    usuario = models.ForeignKey(
        'accounts.User',
        db_column='usuario_id',
        on_delete=models.CASCADE,
        related_name='solicitudes_asistencia',
    )
    proveedor = models.ForeignKey(
        ProveedorAsistencia,
        db_column='proveedor_id',
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name='solicitudes',
    )
    tipo_asistencia = models.CharField(max_length=50)  # grua, bateria, neumatico, combustible, mecanica_ligera
    descripcion = models.TextField(null=True, blank=True)
    direccion_incidente = models.CharField(max_length=200)
    latitud = models.FloatField(default=-34.6037)
    longitud = models.FloatField(default=-58.3816)
    estado = models.CharField(max_length=50, default='solicitada')  # solicitada, asignada, en_camino, finalizada, cancelada
    telefono_contacto = models.CharField(max_length=50)
    tiempo_estimado_min = models.IntegerField(default=25)
    fecha_solicitud = models.DateTimeField(default=datetime.utcnow)
    fecha_cierre = models.DateTimeField(null=True, blank=True)
    movil_origen_latitud = models.FloatField(null=True, blank=True)
    movil_origen_longitud = models.FloatField(null=True, blank=True)
    fecha_en_camino = models.DateTimeField(null=True, blank=True)

    class Meta:
        db_table = 'solicitudes_asistencia'
        managed = False

    def seguimiento_dict(self):
        dest_lat = self.latitud if self.latitud is not None else -34.6037
        dest_lng = self.longitud if self.longitud is not None else -58.3816
        orig_lat = self.movil_origen_latitud
        orig_lng = self.movil_origen_longitud
        if orig_lat is None and self.proveedor:
            orig_lat = self.proveedor.latitud
        if orig_lng is None and self.proveedor:
            orig_lng = self.proveedor.longitud

        progreso = 0.0
        movil_lat = orig_lat
        movil_lng = orig_lng
        eta_min = self.tiempo_estimado_min or 25

        if self.estado == 'en_camino' and orig_lat is not None and orig_lng is not None:
            duracion_seg = max((self.tiempo_estimado_min or 15) * 60, 60)
            inicio = self.fecha_en_camino or self.fecha_solicitud or datetime.utcnow()
            if isinstance(inicio, str):
                try:
                    inicio = datetime.fromisoformat(inicio)
                except ValueError:
                    inicio = datetime.utcnow()
            transcurrido = max((datetime.utcnow() - inicio).total_seconds(), 0.0)
            progreso = min(0.92, round(0.12 + (transcurrido / duracion_seg) * 0.80, 4))
            movil_lat = round(orig_lat + (dest_lat - orig_lat) * progreso, 6)
            movil_lng = round(orig_lng + (dest_lng - orig_lng) * progreso, 6)
            eta_min = max(1, int(round((1.0 - progreso) * (self.tiempo_estimado_min or 20))))
        elif self.estado == 'finalizada':
            progreso = 1.0
            movil_lat = dest_lat
            movil_lng = dest_lng
            eta_min = 0

        return {
            'activo': self.estado in ('asignada', 'en_camino'),
            'origen_latitud': orig_lat,
            'origen_longitud': orig_lng,
            'movil_latitud': movil_lat,
            'movil_longitud': movil_lng,
            'progreso': progreso,
            'eta_minutos_restantes': eta_min,
            'fecha_en_camino': _fmt_dt(self.fecha_en_camino),
        }

    def to_dict(self):
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_patente': self.vehiculo.patente if self.vehiculo_id else 'S/D',
            'vehiculo_modelo': f"{self.vehiculo.marca} {self.vehiculo.modelo}" if self.vehiculo_id else 'Vehículo',
            'usuario_id': self.usuario_id,
            'usuario_nombre': self.usuario.nombre_completo if self.usuario_id else 'Usuario',
            'proveedor_id': self.proveedor_id,
            'proveedor_nombre': (
                self.proveedor.nombre
                if self.proveedor_id and self.proveedor and self.estado != 'solicitada'
                else 'Buscando auxilio cercano...'
            ),
            'proveedor_telefono': (
                self.proveedor.telefono
                if self.proveedor_id and self.proveedor and self.estado != 'solicitada'
                else None
            ),
            'tipo_asistencia': self.tipo_asistencia,
            'descripcion': self.descripcion,
            'direccion_incidente': self.direccion_incidente,
            'latitud': self.latitud,
            'longitud': self.longitud,
            'estado': self.estado,
            'telefono_contacto': self.telefono_contacto,
            'tiempo_estimado_min': self.tiempo_estimado_min,
            'fecha_solicitud': _fmt_dt(self.fecha_solicitud),
            'fecha_cierre': _fmt_dt(self.fecha_cierre),
            'seguimiento': self.seguimiento_dict(),
        }
