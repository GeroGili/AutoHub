from django.contrib import admin
from .models import Vehiculo, Mantenimiento, NotificacionMantenimiento


@admin.register(Vehiculo)
class VehiculoAdmin(admin.ModelAdmin):
    list_display = ('id', 'patente', 'marca', 'modelo', 'anio', 'kilometraje', 'propietario_id')
    search_fields = ('patente', 'marca', 'modelo')


@admin.register(Mantenimiento)
class MantenimientoAdmin(admin.ModelAdmin):
    list_display = ('id', 'vehiculo_id', 'tipo_servicio', 'fecha', 'kilometraje', 'costo')


@admin.register(NotificacionMantenimiento)
class NotificacionMantenimientoAdmin(admin.ModelAdmin):
    list_display = ('id', 'usuario_id', 'vehiculo_id', 'mantenimiento_id', 'fecha_confirmacion')
