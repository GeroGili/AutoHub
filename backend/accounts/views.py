from datetime import datetime
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from .models import User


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

        user = User.objects.filter(email__iexact=email).first()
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
        user = User.objects.filter(id=user_id).first()
    else:
        user = User.objects.order_by('id').first()
    if not user:
        return Response({'error': 'Usuario no encontrado'}, status=status.HTTP_404_NOT_FOUND)
    return Response(user.to_dict(), status=status.HTTP_200_OK)


@api_view(['GET'])
def users_list(request):
    rol = request.query_params.get('rol')
    taller_id = request.query_params.get('taller_id')
    qs = User.objects.all()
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
    user = User.objects.filter(id=user_id).first()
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
