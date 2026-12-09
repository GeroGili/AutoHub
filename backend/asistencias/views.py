import math
from datetime import datetime
from django.db.models import Q
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from accounts.models import User
from accounts.subscriptions import get_user_consumo
from vehiculos.models import Vehiculo
from .models import ProveedorAsistencia, SolicitudAsistencia


def _distancia_km(lat1, lng1, lat2, lng2):
    r = 6371.0
    p1 = math.radians(lat1)
    p2 = math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lng2 - lng1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * r * math.asin(math.sqrt(a))


def _definir_origen_movil(asistencia, proveedor=None):
    dest_lat = asistencia.latitud if asistencia.latitud is not None else -34.6037
    dest_lng = asistencia.longitud if asistencia.longitud is not None else -58.3816

    if proveedor and proveedor.latitud is not None and proveedor.longitud is not None:
        dist = _distancia_km(dest_lat, dest_lng, proveedor.latitud, proveedor.longitud)
        if 0.3 <= dist <= 25:
            asistencia.movil_origen_latitud = proveedor.latitud
            asistencia.movil_origen_longitud = proveedor.longitud
            return

    asistencia.movil_origen_latitud = round(dest_lat - 0.016, 6)
    asistencia.movil_origen_longitud = round(dest_lng - 0.014, 6)


@api_view(['GET', 'POST'])
def asistencias_list_create(request):
    if request.method == 'GET':
        proveedor_id = request.query_params.get('proveedor_id')
        usuario_id = request.query_params.get('usuario_id')
        qs = SolicitudAsistencia.objects.select_related('vehiculo', 'usuario', 'proveedor').all()
        if proveedor_id:
            qs = qs.filter(
                Q(proveedor_id=proveedor_id) | Q(proveedor_id__isnull=True) | Q(estado='solicitada')
            )
        if usuario_id:
            qs = qs.filter(usuario_id=usuario_id)
        return Response([a.to_dict() for a in qs.order_by('-id')], status=status.HTTP_200_OK)

    data = request.data or {}
    usuario_id = data.get('usuario_id')
    vehiculo_id = data.get('vehiculo_id')

    usuario = User.objects.select_related('suscripcion').filter(id=usuario_id).first() if usuario_id else None
    if not usuario or usuario.rol != 'propietario':
        return Response(
            {'error': 'Solo los clientes propietarios pueden solicitar asistencia SOS.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    vehiculo = Vehiculo.objects.filter(id=vehiculo_id, propietario_id=usuario.id).first()
    if not vehiculo:
        return Response(
            {'error': 'El vehículo seleccionado no te pertenece.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    consumo_previo = get_user_consumo(usuario)
    fuera_de_plan = bool(consumo_previo['eventos_en_limite'])

    prov = ProveedorAsistencia.objects.order_by('id').first()
    nueva = SolicitudAsistencia.objects.create(
        vehiculo_id=vehiculo.id,
        usuario_id=usuario.id,
        proveedor_id=prov.id if prov else None,
        tipo_asistencia=data.get('tipo_asistencia') or 'grua',
        descripcion=data.get('descripcion') or 'Asistencia solicitada vía AutoHub SOS',
        direccion_incidente=data.get('direccion_incidente') or 'Av. 9 de Julio 1200, CABA',
        latitud=float(data.get('latitud') if data.get('latitud') is not None else -34.6037),
        longitud=float(data.get('longitud') if data.get('longitud') is not None else -58.3816),
        estado='solicitada',
        telefono_contacto=data.get('telefono_contacto') or '+54 11 5555-0000',
        tiempo_estimado_min=int(data.get('tiempo_estimado_min') or 25),
        fecha_solicitud=datetime.utcnow(),
    )
    payload = nueva.to_dict()
    payload['fuera_de_plan'] = fuera_de_plan
    payload['consumo'] = get_user_consumo(usuario)
    return Response(payload, status=status.HTTP_201_CREATED)


@api_view(['PUT'])
def asistencia_update(request, a_id):
    a = SolicitudAsistencia.objects.select_related('vehiculo', 'usuario', 'proveedor').filter(id=a_id).first()
    if not a:
        return Response({'error': 'Solicitud no encontrada'}, status=status.HTTP_404_NOT_FOUND)

    data = request.data or {}
    if 'proveedor_id' in data and data['proveedor_id']:
        a.proveedor_id = data['proveedor_id']
    if 'estado' in data:
        nuevo_estado = data['estado']
        a.estado = nuevo_estado
        prov = ProveedorAsistencia.objects.filter(id=a.proveedor_id).first() if a.proveedor_id else None
        if nuevo_estado in ('asignada', 'en_camino'):
            if a.movil_origen_latitud is None or a.movil_origen_longitud is None:
                _definir_origen_movil(a, prov)
        if nuevo_estado == 'en_camino' and not a.fecha_en_camino:
            a.fecha_en_camino = datetime.utcnow()
        if nuevo_estado == 'finalizada':
            a.fecha_cierre = datetime.utcnow()
    if 'tiempo_estimado_min' in data and data['tiempo_estimado_min'] is not None:
        a.tiempo_estimado_min = int(data['tiempo_estimado_min'])

    a.save()
    return Response(a.to_dict(), status=status.HTTP_200_OK)


@api_view(['GET'])
def proveedores_list(request):
    return Response(
        [p.to_dict() for p in ProveedorAsistencia.objects.order_by('id')],
        status=status.HTTP_200_OK,
    )
