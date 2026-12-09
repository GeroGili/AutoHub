from datetime import datetime
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from .models import User, Suscripcion
from .subscriptions import (
    PRESTADOR_ROLES,
    get_bulk_consumo,
    get_default_plan_for_rol,
    get_user_consumo,
)


@api_view(['POST'])
def login_view(request):
    try:
        data = request.data or {}
        email = (data.get('email') or '').strip()
        password = data.get('password') or ''

        if not email or not password:
            return Response(
                {'error': 'Ingresá tu email y contraseña.'},
                status=status.HTTP_400_BAD_REQUEST,
            )

        user = User.objects.select_related('suscripcion').filter(email__iexact=email).first()
        if not user or not user.check_password(password):
            return Response(
                {'error': 'Credenciales inválidas. Verificá tu email y contraseña.'},
                status=status.HTTP_401_UNAUTHORIZED,
            )

        return Response(
            {
                'success': True,
                'message': f"Bienvenido {user.nombre_completo}",
                'token': f"autohub-token-{user.id}-{user.rol}",
                'user': user.to_dict(),
            },
            status=status.HTTP_200_OK,
        )
    except Exception:
        return Response(
            {'error': 'Error interno en el servidor'},
            status=status.HTTP_500_INTERNAL_SERVER_ERROR,
        )


@api_view(['POST'])
def google_login(request):
    return Response(
        {
            'error': 'La autenticación con Google estará disponible próximamente.',
            'pending': True,
        },
        status=status.HTTP_503_SERVICE_UNAVAILABLE,
    )


@api_view(['POST'])
def cambiar_password(request):
    data = request.data or {}
    email = (data.get('email') or '').strip()
    password_actual = data.get('password_actual') or ''
    password_nueva = data.get('password_nueva') or ''

    if not email or not password_actual or not password_nueva:
        return Response(
            {'error': 'Completá tu email, contraseña actual y la nueva contraseña.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    user = User.objects.filter(email__iexact=email).first()
    if not user or not user.check_password(password_actual):
        return Response(
            {'error': 'Email o contraseña actual incorrectos.'},
            status=status.HTTP_401_UNAUTHORIZED,
        )

    if len(password_nueva) < 8:
        return Response(
            {'error': 'La nueva contraseña debe tener al menos 8 caracteres.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if password_nueva == password_actual:
        return Response(
            {'error': 'La nueva contraseña no puede ser igual a la actual.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    user.set_password(password_nueva)
    user.save()

    return Response(
        {
            'success': True,
            'message': 'Contraseña actualizada con éxito. Ya podés iniciar sesión.',
        },
        status=status.HTTP_200_OK,
    )


@api_view(['POST'])
def register_view(request):
    data = request.data or {}
    username = (data.get('username') or '').strip()
    email = (data.get('email') or '').strip()
    password = data.get('password') or ''
    nombre_completo = (data.get('nombre_completo') or '').strip()
    rol = data.get('rol') or 'propietario'

    if not all([username, email, password, nombre_completo]):
        return Response(
            {'error': 'Faltan campos obligatorios para el registro.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if rol == 'admin_taller':
        return Response(
            {'error': 'Los usuarios de Taller solo pueden ser dados de alta por el Administrador General de AutoHub.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    if rol == 'mecanico':
        return Response(
            {'error': 'Los mecánicos solo pueden ser dados de alta por el Administrador de su Taller.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    if User.objects.filter(username__iexact=username).exists():
        return Response(
            {'error': 'El nombre de usuario ya está en uso.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(email__iexact=email).exists():
        return Response(
            {'error': 'Ya existe una cuenta registrada con ese correo electrónico.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    nuevo_user = User(
        username=username,
        email=email,
        nombre_completo=nombre_completo,
        telefono=data.get('telefono'),
        rol=rol,
        taller_id=data.get('taller_id'),
        proveedor_id=data.get('proveedor_id'),
        suscripcion=get_default_plan_for_rol(rol),
        fecha_creacion=datetime.utcnow(),
    )
    nuevo_user.set_password(password)
    nuevo_user.save()

    return Response(
        {
            'success': True,
            'message': 'Cuenta creada exitosamente',
            'token': f"autohub-token-{nuevo_user.id}-{nuevo_user.rol}",
            'user': nuevo_user.to_dict(),
        },
        status=status.HTTP_201_CREATED,
    )


@api_view(['GET'])
def me_view(request):
    user_id = request.query_params.get('user_id')
    if user_id:
        user = User.objects.select_related('suscripcion').filter(id=user_id).first()
    else:
        user = User.objects.select_related('suscripcion').order_by('id').first()
    if not user:
        return Response({'error': 'Usuario no encontrado'}, status=status.HTTP_404_NOT_FOUND)
    return Response(user.to_dict(), status=status.HTTP_200_OK)


@api_view(['GET'])
def users_list(request):
    rol = request.query_params.get('rol')
    taller_id = request.query_params.get('taller_id')
    qs = User.objects.select_related('suscripcion').all()
    if rol:
        qs = qs.filter(rol=rol)
    if taller_id:
        qs = qs.filter(taller_id=taller_id)
    return Response([u.to_dict() for u in qs.order_by('id')], status=status.HTTP_200_OK)


@api_view(['POST'])
def add_mecanico(request):
    data = request.data or {}
    admin_user_id = data.get('admin_user_id')
    admin_user = User.objects.filter(id=admin_user_id).first() if admin_user_id else None

    if not admin_user or admin_user.rol != 'admin_taller':
        return Response(
            {'error': 'Solo un Administrador de Taller puede dar de alta mecánicos.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    taller_id = admin_user.taller_id or 1

    username = (data.get('username') or '').strip()
    email = (data.get('email') or '').strip()
    password = data.get('password') or ''
    nombre_completo = (data.get('nombre_completo') or '').strip()
    telefono = (data.get('telefono') or '').strip() or None

    if not all([username, email, password, nombre_completo]):
        return Response(
            {'error': 'Faltan campos obligatorios (nombre completo, usuario, email y contraseña).'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if len(password) < 6:
        return Response(
            {'error': 'La contraseña debe tener al menos 6 caracteres.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(username__iexact=username).exists():
        return Response(
            {'error': 'El nombre de usuario ya está en uso.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(email__iexact=email).exists():
        return Response(
            {'error': 'Ya existe una cuenta registrada con ese correo electrónico.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    nuevo_mecanico = User(
        username=username,
        email=email,
        nombre_completo=nombre_completo,
        telefono=telefono,
        rol='mecanico',
        taller_id=taller_id,
        proveedor_id=None,
        suscripcion=get_default_plan_for_rol('mecanico'),
        fecha_creacion=datetime.utcnow(),
    )
    nuevo_mecanico.set_password(password)
    nuevo_mecanico.save()

    return Response(
        {
            'success': True,
            'message': f"Mecánico {nuevo_mecanico.nombre_completo} registrado exitosamente.",
            'mecanico': nuevo_mecanico.to_dict(),
        },
        status=status.HTTP_201_CREATED,
    )


@api_view(['GET', 'PUT'])
def user_detail(request, user_id):
    user = User.objects.select_related('suscripcion').filter(id=user_id).first()
    if not user:
        return Response({'error': 'Usuario no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    if request.method == 'GET':
        return Response(user.to_dict(), status=status.HTTP_200_OK)

    data = request.data or {}
    nombre_completo = (data.get('nombre_completo') if 'nombre_completo' in data else user.nombre_completo or '').strip()
    username = (data.get('username') if 'username' in data else user.username or '').strip()
    email = (data.get('email') if 'email' in data else user.email or '').strip()
    telefono = (
        (data.get('telefono') or '').strip() or None
        if 'telefono' in data
        else user.telefono
    )

    if not all([nombre_completo, username, email]):
        return Response(
            {'error': 'Nombre completo, usuario y email son obligatorios.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(username__iexact=username).exclude(id=user.id).exists():
        return Response(
            {'error': f"El nombre de usuario '{username}' ya está en uso."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(email__iexact=email).exclude(id=user.id).exists():
        return Response(
            {'error': f"Ya existe otra cuenta registrada con el email '{email}'."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    user.nombre_completo = nombre_completo
    user.username = username
    user.email = email
    user.telefono = telefono
    user.save()

    return Response(
        {
            'success': True,
            'message': 'Perfil actualizado con éxito.',
            'user': user.to_dict(),
        },
        status=status.HTTP_200_OK,
    )


def _is_super_admin(user_id):
    if not user_id:
        return None
    user = User.objects.filter(id=user_id).first()
    if user and user.rol == 'super_admin':
        return user
    return None


@api_view(['GET'])
def suscripciones_list(request):
    requester_id = request.query_params.get('admin_user_id') or request.query_params.get('user_id')
    include_super_admin = _is_super_admin(requester_id) is not None
    qs = Suscripcion.objects.filter(activo=True)
    if not include_super_admin:
        qs = qs.filter(solo_super_admin=False)
    publico = request.query_params.get('publico')
    if publico:
        qs = qs.filter(publico=publico)
    return Response([s.to_dict() for s in qs.order_by('id')], status=status.HTTP_200_OK)


@api_view(['GET'])
def user_consumo(request, user_id):
    user = User.objects.select_related('suscripcion').filter(id=user_id).first()
    if not user:
        return Response({'error': 'Usuario no encontrado'}, status=status.HTTP_404_NOT_FOUND)
    mes = request.query_params.get('mes')
    return Response(get_user_consumo(user, mes), status=status.HTTP_200_OK)


@api_view(['PUT'])
def user_suscripcion_update(request, user_id):
    data = request.data or {}
    admin_user_id = data.get('admin_user_id') or request.query_params.get('admin_user_id')
    if not _is_super_admin(admin_user_id):
        return Response(
            {'error': 'Solo el Administrador General (SuperAdmin) puede modificar suscripciones.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    target = User.objects.select_related('suscripcion').filter(id=user_id).first()
    if not target:
        return Response({'error': 'Usuario no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    suscripcion_id = data.get('suscripcion_id')
    codigo = (data.get('codigo') or '').strip()
    if suscripcion_id:
        plan = Suscripcion.objects.filter(id=suscripcion_id, activo=True).first()
    elif codigo:
        plan = Suscripcion.objects.filter(codigo=codigo, activo=True).first()
    else:
        return Response(
            {'error': 'Indicá el plan a asignar (suscripcion_id o codigo).'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if not plan:
        return Response({'error': 'Suscripción no encontrada o inactiva.'}, status=status.HTTP_404_NOT_FOUND)

    if plan.solo_super_admin and target.rol != 'super_admin':
        return Response(
            {'error': 'La suscripción Super Admin solo puede asignarse a usuarios con rol super_admin.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    if plan.publico == 'propietario' and target.rol != 'propietario':
        return Response(
            {'error': 'Los planes de Propietarios solo aplican a cuentas de propietarios.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if plan.publico == 'prestador' and target.rol not in PRESTADOR_ROLES:
        return Response(
            {'error': 'Los planes de Prestadores solo aplican a talleres, mecánicos o proveedores SOS.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    target.suscripcion = plan
    target.save()

    return Response(
        {
            'success': True,
            'message': f"Suscripción de {target.nombre_completo} actualizada a {plan.publico.title()} {plan.nombre}.",
            'user': target.to_dict(),
            'consumo': get_user_consumo(target),
        },
        status=status.HTTP_200_OK,
    )


@api_view(['GET'])
def superadmin_suscripciones_uso(request):
    admin_user_id = request.query_params.get('admin_user_id')
    if not _is_super_admin(admin_user_id):
        return Response(
            {'error': 'Acceso restringido al Administrador General (SuperAdmin).'},
            status=status.HTTP_403_FORBIDDEN,
        )

    mes = request.query_params.get('mes')
    rol_filter = request.query_params.get('rol')
    plan_filter = request.query_params.get('plan_codigo')
    estado_filter = request.query_params.get('estado_cupo')
    search = (request.query_params.get('search') or '').strip().lower()

    qs = User.objects.select_related('suscripcion').exclude(rol='super_admin').order_by('id')
    if rol_filter:
        qs = qs.filter(rol=rol_filter)

    mes_str, all_items = get_bulk_consumo(qs, mes)

    por_plan = {}
    al_limite = 0
    con_excedente_sos = 0
    cerca_limite = 0
    total_eventos_mes = 0
    for item in all_items:
        codigo = item['plan']['codigo']
        por_plan[codigo] = por_plan.get(codigo, 0) + 1
        total_eventos_mes += item['eventos_mes']
        if item['estado_cupo'] == 'al_limite':
            al_limite += 1
        elif item['estado_cupo'] == 'excedido_sos':
            con_excedente_sos += 1
        elif item['estado_cupo'] == 'cerca_limite':
            cerca_limite += 1

    filtered = []
    for item in all_items:
        if plan_filter and item['plan']['codigo'] != plan_filter:
            continue
        if estado_filter and item['estado_cupo'] != estado_filter:
            continue
        if search:
            u = item['usuario']
            haystack = f"{u['nombre_completo']} {u['username']} {u['email']}".lower()
            if search not in haystack:
                continue
        filtered.append(item)

    return Response(
        {
            'mes': mes_str,
            'resumen': {
                'total_usuarios': len(all_items),
                'total_eventos_mes': total_eventos_mes,
                'al_limite': al_limite,
                'con_excedente_sos': con_excedente_sos,
                'cerca_limite': cerca_limite,
                'por_plan': por_plan,
            },
            'usuarios': filtered,
        },
        status=status.HTTP_200_OK,
    )
