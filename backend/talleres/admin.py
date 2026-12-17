from django.contrib import admin
from .models import Rubro, Taller, Presupuesto, OrdenTrabajo, InventarioRepuesto


@admin.register(Rubro)
class RubroAdmin(admin.ModelAdmin):
    list_display = ('id', 'nombre', 'tipo', 'activo')
    list_filter = ('tipo', 'activo')


@admin.register(Taller)
class TallerAdmin(admin.ModelAdmin):
    list_display = ('id', 'nombre', 'estado', 'especialidad')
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
