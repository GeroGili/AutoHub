from django.contrib import admin
from .models import Taller, Presupuesto, OrdenTrabajo, InventarioRepuesto, Calificacion


@admin.register(Taller)
class TallerAdmin(admin.ModelAdmin):
    list_display = ('id', 'nombre', 'estado', 'especialidad', 'calificacion_promedio')
    list_filter = ('estado',)
    search_fields = ('nombre', 'email', 'direccion')


@admin.register(Presupuesto)
class PresupuestoAdmin(admin.ModelAdmin):
    list_display = ('id', 'vehiculo_id', 'taller_id', 'estado', 'monto_estimado', 'fecha_solicitud')
    list_filter = ('estado',)


@admin.register(OrdenTrabajo)
class OrdenTrabajoAdmin(admin.ModelAdmin):
    list_display = ('id', 'numero_orden', 'vehiculo_id', 'taller_id', 'estado', 'costo_total')
    list_filter = ('estado',)
    search_fields = ('numero_orden',)


@admin.register(InventarioRepuesto)
class InventarioRepuestoAdmin(admin.ModelAdmin):
    list_display = ('id', 'codigo', 'nombre', 'taller_id', 'stock_actual', 'stock_minimo')


@admin.register(Calificacion)
class CalificacionAdmin(admin.ModelAdmin):
    list_display = ('id', 'usuario_id', 'tipo_entidad', 'puntuacion', 'moderado', 'reportado')
    list_filter = ('tipo_entidad', 'moderado', 'reportado')
