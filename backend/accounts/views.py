import re
import secrets
from datetime import datetime
from django.db import connection, transaction
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from .google_auth import GoogleAuthError, is_google_auth_configured, verify_google_token
from .mercadopago_service import (
    MercadoPagoError,
    consultar_orden_mp,
    crear_orden_checkout,
    interpretar_estado_orden,
    is_mp_configured,
)
from .models import User, Suscripcion, PagoSuscripcion
from .subscriptions import (
    PRESTADOR_ROLES,
    build_clase_resumen,
    get_bulk_consumo,
    get_default_plan_for_rol,
    get_superadmin_dashboard_series,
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


def _generate_unique_username(email):
    local_part = (email.split('@')[0] if '@' in email else email) or 'usuario'
    base = re.sub(r'[^a-zA-Z0-9_]', '_', local_part).strip('_').lower()[:40] or 'usuario'
    candidate = base
    suffix = 1
    while User.objects.filter(username__iexact=candidate).exists():
        candidate = f"{base[:34]}_{suffix}"
        suffix += 1
    return candidate


@api_view(['POST'])
def google_login(request):
    if not is_google_auth_configured():
        return Response(
            {
                'error': 'La autenticación con Google estará disponible próximamente.',
                'pending': True,
            },
            status=status.HTTP_503_SERVICE_UNAVAILABLE,
        )

    data = request.data or {}
    access_token = (data.get('access_token') or '').strip() or None
    credential = (data.get('credential') or '').strip() or None

    if not access_token and not credential:
        return Response(
            {'error': 'Falta el token de Google para iniciar sesión.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    try:
        profile = verify_google_token(access_token=access_token, credential=credential)
    except GoogleAuthError as exc:
        return Response({'error': exc.message}, status=exc.status_code)

    email = profile['email']
    avatar = (profile.get('avatar') or '')[:255] or None
    nombre = (profile.get('nombre') or email.split('@')[0])[:120]

    user = User.objects.select_related('suscripcion').filter(email__iexact=email).first()
    is_new_user = False

    if user:
        if avatar and not user.avatar:
            user.avatar = avatar
            user.save()
    else:
        is_new_user = True
        user = User(
            username=_generate_unique_username(email),
            email=email,
            nombre_completo=nombre,
            rol='propietario',
            suscripcion=get_default_plan_for_rol('propietario'),
            avatar=avatar,
            fecha_creacion=datetime.utcnow(),
        )
        user.set_password(secrets.token_urlsafe(32))
        user.save()

    return Response(
        {
            'success': True,
            'is_new_user': is_new_user,
            'message': (
                f"Cuenta creada con Google. ¡Bienvenido {user.nombre_completo}!"
                if is_new_user
                else f"Bienvenido {user.nombre_completo}"
            ),
            'token': f"autohub-token-{user.id}-{user.rol}",
            'user': user.to_dict(),
        },
        status=status.HTTP_201_CREATED if is_new_user else status.HTTP_200_OK,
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

    if rol in ('provedor_asistencia', 'proveedor_asistencia'):
        return Response(
            {'error': 'Los prestadores de auxilio vial solo pueden ser dados de alta por el Administrador General de AutoHub.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    if rol == 'super_admin':
        return Response(
            {'error': 'No está permitido registrarse como Administrador General.'},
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

    por_clase, mrr_total = build_clase_resumen(por_plan, len(all_items))
    serie_mensual = get_superadmin_dashboard_series(mes_str, months_count=6)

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
                'por_clase': por_clase,
                'mrr_total': mrr_total,
                'serie_mensual': serie_mensual,
            },
            'usuarios': filtered,
        },
        status=status.HTTP_200_OK,
    )


@api_view(['PUT'])
def suscripcion_plan_update(request, plan_id):
    data = request.data or {}
    admin_user_id = data.get('admin_user_id') or request.query_params.get('admin_user_id')
    if not _is_super_admin(admin_user_id):
        return Response(
            {'error': 'Solo el Administrador General (SuperAdmin) puede editar precios o planes.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    plan = Suscripcion.objects.filter(id=plan_id).first()
    if not plan:
        return Response({'error': 'Plan no encontrado.'}, status=status.HTTP_404_NOT_FOUND)

    if 'precio_mensual' in data:
        try:
            precio = float(data['precio_mensual'])
        except (TypeError, ValueError):
            return Response({'error': 'El precio mensual debe ser un número válido.'}, status=status.HTTP_400_BAD_REQUEST)
        if precio < 0:
            return Response({'error': 'El precio mensual no puede ser negativo.'}, status=status.HTTP_400_BAD_REQUEST)
        plan.precio_mensual = round(precio, 2)

    if 'descripcion' in data:
        plan.descripcion = (data['descripcion'] or '').strip()

    plan.save()
    return Response(
        {
            'success': True,
            'message': f"Plan {plan.nombre} actualizado.",
            'plan': plan.to_dict(),
        },
        status=status.HTTP_200_OK,
    )


_PAGOS_SCHEMA_READY = False


def _ensure_pagos_schema():
    """Garantiza que pagos_suscripcion exista y tenga la columna mp_order_id (migrando desde mp_preference_id si hace falta)."""
    global _PAGOS_SCHEMA_READY
    if _PAGOS_SCHEMA_READY:
        return
    with connection.cursor() as cursor:
        if connection.vendor == 'postgresql':
            cursor.execute(
                """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = 'pagos_suscripcion'
                """
            )
            cols = {row[0] for row in cursor.fetchall()}
            if not cols:
                cursor.execute(
                    """
                    CREATE TABLE IF NOT EXISTS public.pagos_suscripcion (
                        id SERIAL PRIMARY KEY,
                        usuario_id INTEGER NOT NULL REFERENCES public.users(id) ON DELETE CASCADE,
                        suscripcion_id INTEGER NOT NULL REFERENCES public.suscripciones(id) ON DELETE RESTRICT,
                        monto NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
                        moneda VARCHAR(10) NOT NULL DEFAULT 'ARS',
                        estado VARCHAR(30) NOT NULL DEFAULT 'pendiente',
                        mp_order_id VARCHAR(120) UNIQUE,
                        mp_payment_id VARCHAR(120),
                        detalle_estado TEXT,
                        es_simulacion BOOLEAN NOT NULL DEFAULT FALSE,
                        fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        fecha_aprobacion TIMESTAMP
                    )
                    """
                )
            elif 'mp_order_id' not in cols and 'mp_preference_id' in cols:
                cursor.execute(
                    "ALTER TABLE public.pagos_suscripcion RENAME COLUMN mp_preference_id TO mp_order_id"
                )
            elif 'mp_order_id' not in cols:
                cursor.execute(
                    "ALTER TABLE public.pagos_suscripcion ADD COLUMN IF NOT EXISTS mp_order_id VARCHAR(120)"
                )
        else:
            cursor.execute("PRAGMA table_info(pagos_suscripcion)")
            cols = {row[1] for row in cursor.fetchall()}
            if not cols:
                cursor.execute(
                    """
                    CREATE TABLE IF NOT EXISTS pagos_suscripcion (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        usuario_id INTEGER NOT NULL,
                        suscripcion_id INTEGER NOT NULL,
                        monto REAL NOT NULL DEFAULT 0.0,
                        moneda VARCHAR(10) NOT NULL DEFAULT 'ARS',
                        estado VARCHAR(30) NOT NULL DEFAULT 'pendiente',
                        mp_order_id VARCHAR(120) UNIQUE,
                        mp_payment_id VARCHAR(120),
                        detalle_estado TEXT,
                        es_simulacion INTEGER NOT NULL DEFAULT 0,
                        fecha_creacion DATETIME,
                        fecha_aprobacion DATETIME
                    )
                    """
                )
            elif 'mp_order_id' not in cols and 'mp_preference_id' in cols:
                cursor.execute(
                    "ALTER TABLE pagos_suscripcion RENAME COLUMN mp_preference_id TO mp_order_id"
                )
            elif 'mp_order_id' not in cols:
                cursor.execute("ALTER TABLE pagos_suscripcion ADD COLUMN mp_order_id VARCHAR(120)")
    _PAGOS_SCHEMA_READY = True


def _aplicar_resultado_orden(pago, order_data):
    """Actualiza PagoSuscripcion y promueve el plan del usuario de forma idempotente."""
    parsed = interpretar_estado_orden(order_data)
    with transaction.atomic():
        pago.estado = parsed['estado']
        if parsed['mp_payment_id']:
            pago.mp_payment_id = parsed['mp_payment_id']
        pago.detalle_estado = parsed['detalle']
        if parsed['estado'] == 'aprobado' and not pago.fecha_aprobacion:
            pago.fecha_aprobacion = datetime.utcnow()
        pago.save()

        if parsed['estado'] == 'aprobado':
            usuario = pago.usuario
            if usuario.suscripcion_id != pago.suscripcion_id:
                usuario.suscripcion_id = pago.suscripcion_id
                usuario.save()
    return pago


@api_view(['POST'])
def mp_crear_orden(request):
    _ensure_pagos_schema()
    data = request.data or {}
    usuario_id = data.get('usuario_id')
    suscripcion_id = data.get('suscripcion_id')
    codigo = (data.get('codigo') or '').strip()
    origin_url = (data.get('origin_url') or '').strip() or request.build_absolute_uri('/').rstrip('/')

    usuario = User.objects.select_related('suscripcion').filter(id=usuario_id).first() if usuario_id else None
    if not usuario or usuario.rol != 'propietario':
        return Response(
            {'error': 'Solo los propietarios pueden iniciar pagos de suscripción.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    if suscripcion_id:
        plan = Suscripcion.objects.filter(id=suscripcion_id, activo=True).first()
    elif codigo:
        plan = Suscripcion.objects.filter(codigo=codigo, activo=True).first()
    else:
        return Response({'error': 'Indicá el plan a contratar.'}, status=status.HTTP_400_BAD_REQUEST)

    if not plan or plan.solo_super_admin or plan.publico != 'propietario':
        return Response(
            {'error': 'El plan seleccionado no está disponible para propietarios.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if usuario.suscripcion_id == plan.id:
        return Response(
            {'error': f"Ya tenés activo el Plan {plan.nombre}."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if float(plan.precio_mensual or 0) <= 0:
        return Response(
            {
                'error': (
                    f"El Plan {plan.nombre} todavía no tiene un precio definido para cobrar por Mercado Pago. "
                    f"Cargá un monto mayor a $0 desde el panel SuperAdmin."
                ),
                'code': 'PRICE_NOT_SET',
            },
            status=status.HTTP_400_BAD_REQUEST,
        )

    if not is_mp_configured():
        return Response(
            {
                'error': 'Mercado Pago no está configurado en el servidor (falta la variable MP_ACCESS_TOKEN).',
                'code': 'MP_NOT_CONFIGURED',
            },
            status=status.HTTP_503_SERVICE_UNAVAILABLE,
        )

    pago = PagoSuscripcion.objects.create(
        usuario=usuario,
        suscripcion=plan,
        monto=float(plan.precio_mensual),
        moneda='ARS',
        estado='pendiente',
        es_simulacion=False,
        fecha_creacion=datetime.utcnow(),
    )

    try:
        mp_res = crear_orden_checkout(pago, plan, usuario, origin_url)
    except MercadoPagoError as exc:
        pago.estado = 'rechazado'
        pago.detalle_estado = exc.message
        pago.save()
        return Response({'error': exc.message}, status=exc.status_code)

    pago.mp_order_id = mp_res['order_id']
    pago.save()

    return Response(
        {
            'success': True,
            'pago': pago.to_dict(),
            'order_id': mp_res['order_id'],
            'checkout_url': mp_res['checkout_url'],
        },
        status=status.HTTP_201_CREATED,
    )


@api_view(['POST'])
def mp_confirmar_orden(request):
    _ensure_pagos_schema()
    data = request.data or {}
    pago_id = data.get('pago_id')
    order_id = (data.get('order_id') or '').strip() or None
    external_ref = (data.get('external_reference') or '').strip()
    usuario_id = data.get('usuario_id')

    if not pago_id and external_ref.startswith('autohub_pago_'):
        try:
            pago_id = int(external_ref.replace('autohub_pago_', '', 1))
        except ValueError:
            pago_id = None

    pago = None
    if pago_id:
        pago = PagoSuscripcion.objects.select_related('usuario', 'suscripcion').filter(id=pago_id).first()
    elif order_id:
        pago = PagoSuscripcion.objects.select_related('usuario', 'suscripcion').filter(mp_order_id=order_id).first()

    if not pago:
        return Response({'error': 'Registro de pago no encontrado.'}, status=status.HTTP_404_NOT_FOUND)

    if usuario_id and int(usuario_id) != pago.usuario_id:
        return Response({'error': 'No tenés permiso para consultar este pago.'}, status=status.HTTP_403_FORBIDDEN)

    if order_id and not pago.mp_order_id:
        pago.mp_order_id = order_id
        pago.save()

    if pago.estado != 'aprobado':
        if not pago.mp_order_id:
            return Response(
                {'error': 'La orden aún no tiene un identificador de Mercado Pago asociado.'},
                status=status.HTTP_400_BAD_REQUEST,
            )
        try:
            order_data = consultar_orden_mp(pago.mp_order_id)
        except MercadoPagoError as exc:
            return Response({'error': exc.message}, status=exc.status_code)
        _aplicar_resultado_orden(pago, order_data)

    usuario = User.objects.select_related('suscripcion').get(id=pago.usuario_id)
    return Response(
        {
            'success': pago.estado == 'aprobado',
            'estado': pago.estado,
            'pago': pago.to_dict(),
            'user': usuario.to_dict(),
            'consumo': get_user_consumo(usuario),
        },
        status=status.HTTP_200_OK,
    )


@api_view(['POST'])
def mp_webhook(request):
    _ensure_pagos_schema()
    data = request.data or {}
    event_type = str(data.get('type') or request.query_params.get('type') or '').lower()
    action = str(data.get('action') or '').lower()
    data_obj = data.get('data') if isinstance(data.get('data'), dict) else {}
    order_id = (
        data_obj.get('id')
        or request.query_params.get('data.id')
        or request.query_params.get('id')
    )

    if order_id and ('order' in event_type or action.startswith('order') or not event_type):
        pago = PagoSuscripcion.objects.select_related('usuario', 'suscripcion').filter(mp_order_id=str(order_id)).first()
        if pago and pago.estado != 'aprobado' and is_mp_configured():
            try:
                order_data = consultar_orden_mp(str(order_id))
                _aplicar_resultado_orden(pago, order_data)
            except Exception:
                pass

    return Response({'received': True}, status=status.HTTP_200_OK)


@api_view(['POST'])
def user_upgrade_plan(request, user_id):
    _ensure_pagos_schema()
    usuario = User.objects.select_related('suscripcion').filter(id=user_id).first()
    if not usuario:
        return Response({'error': 'Usuario no encontrado.'}, status=status.HTTP_404_NOT_FOUND)
    if usuario.rol != 'propietario':
        return Response(
            {'error': 'Solo los propietarios pueden cambiar su plan desde esta opción.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    data = request.data or {}
    suscripcion_id = data.get('suscripcion_id')
    codigo = (data.get('codigo') or '').strip()
    simular_demo = bool(data.get('simular_demo'))

    if suscripcion_id:
        plan = Suscripcion.objects.filter(id=suscripcion_id, activo=True).first()
    elif codigo:
        plan = Suscripcion.objects.filter(codigo=codigo, activo=True).first()
    else:
        return Response({'error': 'Indicá el plan al que querés cambiar.'}, status=status.HTTP_400_BAD_REQUEST)

    if not plan or plan.solo_super_admin or plan.publico != 'propietario':
        return Response({'error': 'Plan no válido para propietarios.'}, status=status.HTTP_400_BAD_REQUEST)

    es_free = plan.codigo == 'propietario_free' and float(plan.precio_mensual or 0) == 0
    if not es_free:
        if is_mp_configured() and float(plan.precio_mensual or 0) > 0:
            return Response(
                {'error': 'Este plan requiere completar el pago a través de Mercado Pago.'},
                status=status.HTTP_403_FORBIDDEN,
            )
        if not simular_demo:
            return Response(
                {'error': 'Para activar un plan pago sin pasarela activa, confirmá el modo demo o configurá Mercado Pago.'},
                status=status.HTTP_400_BAD_REQUEST,
            )

    with transaction.atomic():
        usuario.suscripcion = plan
        usuario.save()
        if not es_free:
            PagoSuscripcion.objects.create(
                usuario=usuario,
                suscripcion=plan,
                monto=float(plan.precio_mensual or 0),
                moneda='ARS',
                estado='aprobado',
                detalle_estado='Activación en Modo Demo (sin MP_ACCESS_TOKEN o precio por definir)',
                es_simulacion=True,
                fecha_creacion=datetime.utcnow(),
                fecha_aprobacion=datetime.utcnow(),
            )

    return Response(
        {
            'success': True,
            'message': f"Tu cuenta ahora tiene activo el Plan {plan.nombre}.",
            'user': usuario.to_dict(),
            'consumo': get_user_consumo(usuario),
        },
        status=status.HTTP_200_OK,
    )


@api_view(['GET'])
def pagos_historial(request):
    usuario_id = request.query_params.get('usuario_id')
    admin_user_id = request.query_params.get('admin_user_id')

    if not _is_super_admin(admin_user_id) and not usuario_id:
        return Response({'error': 'Indicá usuario_id para consultar el historial.'}, status=status.HTTP_400_BAD_REQUEST)

    pagos_list = []
    db_warning = None
    try:
        _ensure_pagos_schema()
        qs = PagoSuscripcion.objects.select_related('usuario', 'suscripcion').order_by('-id')
        if usuario_id:
            qs = qs.filter(usuario_id=usuario_id)
        pagos_list = [p.to_dict() for p in qs[:50]]
    except Exception as exc:
        db_warning = f"Verificá que la tabla pagos_suscripcion exista en Supabase ({exc})."

    payload = {
        'mp_configured': is_mp_configured(),
        'pagos': pagos_list,
    }
    if db_warning:
        payload['db_warning'] = db_warning

    return Response(payload, status=status.HTTP_200_OK)
