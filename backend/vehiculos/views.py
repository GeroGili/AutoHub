from datetime import datetime
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from accounts.models import User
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
    propietario = User.objects.filter(id=propietario_id).first() if propietario_id else None
    if not propietario or propietario.rol != 'propietario':
        return Response(
            {'error': 'Solo los clientes propietarios pueden registrar vehículos.'},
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
        mec_nombre = m.usuario.nombre_completo if m.usuario_id and m.usuario else 'Técnico certificado'
        timeline.append({
            'id': f"M-{m.id}",
            'tipo': 'Mantenimiento Preventivo',
            'titulo': m.tipo_servicio,
            'descripcion': m.descripcion,
            'fecha': m.fecha,
            'kilometraje': m.kilometraje,
            'costo': m.costo,
            'taller': m.taller_nombre,
            'icono': 'wrench',
            'detalles': {
                'origen': 'mantenimiento',
                'taller': m.taller_nombre,
                'mecanico': mec_nombre,
                'tipo_servicio': m.tipo_servicio,
                'fecha': m.fecha,
                'kilometraje': m.kilometraje,
                'proximo_kilometraje': m.proximo_kilometraje,
                'descripcion': m.descripcion,
                'costo_total': m.costo,
            },
        })

    for o in ordenes:
        taller_nombre = o.taller.nombre if o.taller_id and o.taller else 'Taller'
        mec_nombre = o.mecanico.nombre_completo if o.mecanico_id and o.mecanico else 'Sin asignar'
        fecha_str = o.fecha_ingreso.strftime('%Y-%m-%d') if hasattr(o.fecha_ingreso, 'strftime') else str(o.fecha_ingreso or '')[:10]
        timeline.append({
            'id': f"OT-{o.id}",
            'tipo': 'Orden de Taller',
            'titulo': f"{o.numero_orden} - {o.estado}",
            'descripcion': o.diagnostico or o.descripcion_problema,
            'fecha': fecha_str,
            'kilometraje': None,
            'costo': o.costo_total,
            'taller': taller_nombre,
            'icono': 'tool',
            'detalles': {
                'origen': 'orden',
                'numero_orden': o.numero_orden,
                'estado': o.estado,
                'taller': taller_nombre,
                'mecanico': mec_nombre,
                'problema': o.descripcion_problema,
                'diagnostico': o.diagnostico,
                'repuestos_usados': o.repuestos_usados,
                'costo_mano_obra': o.costo_mano_obra,
                'costo_repuestos': o.costo_repuestos,
                'costo_total': o.costo_total,
                'fecha_ingreso': o.fecha_ingreso.strftime('%Y-%m-%d %H:%M') if hasattr(o.fecha_ingreso, 'strftime') else str(o.fecha_ingreso),
                'fecha_estimada': o.fecha_estimada,
                'fecha_finalizacion': o.fecha_finalizacion.strftime('%Y-%m-%d %H:%M') if hasattr(o.fecha_finalizacion, 'strftime') else o.fecha_finalizacion,
            },
        })

    for a in asistencias:
        prov_nombre = a.proveedor.nombre if a.proveedor_id and a.proveedor else 'Auxilio Mecánico'
        fecha_str = a.fecha_solicitud.strftime('%Y-%m-%d') if hasattr(a.fecha_solicitud, 'strftime') else str(a.fecha_solicitud or '')[:10]
        timeline.append({
            'id': f"SOS-{a.id}",
            'tipo': 'Asistencia SOS',
            'titulo': f"Auxilio: {a.tipo_asistencia.upper()} ({a.estado})",
            'descripcion': a.descripcion or a.direccion_incidente,
            'fecha': fecha_str,
            'kilometraje': None,
            'costo': 0,
            'taller': prov_nombre,
            'icono': 'alert',
        })

    timeline.sort(key=lambda x: str(x['fecha'] or ''), reverse=True)

    alertas = []
    for m in mantenimientos:
        if m.proximo_kilometraje and (m.proximo_kilometraje - v.kilometraje) <= 1500:
            restante = m.proximo_kilometraje - v.kilometraje
            alertas.append({
                'servicio': m.tipo_servicio,
                'proximo_km': m.proximo_kilometraje,
                'km_restantes': restante,
                'urgente': restante <= 500,
                'mensaje': (
                    f"Service '{m.tipo_servicio}' vencido hace {abs(restante)} km"
                    if restante < 0
                    else f"Próximo '{m.tipo_servicio}' en {restante} km"
                ),
            })

    costo_total_acumulado = sum((m.costo or 0) for m in mantenimientos) + sum((o.costo_total or 0) for o in ordenes)
    return Response(
        {
            'vehiculo': v.to_dict(),
            'timeline': timeline,
            'alertas': alertas,
            'resumen': {
                'total_intervenciones': len(timeline),
                'costo_total_acumulado': costo_total_acumulado,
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
        return Response({'error': 'Falta parámetro usuario_id'}, status=status.HTTP_400_BAD_REQUEST)

    vehiculos = list(Vehiculo.objects.filter(propietario_id=usuario_id))
    confirmadas = set()
    try:
        confirmadas = set(
            NotificacionMantenimiento.objects.filter(usuario_id=usuario_id).values_list('mantenimiento_id', flat=True)
        )
    except Exception:
        confirmadas = set()

    alertas_vehiculos = []
    for v in vehiculos:
        mants = list(Mantenimiento.objects.filter(vehiculo_id=v.id).order_by('-fecha', '-id'))
        ultimo_por_tipo = {}
        for m in mants:
            clave = (m.tipo_servicio or '').strip().lower()
            if clave not in ultimo_por_tipo:
                ultimo_por_tipo[clave] = m

        pendientes = [
            m for m in ultimo_por_tipo.values()
            if m.id not in confirmadas
            and m.proximo_kilometraje is not None
            and (m.proximo_kilometraje - v.kilometraje) <= 3000
        ]

        if not pendientes:
            continue

        items = []
        for m in pendientes:
            restante = m.proximo_kilometraje - v.kilometraje
            items.append({
                'mantenimiento_id': m.id,
                'servicio': m.tipo_servicio,
                'ultimo_fecha': m.fecha,
                'ultimo_km': m.kilometraje,
                'proximo_km': m.proximo_kilometraje,
                'km_restantes': restante,
                'urgente': restante <= 500,
                'vencido': restante < 0,
                'mensaje': (
                    f"{m.tipo_servicio} vencido hace {abs(restante):,} km".replace(',', '.')
                    if restante < 0
                    else f"{m.tipo_servicio} en {restante:,} km".replace(',', '.')
                ),
            })

        items.sort(key=lambda i: i['km_restantes'])
        alertas_vehiculos.append({
            'vehiculo_id': v.id,
            'vehiculo_patente': v.patente,
            'vehiculo_nombre': f"{v.marca} {v.modelo}",
            'kilometraje_actual': v.kilometraje,
            'mantenimiento_ids': [i['mantenimiento_id'] for i in items],
            'tiene_urgente': any(i['urgente'] for i in items),
            'items': items,
        })

    alertas_vehiculos.sort(key=lambda x: (not x['tiene_urgente'], min(i['km_restantes'] for i in x['items'])))
    return Response(
        {
            'alertas_vehiculos': alertas_vehiculos,
            'total_vehiculos': len(alertas_vehiculos),
            'total_items': sum(len(v['items']) for v in alertas_vehiculos),
        },
        status=status.HTTP_200_OK,
    )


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
