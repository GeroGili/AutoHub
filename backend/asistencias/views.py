import math
from datetime import datetime
from django.db import transaction
from django.db.models import Q
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from accounts.models import User
from accounts.subscriptions import get_default_plan_for_rol, get_user_consumo
from talleres.views import _ensure_rubros_schema, resolve_active_rubro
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


def _require_super_admin(admin_user_id):
    if not admin_user_id:
        return None
    u = User.objects.filter(id=admin_user_id).first()
    if u and u.rol == 'super_admin':
        return u
    return None


@api_view(['GET', 'POST'])
def proveedores_list(request):
    _ensure_rubros_schema()

    if request.method == 'GET':
        estado = request.query_params.get('estado')
        rubro_id = request.query_params.get('rubro_id')
        qs = ProveedorAsistencia.objects.select_related('rubro').all()
        if estado:
            qs = qs.filter(estado=estado)
        if rubro_id:
            qs = qs.filter(rubro_id=rubro_id)
        return Response([p.to_dict() for p in qs.order_by('id')], status=status.HTTP_200_OK)

    data = request.data or {}
    admin_user_id = data.get('admin_user_id') or request.query_params.get('admin_user_id')
    if not _require_super_admin(admin_user_id):
        return Response(
            {'error': 'Solo el Administrador General (SuperAdmin) puede dar de alta prestadores de auxilio.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    nombre = (data.get('nombre') or '').strip()
    telefono = (data.get('telefono') or '').strip()
    email = (data.get('email') or '').strip()
    rubro_obj, rubro_err = resolve_active_rubro(data.get('rubro_id'), 'prestador')
    if rubro_err:
        return Response({'error': rubro_err}, status=status.HTTP_400_BAD_REQUEST)

    tipos_servicio = (data.get('tipos_servicio') or '').strip()
    cobertura_zona = (data.get('cobertura_zona') or 'AMBA y alrededores').strip()
    estado = data.get('estado') or 'disponible'

    if not all([nombre, telefono, email]):
        return Response(
            {'error': 'Nombre, teléfono y email del prestador de auxilio son obligatorios.'},
            status=status.HTTP_400_BAD_REQUEST,
        )
    if not tipos_servicio:
        return Response(
            {'error': 'Los tipos de servicio del prestador son obligatorios.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    admin_data = data.get('admin_usuario') or {}
    usr_nombre = (admin_data.get('nombre_completo') or data.get('admin_nombre') or '').strip()
    usr_username = (admin_data.get('username') or data.get('admin_username') or '').strip()
    usr_email = (admin_data.get('email') or data.get('admin_email') or '').strip()
    usr_password = admin_data.get('password') or data.get('admin_password') or ''
    usr_telefono = (admin_data.get('telefono') or data.get('admin_telefono') or telefono).strip()

    if not all([usr_nombre, usr_username, usr_email, usr_password]):
        return Response(
            {'error': 'Faltan datos obligatorios del usuario de acceso para el prestador de auxilio.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if len(usr_password) < 6:
        return Response(
            {'error': 'La contraseña del prestador debe tener al menos 6 caracteres.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(username__iexact=usr_username).exists():
        return Response(
            {'error': f"El nombre de usuario '{usr_username}' ya está en uso."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(email__iexact=usr_email).exists():
        return Response(
            {'error': f"Ya existe una cuenta registrada con el email '{usr_email}'."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    try:
        unidades = int(data.get('unidades_disponibles') if data.get('unidades_disponibles') is not None else 4)
        calif = float(data.get('calificacion_promedio') if data.get('calificacion_promedio') is not None else 4.9)
        lat = float(data.get('latitud') if data.get('latitud') is not None else -34.6080)
        lng = float(data.get('longitud') if data.get('longitud') is not None else -58.3750)
    except (TypeError, ValueError):
        return Response(
            {'error': 'Coordenadas, calificación o unidades inválidas.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if unidades < 0 or not (1.0 <= calif <= 5.0):
        return Response(
            {'error': 'Verificá las unidades disponibles y la calificación (1.0 a 5.0).'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    try:
        with transaction.atomic():
            nuevo_prov = ProveedorAsistencia.objects.create(
                nombre=nombre,
                telefono=telefono,
                email=email,
                rubro=rubro_obj,
                tipos_servicio=tipos_servicio,
                cobertura_zona=cobertura_zona,
                estado=estado,
                latitud=lat,
                longitud=lng,
                calificacion_promedio=round(calif, 1),
                unidades_disponibles=unidades,
            )
            nuevo_user = User(
                username=usr_username,
                nombre_completo=usr_nombre,
                email=usr_email,
                telefono=usr_telefono,
                rol='provedor_asistencia',
                taller_id=None,
                proveedor_id=nuevo_prov.id,
                suscripcion=get_default_plan_for_rol('provedor_asistencia'),
                fecha_creacion=datetime.utcnow(),
            )
            nuevo_user.set_password(usr_password)
            nuevo_user.save()

        return Response(
            {
                'success': True,
                'message': f"Prestador '{nuevo_prov.nombre}' y usuario '{nuevo_user.username}' creados exitosamente.",
                'proveedor': nuevo_prov.to_dict(),
            },
            status=status.HTTP_201_CREATED,
        )
    except Exception:
        return Response(
            {'error': 'No se pudo crear el prestador de auxilio en la base de datos.'},
            status=status.HTTP_500_INTERNAL_SERVER_ERROR,
        )


@api_view(['PUT'])
def proveedor_update(request, p_id):
    _ensure_rubros_schema()
    data = request.data or {}
    admin_user_id = data.get('admin_user_id') or request.query_params.get('admin_user_id')
    if not _require_super_admin(admin_user_id):
        return Response(
            {'error': 'Solo el Administrador General (SuperAdmin) puede modificar prestadores de auxilio.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    p = ProveedorAsistencia.objects.select_related('rubro').filter(id=p_id).first()
    if not p:
        return Response({'error': 'Prestador de auxilio no encontrado.'}, status=status.HTTP_404_NOT_FOUND)

    if 'estado' in data:
        p.estado = data['estado']
    if 'nombre' in data:
        nombre = (data.get('nombre') or '').strip()
        if not nombre:
            return Response({'error': 'El nombre del prestador es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        p.nombre = nombre
    if 'telefono' in data:
        telefono = (data.get('telefono') or '').strip()
        if not telefono:
            return Response({'error': 'El teléfono del prestador es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        p.telefono = telefono
    if 'email' in data:
        email = (data.get('email') or '').strip()
        if not email:
            return Response({'error': 'El email del prestador es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        p.email = email
    if 'rubro_id' in data:
        rubro_id_raw = data.get('rubro_id')
        if rubro_id_raw in (None, ''):
            return Response({'error': 'El rubro del prestador es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        try:
            rubro_id_int = int(rubro_id_raw)
        except (TypeError, ValueError):
            return Response({'error': 'El rubro seleccionado es inválido.'}, status=status.HTTP_400_BAD_REQUEST)
        if rubro_id_int != p.rubro_id:
            rubro_obj, rubro_err = resolve_active_rubro(rubro_id_int, 'prestador')
            if rubro_err:
                return Response({'error': rubro_err}, status=status.HTTP_400_BAD_REQUEST)
            p.rubro = rubro_obj
    if 'tipos_servicio' in data:
        tipos_srv = (data.get('tipos_servicio') or '').strip()
        if not tipos_srv:
            return Response({'error': 'Los tipos de servicio del prestador son obligatorios.'}, status=status.HTTP_400_BAD_REQUEST)
        p.tipos_servicio = tipos_srv
    if 'cobertura_zona' in data:
        p.cobertura_zona = (data.get('cobertura_zona') or '').strip() or p.cobertura_zona
    if 'unidades_disponibles' in data and data['unidades_disponibles'] is not None:
        try:
            u = int(data['unidades_disponibles'])
        except (TypeError, ValueError):
            return Response({'error': 'Unidades disponibles inválidas.'}, status=status.HTTP_400_BAD_REQUEST)
        if u < 0:
            return Response({'error': 'Las unidades disponibles no pueden ser negativas.'}, status=status.HTTP_400_BAD_REQUEST)
        p.unidades_disponibles = u
    if 'latitud' in data and data['latitud'] is not None:
        try:
            p.latitud = float(data['latitud'])
        except (TypeError, ValueError):
            return Response({'error': 'Latitud inválida.'}, status=status.HTTP_400_BAD_REQUEST)
    if 'longitud' in data and data['longitud'] is not None:
        try:
            p.longitud = float(data['longitud'])
        except (TypeError, ValueError):
            return Response({'error': 'Longitud inválida.'}, status=status.HTTP_400_BAD_REQUEST)
    if 'calificacion_promedio' in data and data['calificacion_promedio'] is not None:
        try:
            calif = float(data['calificacion_promedio'])
        except (TypeError, ValueError):
            return Response({'error': 'Calificación inválida.'}, status=status.HTTP_400_BAD_REQUEST)
        if not (1.0 <= calif <= 5.0):
            return Response({'error': 'La calificación debe estar entre 1.0 y 5.0.'}, status=status.HTTP_400_BAD_REQUEST)
        p.calificacion_promedio = round(calif, 1)

    admin_data = data.get('admin_usuario')
    if isinstance(admin_data, dict):
        usr_actual = User.objects.filter(
            proveedor_id=p.id, rol__in=['provedor_asistencia', 'proveedor_asistencia']
        ).first()
        usr_nombre = (admin_data.get('nombre_completo') or '').strip()
        usr_username = (admin_data.get('username') or '').strip()
        usr_email = (admin_data.get('email') or '').strip()
        usr_password = admin_data.get('password') or ''
        usr_telefono = (admin_data.get('telefono') or p.telefono).strip()

        if usr_actual:
            if not all([usr_nombre, usr_username, usr_email]):
                return Response(
                    {'error': 'Nombre, usuario y email de la cuenta del prestador son obligatorios.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(username__iexact=usr_username).exclude(id=usr_actual.id).exists():
                return Response(
                    {'error': f"El nombre de usuario '{usr_username}' ya está en uso."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(email__iexact=usr_email).exclude(id=usr_actual.id).exists():
                return Response(
                    {'error': f"Ya existe una cuenta registrada con el email '{usr_email}'."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if usr_password and len(usr_password) < 6:
                return Response(
                    {'error': 'La nueva contraseña debe tener al menos 6 caracteres.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            usr_actual.nombre_completo = usr_nombre
            usr_actual.username = usr_username
            usr_actual.email = usr_email
            usr_actual.telefono = usr_telefono
            if usr_password:
                usr_actual.set_password(usr_password)
            usr_actual.save()
        elif any([usr_nombre, usr_username, usr_email, usr_password]):
            if not all([usr_nombre, usr_username, usr_email, usr_password]):
                return Response(
                    {'error': 'Completá todos los datos del usuario para vincularlo al prestador.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if len(usr_password) < 6:
                return Response(
                    {'error': 'La contraseña debe tener al menos 6 caracteres.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(username__iexact=usr_username).exists():
                return Response(
                    {'error': f"El nombre de usuario '{usr_username}' ya está en uso."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(email__iexact=usr_email).exists():
                return Response(
                    {'error': f"Ya existe una cuenta registrada con el email '{usr_email}'."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            nuevo_usr = User(
                username=usr_username,
                nombre_completo=usr_nombre,
                email=usr_email,
                telefono=usr_telefono,
                rol='provedor_asistencia',
                taller_id=None,
                proveedor_id=p.id,
                suscripcion=get_default_plan_for_rol('provedor_asistencia'),
                fecha_creacion=datetime.utcnow(),
            )
            nuevo_usr.set_password(usr_password)
            nuevo_usr.save()

    p.save()
    return Response(
        {
            'success': True,
            'message': f"Prestador '{p.nombre}' actualizado exitosamente.",
            'proveedor': p.to_dict(),
        },
        status=status.HTTP_200_OK,
    )
