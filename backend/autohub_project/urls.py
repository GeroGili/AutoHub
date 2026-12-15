import sys
import traceback
from django.contrib import admin
from django.db import connection
from django.http import JsonResponse
from django.urls import path, re_path
from accounts import views as accounts_views
from accounts.google_auth import is_google_auth_configured
from accounts.mercadopago_service import is_mp_configured
from vehiculos import views as vehiculos_views
from talleres import views as talleres_views
from asistencias import views as asistencias_views


def health_check(request):
    engine = connection.settings_dict.get('ENGINE', '')
    try:
        with connection.cursor() as cursor:
            cursor.execute('SELECT 1')
            cursor.fetchone()
        return JsonResponse(
            {
                'ok': True,
                'db_connected': True,
                'engine': engine.split('.')[-1],
                'mp_configured': is_mp_configured(),
                'google_configured': is_google_auth_configured(),
            },
            status=200,
        )
    except Exception as exc:
        return JsonResponse(
            {'ok': False, 'db_connected': False, 'engine': engine.split('.')[-1], 'error': str(exc)},
            status=500,
        )


def custom_json_404(request, exception=None):
    return JsonResponse(
        {'error': f'Ruta no encontrada en el backend Django: {request.path}'},
        status=404,
    )


def custom_json_500(request):
    exc_type, exc_val, _ = sys.exc_info()
    detail = f'{exc_type.__name__}: {exc_val}' if exc_type else 'Error interno del servidor'
    traceback.print_exc()
    return JsonResponse({'error': f'Error interno del servidor Django: {detail}'}, status=500)


handler404 = custom_json_404
handler500 = custom_json_500

urlpatterns = [
    path('admin/', admin.site.urls),
    re_path(r'^api/health/?$', health_check),

    # Auth & Users (accounts)
    re_path(r'^api/auth/login/?$', accounts_views.login_view),
    re_path(r'^api/auth/google/?$', accounts_views.google_login),
    re_path(r'^api/auth/cambiar-password/?$', accounts_views.cambiar_password),
    re_path(r'^api/auth/register/?$', accounts_views.register_view),
    re_path(r'^api/auth/me/?$', accounts_views.me_view),
    re_path(r'^api/users/?$', accounts_views.users_list),
    re_path(r'^api/mecanicos/?$', accounts_views.add_mecanico),
    re_path(r'^api/users/(?P<user_id>\d+)/?$', accounts_views.user_detail),
    re_path(r'^api/users/(?P<user_id>\d+)/consumo/?$', accounts_views.user_consumo),
    re_path(r'^api/users/(?P<user_id>\d+)/suscripcion/?$', accounts_views.user_suscripcion_update),
    re_path(r'^api/users/(?P<user_id>\d+)/upgrade-plan/?$', accounts_views.user_upgrade_plan),
    re_path(r'^api/suscripciones/?$', accounts_views.suscripciones_list),
    re_path(r'^api/suscripciones/(?P<plan_id>\d+)/?$', accounts_views.suscripcion_plan_update),
    re_path(r'^api/superadmin/suscripciones-uso/?$', accounts_views.superadmin_suscripciones_uso),
    re_path(r'^api/pagos/mercadopago/orden/?$', accounts_views.mp_crear_orden),
    re_path(r'^api/pagos/mercadopago/confirmar/?$', accounts_views.mp_confirmar_orden),
    re_path(r'^api/pagos/mercadopago/webhook/?$', accounts_views.mp_webhook),
    re_path(r'^api/pagos/historial/?$', accounts_views.pagos_historial),

    # Vehículos, Historial, Mantenimientos & Notificaciones (vehiculos)
    re_path(r'^api/vehiculos/?$', vehiculos_views.vehiculos_list_create),
    re_path(r'^api/vehiculos/(?P<v_id>\d+)/?$', vehiculos_views.vehiculo_detail),
    re_path(r'^api/historial/(?P<v_id>\d+)/?$', vehiculos_views.historial_vehiculo),
    re_path(r'^api/mantenimientos/?$', vehiculos_views.mantenimientos_list_create),
    re_path(r'^api/notificaciones-mantenimiento/?$', vehiculos_views.notificaciones_mantenimiento),
    re_path(r'^api/notificaciones-mantenimiento/realizado/?$', vehiculos_views.notificaciones_mantenimiento_realizado),

    # Talleres, Presupuestos, Órdenes, Inventario, Calificaciones & Dashboard (talleres)
    re_path(r'^api/presupuestos/?$', talleres_views.presupuestos_list_create),
    re_path(r'^api/presupuestos/(?P<p_id>\d+)/?$', talleres_views.presupuesto_update),
    re_path(r'^api/ordenes/?$', talleres_views.ordenes_list_create),
    re_path(r'^api/ordenes/(?P<o_id>\d+)/?$', talleres_views.orden_update),
    re_path(r'^api/inventario/?$', talleres_views.inventario_list_create),
    re_path(r'^api/inventario/(?P<item_id>\d+)/?$', talleres_views.inventario_update),
    re_path(r'^api/talleres/?$', talleres_views.talleres_list_create),
    re_path(r'^api/talleres/(?P<t_id>\d+)/?$', talleres_views.taller_update),
    re_path(r'^api/rubros/?$', talleres_views.rubros_list_create),
    re_path(r'^api/rubros/(?P<r_id>\d+)/?$', talleres_views.rubro_detail),
    re_path(r'^api/calificaciones/?$', talleres_views.calificaciones_list_create),
    re_path(r'^api/calificaciones/(?P<c_id>\d+)/moderar/?$', talleres_views.calificacion_moderar),
    re_path(r'^api/dashboard/stats/?$', talleres_views.dashboard_stats),

    # Asistencias SOS & Proveedores (asistencias)
    re_path(r'^api/asistencias/?$', asistencias_views.asistencias_list_create),
    re_path(r'^api/asistencias/(?P<a_id>\d+)/?$', asistencias_views.asistencia_update),
    re_path(r'^api/proveedores/?$', asistencias_views.proveedores_list),
    re_path(r'^api/proveedores/(?P<p_id>\d+)/?$', asistencias_views.proveedor_update),
]
