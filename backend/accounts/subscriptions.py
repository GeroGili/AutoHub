from datetime import datetime
from django.db.models import Count
from .models import Suscripcion

DEFAULT_PLAN_BY_ROL = {
    'propietario': 'propietario_free',
    'admin_taller': 'prestador_basico',
    'provedor_asistencia': 'prestador_basico',
    'mecanico': 'prestador_basico',
    'super_admin': 'super_admin',
}

PRESTADOR_ROLES = ('admin_taller', 'provedor_asistencia', 'mecanico')

UPGRADE_SUGGESTION = {
    'propietario_free': 'Plan Básico (hasta 3 vehículos y 5 eventos/mes)',
    'propietario_basico': 'Plan Premium (hasta 5 vehículos y 10 eventos/mes)',
    'propietario_premium': 'Plan Full (vehículos y eventos ilimitados)',
    'prestador_basico': 'Prestador Full (servicios ilimitados, estadísticas y sucursales)',
}


def parse_mes_range(mes_param=None):
    """Devuelve (mes_str 'YYYY-MM', inicio_dt, fin_exclusivo_dt)."""
    now = datetime.utcnow()
    year, month = now.year, now.month
    if mes_param:
        text = str(mes_param).strip()
        try:
            parts = text.split('-')
            if len(parts) == 2:
                y, m = int(parts[0]), int(parts[1])
                if 2000 <= y <= 2100 and 1 <= m <= 12:
                    year, month = y, m
        except (TypeError, ValueError):
            pass

    start_dt = datetime(year, month, 1, 0, 0, 0)
    if month == 12:
        end_dt = datetime(year + 1, 1, 1, 0, 0, 0)
    else:
        end_dt = datetime(year, month + 1, 1, 0, 0, 0)
    return f"{year:04d}-{month:02d}", start_dt, end_dt


def get_default_plan_for_rol(rol):
    """Obtiene el plan inicial correspondiente al rol si existe en el catálogo."""
    codigo = DEFAULT_PLAN_BY_ROL.get(rol)
    if not codigo:
        return None
    try:
        return Suscripcion.objects.filter(codigo=codigo, activo=True).first()
    except Exception:
        return None


def resolve_user_plan(user):
    """Resuelve la suscripción efectiva del usuario (o su plan base por rol si estuviera nulo)."""
    plan = None
    asignada = False
    if getattr(user, 'suscripcion_id', None):
        try:
            plan = user.suscripcion
            asignada = plan is not None
        except Exception:
            plan = None
    if plan is None:
        plan = get_default_plan_for_rol(user.rol)

    if plan is not None:
        plan_dict = plan.to_dict()
        if user.rol == 'super_admin' or plan.solo_super_admin:
            plan_dict['limite_vehiculos'] = None
            plan_dict['limite_eventos_mes'] = None
            plan_dict['limite_servicios'] = None
            plan_dict['incluye_estadisticas'] = True
            plan_dict['incluye_sucursales'] = True
            plan_dict['incluye_integraciones'] = True
    else:
        plan_dict = {
            'id': None,
            'codigo': 'super_admin' if user.rol == 'super_admin' else 'sin_plan',
            'nombre': 'Super Admin' if user.rol == 'super_admin' else 'Sin plan asignado',
            'publico': 'super_admin' if user.rol == 'super_admin' else ('prestador' if user.rol in PRESTADOR_ROLES else 'propietario'),
            'limite_vehiculos': None,
            'limite_eventos_mes': None,
            'limite_servicios': None,
            'incluye_estadisticas': user.rol == 'super_admin',
            'incluye_sucursales': user.rol == 'super_admin',
            'incluye_integraciones': user.rol == 'super_admin',
            'descripcion': None,
            'precio_mensual': 0.0,
            'activo': True,
            'solo_super_admin': user.rol == 'super_admin',
        }

    plan_dict['asignada_en_db'] = asignada
    return plan, plan_dict


def _build_consumo_dict(user, plan_dict, mes_str, vehiculos_actuales, presupuestos_mes, asistencias_mes):
    eventos_mes = presupuestos_mes + asistencias_mes
    lim_vehiculos = plan_dict.get('limite_vehiculos')
    lim_eventos = plan_dict.get('limite_eventos_mes')

    vehiculos_restantes = max(0, lim_vehiculos - vehiculos_actuales) if lim_vehiculos is not None else None
    eventos_restantes = max(0, lim_eventos - eventos_mes) if lim_eventos is not None else None

    vehiculos_en_limite = lim_vehiculos is not None and vehiculos_actuales >= lim_vehiculos
    eventos_en_limite = lim_eventos is not None and eventos_mes >= lim_eventos
    excedente_sos = max(0, eventos_mes - lim_eventos) if lim_eventos is not None else 0

    if lim_vehiculos is None and lim_eventos is None:
        estado_cupo = 'ilimitado'
    elif excedente_sos > 0:
        estado_cupo = 'excedido_sos'
    elif vehiculos_en_limite or eventos_en_limite:
        estado_cupo = 'al_limite'
    elif lim_eventos and eventos_mes >= max(1, int(lim_eventos * 0.8)):
        estado_cupo = 'cerca_limite'
    else:
        estado_cupo = 'disponible'

    return {
        'user_id': user.id,
        'mes': mes_str,
        'plan': plan_dict,
        'vehiculos_actuales': vehiculos_actuales,
        'vehiculos_restantes': vehiculos_restantes,
        'vehiculos_en_limite': vehiculos_en_limite,
        'presupuestos_mes': presupuestos_mes,
        'asistencias_mes': asistencias_mes,
        'eventos_mes': eventos_mes,
        'eventos_restantes': eventos_restantes,
        'eventos_en_limite': eventos_en_limite,
        'excedente_sos': excedente_sos,
        'estado_cupo': estado_cupo,
        'plan_sugerido': UPGRADE_SUGGESTION.get(plan_dict.get('codigo')),
    }


def get_user_consumo(user, mes_param=None):
    """Calcula el consumo actual del usuario para vehículos y eventos del mes indicado."""
    from vehiculos.models import Vehiculo
    from talleres.models import Presupuesto
    from asistencias.models import SolicitudAsistencia

    mes_str, start_dt, end_dt = parse_mes_range(mes_param)
    _, plan_dict = resolve_user_plan(user)

    vehiculos_actuales = Vehiculo.objects.filter(propietario_id=user.id).count()
    presupuestos_mes = Presupuesto.objects.filter(
        propietario_id=user.id,
        fecha_solicitud__gte=start_dt,
        fecha_solicitud__lt=end_dt,
    ).count()
    asistencias_mes = SolicitudAsistencia.objects.filter(
        usuario_id=user.id,
        fecha_solicitud__gte=start_dt,
        fecha_solicitud__lt=end_dt,
    ).count()

    return _build_consumo_dict(
        user, plan_dict, mes_str, vehiculos_actuales, presupuestos_mes, asistencias_mes
    )


def get_bulk_consumo(users_qs, mes_param=None):
    """Calcula el consumo mensual de múltiples usuarios en pocas consultas agregadas."""
    from vehiculos.models import Vehiculo
    from talleres.models import Presupuesto
    from asistencias.models import SolicitudAsistencia

    mes_str, start_dt, end_dt = parse_mes_range(mes_param)
    users = list(users_qs)
    user_ids = [u.id for u in users]

    vehiculos_map = dict(
        Vehiculo.objects.filter(propietario_id__in=user_ids)
        .values('propietario_id')
        .annotate(total=Count('id'))
        .values_list('propietario_id', 'total')
    )
    presupuestos_map = dict(
        Presupuesto.objects.filter(
            propietario_id__in=user_ids,
            fecha_solicitud__gte=start_dt,
            fecha_solicitud__lt=end_dt,
        )
        .values('propietario_id')
        .annotate(total=Count('id'))
        .values_list('propietario_id', 'total')
    )
    asistencias_map = dict(
        SolicitudAsistencia.objects.filter(
            usuario_id__in=user_ids,
            fecha_solicitud__gte=start_dt,
            fecha_solicitud__lt=end_dt,
        )
        .values('usuario_id')
        .annotate(total=Count('id'))
        .values_list('usuario_id', 'total')
    )

    items = []
    for user in users:
        _, plan_dict = resolve_user_plan(user)
        consumo = _build_consumo_dict(
            user,
            plan_dict,
            mes_str,
            vehiculos_map.get(user.id, 0),
            presupuestos_map.get(user.id, 0),
            asistencias_map.get(user.id, 0),
        )
        items.append({
            'usuario': {
                'id': user.id,
                'username': user.username,
                'nombre_completo': user.nombre_completo,
                'email': user.email,
                'rol': user.rol,
                'taller_id': user.taller_id,
                'proveedor_id': user.proveedor_id,
            },
            **consumo,
        })
    return mes_str, items


MESES_ES = ('', 'Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic')


def build_clase_resumen(por_plan, total_usuarios):
    """Construye el desglose ordenado por clase de suscripción incluyendo MRR estimado."""
    planes = list(Suscripcion.objects.filter(activo=True, solo_super_admin=False).order_by('id'))
    clases = []
    mrr_total = 0.0
    for p in planes:
        cantidad = int(por_plan.get(p.codigo, 0))
        porcentaje = round((cantidad / total_usuarios) * 100) if total_usuarios > 0 else 0
        precio = float(p.precio_mensual or 0)
        mrr_estimado = round(cantidad * precio, 2)
        mrr_total += mrr_estimado
        etiqueta = (
            f"Prestador {p.nombre}" if p.publico == 'prestador'
            else f"Propietario {p.nombre}" if p.publico == 'propietario'
            else p.nombre
        )
        clases.append({
            'id': p.id,
            'codigo': p.codigo,
            'nombre': p.nombre,
            'etiqueta': etiqueta,
            'publico': p.publico,
            'precio_mensual': precio,
            'cantidad': cantidad,
            'porcentaje': porcentaje,
            'mrr_estimado': mrr_estimado,
        })
    return clases, round(mrr_total, 2)


def get_superadmin_dashboard_series(mes_param=None, months_count=6):
    """Devuelve serie mensual (últimos N meses hasta mes_param) de actividad, altas y pagos."""
    from talleres.models import Presupuesto
    from asistencias.models import SolicitudAsistencia
    from .models import PagoSuscripcion, User

    mes_str, _, _ = parse_mes_range(mes_param)
    end_year, end_month = [int(x) for x in mes_str.split('-')]

    buckets = []
    for offset in range(months_count - 1, -1, -1):
        total_months = (end_year * 12 + (end_month - 1)) - offset
        y, m0 = divmod(total_months, 12)
        m = m0 + 1
        key = f"{y:04d}-{m:02d}"
        buckets.append({
            'mes': key,
            'label': f"{MESES_ES[m]} {str(y)[-2:]}",
            'presupuestos': 0,
            'asistencias': 0,
            'eventos': 0,
            'altas': 0,
            'pagos_aprobados': 0,
            'ingresos': 0.0,
        })

    bucket_map = {b['mes']: b for b in buckets}
    first_y, first_m = [int(x) for x in buckets[0]['mes'].split('-')]
    range_start = datetime(first_y, first_m, 1, 0, 0, 0)
    if end_month == 12:
        range_end = datetime(end_year + 1, 1, 1, 0, 0, 0)
    else:
        range_end = datetime(end_year, end_month + 1, 1, 0, 0, 0)

    for dt in Presupuesto.objects.filter(
        fecha_solicitud__gte=range_start, fecha_solicitud__lt=range_end
    ).values_list('fecha_solicitud', flat=True):
        if dt:
            b = bucket_map.get(f"{dt.year:04d}-{dt.month:02d}")
            if b:
                b['presupuestos'] += 1
                b['eventos'] += 1

    for dt in SolicitudAsistencia.objects.filter(
        fecha_solicitud__gte=range_start, fecha_solicitud__lt=range_end
    ).values_list('fecha_solicitud', flat=True):
        if dt:
            b = bucket_map.get(f"{dt.year:04d}-{dt.month:02d}")
            if b:
                b['asistencias'] += 1
                b['eventos'] += 1

    for dt in User.objects.exclude(rol='super_admin').filter(
        fecha_creacion__gte=range_start, fecha_creacion__lt=range_end
    ).values_list('fecha_creacion', flat=True):
        if dt:
            b = bucket_map.get(f"{dt.year:04d}-{dt.month:02d}")
            if b:
                b['altas'] += 1

    try:
        for dt, monto in PagoSuscripcion.objects.filter(
            estado='aprobado',
            fecha_aprobacion__gte=range_start,
            fecha_aprobacion__lt=range_end,
        ).values_list('fecha_aprobacion', 'monto'):
            if dt:
                b = bucket_map.get(f"{dt.year:04d}-{dt.month:02d}")
                if b:
                    b['pagos_aprobados'] += 1
                    b['ingresos'] = round(b['ingresos'] + float(monto or 0), 2)
    except Exception:
        pass

    return buckets
