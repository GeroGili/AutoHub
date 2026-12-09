from datetime import datetime
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from accounts.models import User
from accounts.subscriptions import get_user_consumo
from talleres.models import Taller, OrdenTrabajo
from asistencias.models import SolicitudAsistencia
from .models import Vehiculo, Mantenimiento, NotificacionMantenimiento


@api_view(['GET', 'POST'])
def vehiculos_list_create(request):
    if request.method == 'GET':
        propietario_id = request.query_params.get('propietario_id')
        qs = Vehiculo.objects.select_related('propietario').all()
        if propietario_id:
            qs = qs.filter(propietario_id=propietario_id)
        return Response([v.to_dict() for v in qs.order_by('id')], status=status.HTTP_200_OK)

    data = request.data or {}
    propietario_id = data.get('propietario_id')
    propietario = User.objects.select_related('suscripcion').filter(id=propietario_id).first() if propietario_id else None
    if not propietario or propietario.rol != 'propietario':
        return Response(
            {'error': 'Solo los clientes propietarios pueden registrar vehículos.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    consumo = get_user_consumo(propietario)
    if consumo['vehiculos_en_limite']:
        plan = consumo['plan']
        limite = plan['limite_vehiculos']
        return Response(
            {
                'error': (
                    f"Alcanzaste el límite de {limite} vehículo(s) permitido(s) en tu plan {plan['nombre']}. "
                    f"Actualizá tu suscripción para sumar más vehículos."
                ),
                'code': 'LIMIT_VEHICLES_REACHED',
                'consumo': consumo,
            },
            status=status.HTTP_403_FORBIDDEN,
        )

    patente = (data.get('patente') or '').strip().upper()
    marca = (data.get('marca') or '').strip()
    modelo = (data.get('modelo') or '').strip()

    if not patente or not marca or not modelo:
        return Response(
            {'error': 'Patente, marca y modelo son obligatorios'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if Vehiculo.objects.filter(patente__iexact=patente).exists():
        return Response(
            {'error': f"La patente {patente} ya está registrada en AutoHub"},
            status=status.HTTP_400_BAD_REQUEST,
        )

    nuevo = Vehiculo.objects.create(
        propietario_id=propietario.id,
        patente=patente,
        marca=marca,
        modelo=modelo,
        anio=int(data.get('anio') or 2022),
        kilometraje=int(data.get('kilometraje') or 0),
        combustible=data.get('combustible') or 'Nafta',
        poliza_seguro=data.get('poliza_seguro') or 'La Segunda - Todo Riesgo',
        color=data.get('color') or 'Gris',
        nro_chasis=data.get('nro_chasis'),
        fecha_registro=datetime.utcnow(),
    )
    return Response(nuevo.to_dict(), status=status.HTTP_201_CREATED)


@api_view(['GET', 'PUT', 'DELETE'])
def vehiculo_detail(request, v_id):
    v = Vehiculo.objects.select_related('propietario').filter(id=v_id).first()
    if not v:
        return Response({'error': 'Vehículo no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    if request.method == 'GET':
        return Response(v.to_dict(), status=status.HTTP_200_OK)

    if request.method == 'PUT':
        data = request.data or {}
        if 'kilometraje' in data:
            v.kilometraje = int(data['kilometraje'])
        if 'poliza_seguro' in data:
            v.poliza_seguro = data['poliza_seguro']
        if 'combustible' in data:
            v.combustible = data['combustible']
        if 'color' in data:
            v.color = data['color']
        v.save()
        return Response(v.to_dict(), status=status.HTTP_200_OK)

    v.delete()
    return Response({'message': 'Vehículo eliminado con éxito'}, status=status.HTTP_200_OK)


@api_view(['GET'])
def historial_vehiculo(request, v_id):
    v = Vehiculo.objects.select_related('propietario').filter(id=v_id).first()
    if not v:
        return Response({'error': 'Vehículo no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    mantenimientos = list(
        Mantenimiento.objects.filter(vehiculo_id=v_id)
        .select_related('taller', 'usuario')
        .order_by('-fecha', '-id')
    )
    ordenes = list(
        OrdenTrabajo.objects.filter(vehiculo_id=v_id)
        .select_related('taller', 'mecanico')
        .order_by('-fecha_ingreso')
    )
    asistencias = list(
        SolicitudAsistencia.objects.filter(vehiculo_id=v_id)
        .select_related('proveedor')
        .order_by('-fecha_solicitud')
    )

    timeline = []
    for m in mantenimientos:
        taller_obj = m.taller if m.taller_id else None
        mec_m = (
            User.objects.filter(taller_id=m.taller_id, rol='mecanico').order_by('id').first()
            if m.taller_id
            else None
        )
        taller_nombre = taller_obj.nombre if taller_obj else m.taller_nombre
        mec_nombre = mec_m.nombre_completo if mec_m else 'Técnico de Service Oficial'
        timeline.append({
            'id': f"m_{m.id}",
            'tipo': 'Mantenimiento Preventivo',
            'titulo': m.tipo_servicio,
            'descripcion': m.descripcion,
            'fecha': m.fecha,
            'kilometraje': m.kilometraje,
            'costo': m.costo,
            'entidad': taller_nombre,
            'estado': 'Completado',
            'icono': 'wrench',
            'mecanico_nombre': mec_nombre,
            'detalles': {
                'codigo_referencia': f"SRV-2026-{m.id:04d}",
                'tipo_intervencion': m.tipo_servicio,
                'mecanico_nombre': mec_nombre,
                'mecanico_username': mec_m.username if mec_m else None,
                'mecanico_email': mec_m.email if mec_m else None,
                'mecanico_telefono': mec_m.telefono if mec_m else None,
                'taller_nombre': taller_nombre,
                'taller_direccion': taller_obj.direccion if taller_obj else None,
                'taller_telefono': taller_obj.telefono if taller_obj else None,
                'taller_cuit': taller_obj.cuit if taller_obj else None,
                'problema_reportado': f"Mantenimiento preventivo programado: {m.tipo_servicio}",
                'trabajo_realizado': m.descripcion or m.tipo_servicio,
                'repuestos_usados': 'Insumos y fluidos incluidos en el service preventivo',
                'kilometraje': m.kilometraje,
                'proximo_kilometraje': m.proximo_kilometraje,
                'costo_mano_obra': None,
                'costo_repuestos': None,
                'costo_total': m.costo,
                'estado': 'Completado',
                'fecha_ingreso': m.fecha,
                'fecha_estimada': 'Completado en el día',
                'fecha_finalizacion': m.fecha,
            },
        })

    for o in ordenes:
        mec_o = o.mecanico if o.mecanico_id else None
        if not mec_o and o.taller_id:
            mec_o = User.objects.filter(taller_id=o.taller_id, rol='mecanico').order_by('id').first()
        taller_obj = o.taller if o.taller_id else None
        taller_nombre = taller_obj.nombre if taller_obj else 'Taller'
        mec_nombre = mec_o.nombre_completo if mec_o else 'Sin asignar'
        fecha_ing_str = (
            o.fecha_ingreso.strftime('%Y-%m-%d')
            if hasattr(o.fecha_ingreso, 'strftime')
            else str(o.fecha_ingreso or 'N/A')[:10]
        )
        fecha_fin_str = (
            o.fecha_finalizacion.strftime('%Y-%m-%d %H:%M')
            if hasattr(o.fecha_finalizacion, 'strftime')
            else (str(o.fecha_finalizacion) if o.fecha_finalizacion else None)
        )
        timeline.append({
            'id': f"o_{o.id}",
            'tipo': 'Orden de Taller',
            'titulo': f"Orden {o.numero_orden}",
            'descripcion': f"Diagnóstico: {o.diagnostico or o.descripcion_problema}",
            'fecha': fecha_ing_str,
            'kilometraje': None,
            'costo': o.costo_total,
            'entidad': taller_nombre,
            'estado': o.estado,
            'repuestos': o.repuestos_usados,
            'icono': 'tool',
            'mecanico_nombre': mec_nombre,
            'detalles': {
                'codigo_referencia': o.numero_orden,
                'tipo_intervencion': 'Orden de Trabajo en Taller',
                'mecanico_nombre': mec_nombre,
                'mecanico_username': mec_o.username if mec_o else None,
                'mecanico_email': mec_o.email if mec_o else None,
                'mecanico_telefono': mec_o.telefono if mec_o else None,
                'taller_nombre': taller_nombre,
                'taller_direccion': taller_obj.direccion if taller_obj else None,
                'taller_telefono': taller_obj.telefono if taller_obj else None,
                'taller_cuit': taller_obj.cuit if taller_obj else None,
                'problema_reportado': o.descripcion_problema or 'Revisión técnica solicitada por el cliente',
                'trabajo_realizado': o.diagnostico or 'En revisión y diagnóstico técnico por el especialista',
                'repuestos_usados': o.repuestos_usados or 'Sin repuestos adicionales registrados',
                'kilometraje': v.kilometraje,
                'proximo_kilometraje': None,
                'costo_mano_obra': o.costo_mano_obra,
                'costo_repuestos': o.costo_repuestos,
                'costo_total': o.costo_total,
                'estado': o.estado,
                'fecha_ingreso': fecha_ing_str,
                'fecha_estimada': o.fecha_estimada,
                'fecha_finalizacion': fecha_fin_str,
            },
        })

    for a in asistencias:
        prov_nombre = a.proveedor.nombre if a.proveedor_id and a.proveedor else 'Proveedor Asistencia'
        fecha_str = (
            a.fecha_solicitud.strftime('%Y-%m-%d')
            if hasattr(a.fecha_solicitud, 'strftime')
            else str(a.fecha_solicitud or 'N/A')[:10]
        )
        timeline.append({
            'id': f"a_{a.id}",
            'tipo': 'Asistencia SOS',
            'titulo': f"Emergencia: {a.tipo_asistencia}",
            'descripcion': f"Ubicación: {a.direccion_incidente}. Detalle: {a.descripcion or 'Auxilio solicitado'}",
            'fecha': fecha_str,
            'kilometraje': None,
            'costo': 0.0,
            'entidad': prov_nombre,
            'estado': (a.estado or '').capitalize(),
            'icono': 'alert-circle',
        })

    timeline.sort(key=lambda x: str(x.get('fecha', '')), reverse=True)

    alertas = []
    for m in mantenimientos:
        if m.proximo_kilometraje and v.kilometraje:
            diferencia_km = m.proximo_kilometraje - v.kilometraje
            if diferencia_km <= 1500:
                alertas.append({
                    'tipo': 'alerta_service',
                    'mensaje': f"Próximo service recomendado ({m.tipo_servicio}) en {max(0, diferencia_km)} km (A los {m.proximo_kilometraje:,} km).",
                    'urgente': diferencia_km <= 500,
                })

    gasto_total = sum((m.costo or 0) for m in mantenimientos) + sum((o.costo_total or 0) for o in ordenes)
    return Response(
        {
            'vehiculo': v.to_dict(),
            'timeline': timeline,
            'alertas': alertas,
            'resumen': {
                'total_servicios': len(mantenimientos),
                'total_reparaciones': len(ordenes),
                'total_asistencias': len(asistencias),
                'gasto_total_acumulado': gasto_total,
            },
        },
        status=status.HTTP_200_OK,
    )


@api_view(['GET', 'POST'])
def mantenimientos_list_create(request):
    if request.method == 'GET':
        vehiculo_id = request.query_params.get('vehiculo_id')
        qs = Mantenimiento.objects.select_related('vehiculo', 'taller').all()
        if vehiculo_id:
            qs = qs.filter(vehiculo_id=vehiculo_id)
        return Response([m.to_dict() for m in qs.order_by('-fecha', '-id')], status=status.HTTP_200_OK)

    data = request.data or {}
    v_id = data.get('vehiculo_id')
    v = Vehiculo.objects.filter(id=v_id).first()
    if not v:
        return Response({'error': 'Vehículo no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    km = int(data.get('kilometraje') or v.kilometraje)
    if km > v.kilometraje:
        v.kilometraje = km
        v.save()

    taller_id = data.get('taller_id')
    taller_nombre = data.get('taller_nombre')
    if not taller_nombre and taller_id:
        taller_obj = Taller.objects.filter(id=taller_id).first()
        taller_nombre = taller_obj.nombre if taller_obj else 'Taller Oficial'
    elif not taller_nombre:
        taller_nombre = 'Taller Oficial'

    nuevo = Mantenimiento.objects.create(
        vehiculo_id=v.id,
        usuario_id=data.get('usuario_id'),
        taller_id=taller_id,
        tipo_servicio=data.get('tipo_servicio') or 'Service General',
        descripcion=data.get('descripcion') or '',
        fecha=data.get('fecha') or datetime.utcnow().strftime('%Y-%m-%d'),
        kilometraje=km,
        proximo_kilometraje=data.get('proximo_kilometraje') or (km + 10000),
        costo=float(data.get('costo') or 0.0),
        taller_nombre=taller_nombre,
    )
    return Response(nuevo.to_dict(), status=status.HTTP_201_CREATED)


@api_view(['GET'])
def notificaciones_mantenimiento(request):
    usuario_id = request.query_params.get('usuario_id')
    if not usuario_id:
        return Response({'error': 'usuario_id es obligatorio'}, status=status.HTTP_400_BAD_REQUEST)

    vehiculos = list(Vehiculo.objects.filter(propietario_id=usuario_id))
    confirmadas = set()
    try:
        confirmadas = set(
            NotificacionMantenimiento.objects.filter(usuario_id=usuario_id).values_list('mantenimiento_id', flat=True)
        )
    except Exception:
        confirmadas = set()

    notificaciones = []
    for v in vehiculos:
        mants = list(Mantenimiento.objects.filter(vehiculo_id=v.id).order_by('-fecha', '-id'))
        ultimo_por_tipo = {}
        for m in mants:
            if m.tipo_servicio not in ultimo_por_tipo:
                ultimo_por_tipo[m.tipo_servicio] = m

        pendientes = []
        for m in ultimo_por_tipo.values():
            if m.proximo_kilometraje is None:
                continue
            diferencia = m.proximo_kilometraje - (v.kilometraje or 0)
            if diferencia > 3000:
                continue
            if m.id in confirmadas:
                continue
            pendientes.append({
                'mantenimiento_id': m.id,
                'tipo_servicio': m.tipo_servicio,
                'proximo_kilometraje': m.proximo_kilometraje,
                'kilometros_restantes': diferencia,
                'estado': 'vencido' if diferencia <= 0 else 'urgente' if diferencia <= 500 else 'proximo',
            })

        if pendientes:
            notificaciones.append({
                'vehiculo_id': v.id,
                'vehiculo': f"{v.marca} {v.modelo}",
                'patente': v.patente,
                'kilometraje_actual': v.kilometraje,
                'mantenimientos': pendientes,
            })

    return Response(notificaciones, status=status.HTTP_200_OK)


@api_view(['POST'])
def notificaciones_mantenimiento_realizado(request):
    data = request.data or {}
    usuario_id = data.get('usuario_id')
    vehiculo_id = data.get('vehiculo_id')
    mantenimiento_ids = data.get('mantenimiento_ids') or []

    if (
        not isinstance(usuario_id, int)
        or not isinstance(vehiculo_id, int)
        or not isinstance(mantenimiento_ids, list)
        or not mantenimiento_ids
    ):
        return Response(
            {'error': 'Datos incompletos para confirmar el mantenimiento'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    vehiculo = Vehiculo.objects.filter(id=vehiculo_id, propietario_id=usuario_id).first()
    if not vehiculo:
        return Response(
            {'error': 'Vehículo no encontrado o no pertenece al usuario'},
            status=status.HTTP_403_FORBIDDEN,
        )

    mants = Mantenimiento.objects.filter(id__in=mantenimiento_ids, vehiculo_id=vehiculo_id)
    for m in mants:
        NotificacionMantenimiento.objects.get_or_create(
            usuario_id=usuario_id,
            vehiculo_id=vehiculo_id,
            mantenimiento_id=m.id,
            defaults={'fecha_confirmacion': datetime.utcnow()},
        )

    return Response(
        {'success': True, 'message': 'Mantenimiento marcado como realizado'},
        status=status.HTTP_200_OK,
    )
