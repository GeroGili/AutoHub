from django.contrib import admin
from .models import ProveedorAsistencia, SolicitudAsistencia


@admin.register(ProveedorAsistencia)
class ProveedorAsistenciaAdmin(admin.ModelAdmin):
    list_display = ('id', 'nombre', 'estado', 'cobertura_zona', 'unidades_disponibles')
    list_filter = ('estado',)


@admin.register(SolicitudAsistencia)
class SolicitudAsistenciaAdmin(admin.ModelAdmin):
    list_display = ('id', 'vehiculo_id', 'tipo_asistencia', 'estado', 'proveedor_id', 'fecha_solicitud')
    list_filter = ('estado', 'tipo_asistencia')
