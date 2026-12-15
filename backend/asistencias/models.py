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
    rubro = models.ForeignKey(
        'talleres.Rubro',
        on_delete=models.SET_NULL,
        null=True,
        blank=True,
        db_column='rubro_id',
        related_name='proveedores',
    )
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
        admin_usuario = None
        try:
            admin = self.usuarios.filter(rol__in=['provedor_asistencia', 'proveedor_asistencia']).first()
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
            'telefono': self.telefono,
            'email': self.email,
            'rubro_id': self.rubro_id,
            'rubro_nombre': rubro_nombre,
            'tipos_servicio': self.tipos_servicio,
            'cobertura_zona': self.cobertura_zona,
            'estado': self.estado,
            'latitud': self.latitud,
            'longitud': self.longitud,
            'calificacion_promedio': round(self.calificacion_promedio, 1) if self.calificacion_promedio is not None else 4.9,
            'unidades_disponibles': self.unidades_disponibles,
            'admin_usuario': admin_usuario,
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
            if self.proveedor_id and self.proveedor:
                origen_lat, origen_lng = self.proveedor.latitud, self.proveedor.longitud
            else:
                origen_lat, origen_lng = None, None

        segundos_en_camino = None
        if self.estado == 'en_camino':
            inicio = self.fecha_en_camino or self.fecha_solicitud
            if isinstance(inicio, str):
                try:
                    inicio = datetime.fromisoformat(inicio)
                except ValueError:
                    inicio = None
            if inicio:
                segundos_en_camino = max(0, int((datetime.utcnow() - inicio).total_seconds()))

        return {
            'origen_latitud': origen_lat,
            'origen_longitud': origen_lng,
            'segundos_en_camino': segundos_en_camino,
            'duracion_total_seg': (self.tiempo_estimado_min or 0) * 60,
        }

    def to_dict(self):
        v_obj = self.vehiculo if self.vehiculo_id else None
        return {
            'id': self.id,
            'vehiculo_id': self.vehiculo_id,
            'vehiculo_info': f"{v_obj.marca} {v_obj.modelo} ({v_obj.patente})" if v_obj else 'N/A',
            'vehiculo_patente': v_obj.patente if v_obj else 'S/D',
            'vehiculo_modelo': f"{v_obj.marca} {v_obj.modelo}" if v_obj else 'Vehículo',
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
