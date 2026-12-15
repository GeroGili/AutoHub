from datetime import datetime
from django.db import connection, IntegrityError, transaction
from django.db.models import Count, F
from rest_framework import status
from rest_framework.decorators import api_view
from rest_framework.response import Response
from accounts.models import User
from accounts.views import _is_super_admin
from accounts.subscriptions import get_default_plan_for_rol, get_user_consumo
from vehiculos.models import Vehiculo
from asistencias.models import ProveedorAsistencia, SolicitudAsistencia
from .models import Rubro, Taller, Presupuesto, OrdenTrabajo, InventarioRepuesto, Calificacion


DEFAULT_RUBROS_TALLERES = (
    ('Mecánica General', 'Mantenimiento preventivo, tren delantero, frenos, suspensión y motor', 'taller'),
    ('Electricidad y Electrónica', 'Inyección electrónica, diagnóstico computarizado, baterías y alternadores', 'taller'),
    ('Chapa y Pintura', 'Carrocería, chapería integral, cabina de pintura y estética vehicular', 'taller'),
    ('Gomería y Alineación', 'Neumáticos, balanceo, alineación 3D y reparación de llantas', 'taller'),
    ('Aire Acondicionado', 'Climatización automotriz, carga de gas, compresores y radiadores', 'taller'),
    ('Lubricentro y Diagnóstico', 'Cambio de aceite y filtros, fluidos de transmisión y chequeo rápido', 'taller'),
)
DEFAULT_RUBROS_PRESTADORES = (
    ('Grúa y Remolque', 'Traslado de vehículos livianos, utilitarios y camilla 24hs', 'prestador'),
    ('Auxilio Mecánico Ligero', 'Reparaciones rápidas en vía pública para volver a circular', 'prestador'),
    ('Batería y Arranque', 'Puente de batería, diagnóstico de carga y recambio a domicilio', 'prestador'),
    ('Asistencia de Neumáticos', 'Auxilio por pinchaduras, cambio de rueda y vulcanizado móvil', 'prestador'),
    ('Combustible y Cerrajería', 'Suministro de combustible de emergencia y apertura vehicular', 'prestador'),
)
VALID_RUBRO_TIPOS = ('taller', 'prestador', 'ambos')
_RUBROS_READY_DBS = set()


def _ensure_rubros_schema():
    """Garantiza tabla rubros (con tipo), columnas rubro_id en talleres/proveedores y catálogo inicial."""
    db_key = f"v2:{connection.settings_dict.get('NAME') or 'default'}"
    if db_key in _RUBROS_READY_DBS:
        return

    with connection.cursor() as cursor:
        if connection.vendor == 'postgresql':
            cursor.execute(
                """
                CREATE TABLE IF NOT EXISTS rubros (
                    id SERIAL PRIMARY KEY,
                    nombre VARCHAR(100) UNIQUE NOT NULL,
                    descripcion VARCHAR(255),
                    tipo VARCHAR(30) NOT NULL DEFAULT 'taller',
                    activo BOOLEAN NOT NULL DEFAULT TRUE,
                    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                );
                """
            )
            cursor.execute(
                "ALTER TABLE rubros ADD COLUMN IF NOT EXISTS tipo VARCHAR(30) NOT NULL DEFAULT 'taller';"
            )
            cursor.execute(
                "ALTER TABLE talleres ADD COLUMN IF NOT EXISTS rubro_id INTEGER REFERENCES rubros(id) ON DELETE SET NULL;"
            )
            cursor.execute(
                "ALTER TABLE proveedores_asistencia ADD COLUMN IF NOT EXISTS rubro_id INTEGER REFERENCES rubros(id) ON DELETE SET NULL;"
            )
            cursor.execute("CREATE INDEX IF NOT EXISTS idx_talleres_rubro ON talleres(rubro_id);")
            cursor.execute("CREATE INDEX IF NOT EXISTS idx_proveedores_rubro ON proveedores_asistencia(rubro_id);")
        else:
            cursor.execute(
                """
                CREATE TABLE IF NOT EXISTS rubros (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    nombre VARCHAR(100) UNIQUE NOT NULL,
                    descripcion VARCHAR(255),
                    tipo VARCHAR(30) NOT NULL DEFAULT 'taller',
                    activo BOOLEAN NOT NULL DEFAULT 1,
                    fecha_creacion DATETIME DEFAULT CURRENT_TIMESTAMP
                );
                """
            )
            cursor.execute("PRAGMA table_info(rubros)")
            cols_rubros = {row[1] for row in cursor.fetchall()}
            if 'tipo' not in cols_rubros:
                cursor.execute(
                    "ALTER TABLE rubros ADD COLUMN tipo VARCHAR(30) NOT NULL DEFAULT 'taller'"
                )
            cursor.execute("PRAGMA table_info(talleres)")
            cols_talleres = {row[1] for row in cursor.fetchall()}
            if 'rubro_id' not in cols_talleres:
                cursor.execute(
                    "ALTER TABLE talleres ADD COLUMN rubro_id INTEGER REFERENCES rubros(id) ON DELETE SET NULL"
                )
            cursor.execute("PRAGMA table_info(proveedores_asistencia)")
            cols_prov = {row[1] for row in cursor.fetchall()}
            if 'rubro_id' not in cols_prov:
                cursor.execute(
                    "ALTER TABLE proveedores_asistencia ADD COLUMN rubro_id INTEGER REFERENCES rubros(id) ON DELETE SET NULL"
                )

    now = datetime.utcnow()
    if not Rubro.objects.filter(tipo__in=['taller', 'ambos']).exists():
        for nombre_r, desc_r, tipo_r in DEFAULT_RUBROS_TALLERES:
            Rubro.objects.get_or_create(
                nombre=nombre_r,
                defaults={'descripcion': desc_r, 'tipo': tipo_r, 'activo': True, 'fecha_creacion': now},
            )

    if not Rubro.objects.filter(tipo__in=['prestador', 'ambos']).exists():
        for nombre_r, desc_r, tipo_r in DEFAULT_RUBROS_PRESTADORES:
            Rubro.objects.get_or_create(
                nombre=nombre_r,
                defaults={'descripcion': desc_r, 'tipo': tipo_r, 'activo': True, 'fecha_creacion': now},
            )

    default_taller_rubro = (
        Rubro.objects.filter(nombre='Mecánica General').first()
        or Rubro.objects.filter(tipo__in=['taller', 'ambos']).order_by('id').first()
    )
    if default_taller_rubro:
        Taller.objects.filter(rubro_id__isnull=True).update(rubro=default_taller_rubro)

    default_prov_rubro = (
        Rubro.objects.filter(nombre='Grúa y Remolque').first()
        or Rubro.objects.filter(tipo__in=['prestador', 'ambos']).order_by('id').first()
    )
    if default_prov_rubro:
        ProveedorAsistencia.objects.filter(rubro_id__isnull=True).update(rubro=default_prov_rubro)

    _RUBROS_READY_DBS.add(db_key)


def resolve_active_rubro(rubro_id_raw, target_tipo):
    """Valida que el rubro exista, esté activo y aplique a target_tipo ('taller' o 'prestador')."""
    if rubro_id_raw in (None, ''):
        return None, 'Debés seleccionar un rubro válido antes de cargar el detalle.'
    try:
        rubro_id_int = int(rubro_id_raw)
    except (TypeError, ValueError):
        return None, 'El rubro seleccionado es inválido.'

    rubro_obj = Rubro.objects.filter(
        id=rubro_id_int,
        activo=True,
        tipo__in=[target_tipo, 'ambos'],
    ).first()
    if not rubro_obj:
        etiqueta = 'talleres' if target_tipo == 'taller' else 'prestadores de auxilio'
        return None, f"El rubro seleccionado no existe, está inactivo o no aplica para {etiqueta}."
    return rubro_obj, None


# ---------------- PRESUPUESTOS ----------------
@api_view(['GET', 'POST'])
def presupuestos_list_create(request):
    if request.method == 'GET':
        taller_id = request.query_params.get('taller_id')
        propietario_id = request.query_params.get('propietario_id')
        qs = Presupuesto.objects.select_related('vehiculo', 'propietario', 'taller').all()
        if taller_id:
            qs = qs.filter(taller_id=taller_id)
        if propietario_id:
            qs = qs.filter(propietario_id=propietario_id)
        return Response([p.to_dict() for p in qs.order_by('-id')], status=status.HTTP_200_OK)

    data = request.data or {}
    propietario_id = data.get('propietario_id')
    vehiculo_id = data.get('vehiculo_id')
    taller_id = data.get('taller_id')

    propietario = User.objects.select_related('suscripcion').filter(id=propietario_id).first() if propietario_id else None
    if not propietario or propietario.rol != 'propietario':
        return Response(
            {'error': 'Solo los clientes propietarios pueden solicitar presupuestos.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    consumo = get_user_consumo(propietario)
    if consumo['eventos_en_limite']:
        plan = consumo['plan']
        limite = plan['limite_eventos_mes']
        return Response(
            {
                'error': (
                    f"Alcanzaste el límite de {limite} eventos mensuales incluidos en tu plan {plan['nombre']}. "
                    f"Podés solicitar un cambio de plan o esperar al próximo mes."
                ),
                'code': 'LIMIT_EVENTS_REACHED',
                'consumo': consumo,
            },
            status=status.HTTP_403_FORBIDDEN,
        )

    vehiculo = Vehiculo.objects.filter(id=vehiculo_id, propietario_id=propietario.id).first()
    if not vehiculo:
        return Response(
            {'error': 'El vehículo seleccionado no te pertenece.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    nuevo = Presupuesto.objects.create(
        vehiculo_id=vehiculo.id,
        propietario_id=propietario.id,
        taller_id=taller_id,
        descripcion_problema=data.get('descripcion_problema') or '',
        estado='pendiente',
        fecha_solicitud=datetime.utcnow(),
    )
    return Response(nuevo.to_dict(), status=status.HTTP_201_CREATED)


@api_view(['PUT'])
def presupuesto_update(request, p_id):
    p = Presupuesto.objects.select_related('vehiculo', 'propietario', 'taller').filter(id=p_id).first()
    if not p:
        return Response({'error': 'Presupuesto no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    data = request.data or {}
    if 'monto_estimado' in data:
        p.monto_estimado = float(data['monto_estimado'])
    if 'detalle_items' in data:
        p.detalle_items = data['detalle_items']
    if 'estado' in data:
        p.estado = data['estado']
    p.fecha_respuesta = datetime.utcnow()
    p.save()
    return Response(p.to_dict(), status=status.HTTP_200_OK)


def _sync_pg_sequence(table_name):
    """Sincroniza la secuencia SERIAL de PostgreSQL si quedó desfasada tras cargas manuales."""
    if connection.vendor != 'postgresql':
        return
    with connection.cursor() as cursor:
        cursor.execute(
            f"SELECT setval(pg_get_serial_sequence('{table_name}', 'id'), COALESCE((SELECT MAX(id) FROM {table_name}), 1), true)"
        )


def _parse_int(val, default=0):
    if val is None or val == '':
        return default
    return int(val)


def _parse_float(val, default=0.0):
    if val is None or val == '':
        return default
    return float(val)


# ---------------- ÓRDENES DE TRABAJO ----------------
@api_view(['GET', 'POST'])
def ordenes_list_create(request):
    if request.method == 'GET':
        taller_id = request.query_params.get('taller_id')
        mecanico_id = request.query_params.get('mecanico_id')
        qs = OrdenTrabajo.objects.select_related('vehiculo', 'taller', 'mecanico').all()
        if taller_id:
            qs = qs.filter(taller_id=taller_id)
        if mecanico_id:
            qs = qs.filter(mecanico_id=mecanico_id)
        return Response([o.to_dict() for o in qs.order_by('-id')], status=status.HTTP_200_OK)

    data = request.data or {}
    vehiculo_id = data.get('vehiculo_id')
    taller_id = data.get('taller_id')
    if not vehiculo_id or not taller_id:
        return Response(
            {'error': 'vehiculo_id y taller_id son obligatorios'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    try:
        mano_obra = _parse_float(data.get('costo_mano_obra'), 0.0)
        repuestos = _parse_float(data.get('costo_repuestos'), 0.0)
        mecanico_id = _parse_int(data.get('mecanico_id'), None)
    except (TypeError, ValueError):
        return Response({'error': 'Los costos o el mecánico indicado son inválidos.'}, status=status.HTTP_400_BAD_REQUEST)

    year = datetime.utcnow().year
    seq_num = (OrdenTrabajo.objects.order_by('-id').values_list('id', flat=True).first() or 0) + 1
    numero_orden = f"OT-{year}-{seq_num:05d}"
    while OrdenTrabajo.objects.filter(numero_orden=numero_orden).exists():
        seq_num += 1
        numero_orden = f"OT-{year}-{seq_num:05d}"

    create_kwargs = {
        'numero_orden': numero_orden,
        'vehiculo_id': vehiculo_id,
        'taller_id': taller_id,
        'mecanico_id': mecanico_id,
        'descripcion_problema': (data.get('descripcion_problema') or '').strip() or 'Ingreso a taller',
        'diagnostico': (data.get('diagnostico') or '').strip() or None,
        'repuestos_usados': (data.get('repuestos_usados') or '').strip() or None,
        'estado': data.get('estado') or 'Ingresado',
        'costo_mano_obra': mano_obra,
        'costo_repuestos': repuestos,
        'costo_total': mano_obra + repuestos,
        'fecha_ingreso': datetime.utcnow(),
        'fecha_estimada': ((data.get('fecha_estimada') or datetime.utcnow().strftime('%Y-%m-%d')).strip())[:50],
    }

    try:
        nueva = OrdenTrabajo.objects.create(**create_kwargs)
    except IntegrityError:
        _sync_pg_sequence('ordenes_trabajo')
        nueva = OrdenTrabajo.objects.create(**create_kwargs)

    return Response(nueva.to_dict(), status=status.HTTP_201_CREATED)


@api_view(['PUT'])
def orden_update(request, o_id):
    o = OrdenTrabajo.objects.select_related('vehiculo', 'taller', 'mecanico').filter(id=o_id).first()
    if not o:
        return Response({'error': 'Orden no encontrada'}, status=status.HTTP_404_NOT_FOUND)

    data = request.data or {}
    if 'vehiculo_id' in data and data['vehiculo_id']:
        v_obj = Vehiculo.objects.filter(id=data['vehiculo_id']).first()
        if not v_obj:
            return Response({'error': 'El vehículo seleccionado no existe.'}, status=status.HTTP_404_NOT_FOUND)
        o.vehiculo_id = v_obj.id

    if 'descripcion_problema' in data:
        problema = (data.get('descripcion_problema') or '').strip()
        if not problema:
            return Response({'error': 'La descripción del problema no puede quedar vacía.'}, status=status.HTTP_400_BAD_REQUEST)
        o.descripcion_problema = problema

    if 'estado' in data and data['estado']:
        o.estado = data['estado']
        if o.estado in ('Finalizado', 'Entregado'):
            o.fecha_finalizacion = o.fecha_finalizacion or datetime.utcnow()
        else:
            o.fecha_finalizacion = None

    if 'diagnostico' in data:
        o.diagnostico = (data.get('diagnostico') or '').strip() or None

    if 'mecanico_id' in data:
        try:
            o.mecanico_id = _parse_int(data.get('mecanico_id'), None)
        except (TypeError, ValueError):
            return Response({'error': 'El mecánico seleccionado es inválido.'}, status=status.HTTP_400_BAD_REQUEST)

    try:
        if 'costo_mano_obra' in data:
            o.costo_mano_obra = _parse_float(data.get('costo_mano_obra'), 0.0)
        if 'costo_repuestos' in data:
            o.costo_repuestos = _parse_float(data.get('costo_repuestos'), 0.0)
    except (TypeError, ValueError):
        return Response({'error': 'Los costos deben ser numéricos válidos.'}, status=status.HTTP_400_BAD_REQUEST)

    if (o.costo_mano_obra or 0) < 0 or (o.costo_repuestos or 0) < 0:
        return Response({'error': 'Los costos no pueden ser negativos.'}, status=status.HTTP_400_BAD_REQUEST)

    if 'repuestos_usados' in data:
        o.repuestos_usados = (data.get('repuestos_usados') or '').strip() or None
    if 'fecha_estimada' in data:
        o.fecha_estimada = ((data.get('fecha_estimada') or '').strip())[:50] or None

    o.costo_total = round((o.costo_mano_obra or 0) + (o.costo_repuestos or 0), 2)
    o.save()
    o.refresh_from_db()
    return Response(o.to_dict(), status=status.HTTP_200_OK)


# ---------------- INVENTARIO REPUESTOS ----------------
@api_view(['GET', 'POST'])
def inventario_list_create(request):
    if request.method == 'GET':
        taller_id = request.query_params.get('taller_id')
        qs = InventarioRepuesto.objects.all()
        if taller_id:
            qs = qs.filter(taller_id=taller_id)
        return Response([i.to_dict() for i in qs.order_by('nombre')], status=status.HTTP_200_OK)

    data = request.data or {}
    nombre = (data.get('nombre') or '').strip()
    if not nombre:
        return Response({'error': 'El nombre o descripción del repuesto es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)

    try:
        taller_id = _parse_int(data.get('taller_id'), 1)
        stock_actual = _parse_int(data.get('stock_actual'), 0)
        stock_minimo = _parse_int(data.get('stock_minimo'), 5)
        precio_unitario = _parse_float(data.get('precio_unitario'), 0.0)
    except (TypeError, ValueError):
        return Response({'error': 'Stock, mínimo o precio unitario inválidos.'}, status=status.HTTP_400_BAD_REQUEST)

    if stock_actual < 0 or stock_minimo < 0 or precio_unitario < 0:
        return Response({'error': 'El stock y el precio no pueden ser negativos.'}, status=status.HTTP_400_BAD_REQUEST)

    codigo = ((data.get('codigo') or f"REP-{InventarioRepuesto.objects.count() + 100}").strip())[:50]
    categoria = ((data.get('categoria') or 'Mantenimiento').strip())[:80]
    ubicacion = ((data.get('ubicacion') or 'Estante Central').strip())[:50]

    create_kwargs = {
        'taller_id': taller_id,
        'codigo': codigo,
        'nombre': nombre[:150],
        'categoria': categoria,
        'stock_actual': stock_actual,
        'stock_minimo': stock_minimo,
        'precio_unitario': round(precio_unitario, 2),
        'ubicacion': ubicacion,
    }

    try:
        item = InventarioRepuesto.objects.create(**create_kwargs)
    except IntegrityError as exc:
        _sync_pg_sequence('inventario_repuestos')
        try:
            item = InventarioRepuesto.objects.create(**create_kwargs)
        except Exception as retry_exc:
            return Response(
                {'error': f"No se pudo guardar el repuesto: {retry_exc}"},
                status=status.HTTP_400_BAD_REQUEST,
            )
    except Exception as exc:
        return Response(
            {'error': f"No se pudo crear el repuesto en inventario: {exc}"},
            status=status.HTTP_400_BAD_REQUEST,
        )

    return Response(item.to_dict(), status=status.HTTP_201_CREATED)


@api_view(['PUT'])
def inventario_update(request, item_id):
    item = InventarioRepuesto.objects.filter(id=item_id).first()
    if not item:
        return Response({'error': 'Item no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    data = request.data or {}
    try:
        if 'stock_actual' in data:
            item.stock_actual = _parse_int(data['stock_actual'], item.stock_actual)
        if 'stock_minimo' in data:
            item.stock_minimo = _parse_int(data['stock_minimo'], item.stock_minimo)
        if 'precio_unitario' in data:
            item.precio_unitario = _parse_float(data['precio_unitario'], item.precio_unitario)
    except (TypeError, ValueError):
        return Response({'error': 'Stock o precio unitario inválidos.'}, status=status.HTTP_400_BAD_REQUEST)

    if 'ubicacion' in data:
        item.ubicacion = ((data['ubicacion'] or '').strip())[:50]
    if 'nombre' in data:
        nombre = (data['nombre'] or '').strip()
        if not nombre:
            return Response({'error': 'El nombre del repuesto es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        item.nombre = nombre[:150]
    if 'categoria' in data:
        item.categoria = ((data['categoria'] or 'Mantenimiento').strip())[:80]
    if 'codigo' in data and (data['codigo'] or '').strip():
        item.codigo = data['codigo'].strip()[:50]

    item.save()
    return Response(item.to_dict(), status=status.HTTP_200_OK)


# ---------------- RUBROS ----------------
def _rubro_to_dict_with_counts(r):
    talleres_count = getattr(r, 'talleres_count', None)
    if talleres_count is None:
        talleres_count = Taller.objects.filter(rubro_id=r.id).count()
    proveedores_count = getattr(r, 'proveedores_count', None)
    if proveedores_count is None:
        proveedores_count = ProveedorAsistencia.objects.filter(rubro_id=r.id).count()
    item = r.to_dict()
    item['talleres_count'] = talleres_count
    item['proveedores_count'] = proveedores_count
    item['uso_count'] = talleres_count + proveedores_count
    return item


@api_view(['GET', 'POST'])
def rubros_list_create(request):
    _ensure_rubros_schema()

    if request.method == 'GET':
        solo_activos = str(request.query_params.get('solo_activos') or '').lower() in ('1', 'true', 'yes')
        tipo = (request.query_params.get('tipo') or '').strip().lower()
        qs = Rubro.objects.annotate(
            talleres_count=Count('talleres', distinct=True),
            proveedores_count=Count('proveedores', distinct=True),
        ).order_by('nombre', 'id')
        if solo_activos:
            qs = qs.filter(activo=True)
        if tipo in ('taller', 'prestador'):
            qs = qs.filter(tipo__in=[tipo, 'ambos'])
        elif tipo == 'ambos':
            qs = qs.filter(tipo='ambos')
        return Response([_rubro_to_dict_with_counts(r) for r in qs], status=status.HTTP_200_OK)

    data = request.data or {}
    admin_user_id = data.get('admin_user_id') or request.query_params.get('admin_user_id')
    if not _is_super_admin(admin_user_id):
        return Response(
            {'error': 'Acceso restringido: solo el Super Admin puede crear o administrar rubros.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    nombre = (data.get('nombre') or '').strip()
    descripcion = (data.get('descripcion') or '').strip()[:255] or None
    tipo = (data.get('tipo') or 'taller').strip().lower()
    activo = bool(data.get('activo', True))

    if not nombre:
        return Response({'error': 'El nombre del rubro es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
    if len(nombre) > 100:
        return Response({'error': 'El nombre del rubro no puede superar los 100 caracteres.'}, status=status.HTTP_400_BAD_REQUEST)
    if tipo not in VALID_RUBRO_TIPOS:
        return Response({'error': 'Tipo de rubro inválido (use taller, prestador o ambos).'}, status=status.HTTP_400_BAD_REQUEST)
    if Rubro.objects.filter(nombre__iexact=nombre).exists():
        return Response({'error': f"Ya existe un rubro llamado '{nombre}'."}, status=status.HTTP_400_BAD_REQUEST)

    rubro = Rubro.objects.create(
        nombre=nombre,
        descripcion=descripcion,
        tipo=tipo,
        activo=activo,
        fecha_creacion=datetime.utcnow(),
    )
    return Response(
        {'success': True, 'message': f"Rubro '{rubro.nombre}' creado exitosamente.", 'rubro': _rubro_to_dict_with_counts(rubro)},
        status=status.HTTP_201_CREATED,
    )


@api_view(['PUT', 'DELETE'])
def rubro_detail(request, r_id):
    _ensure_rubros_schema()
    data = request.data if isinstance(request.data, dict) else {}
    admin_user_id = data.get('admin_user_id') or request.query_params.get('admin_user_id')
    if not _is_super_admin(admin_user_id):
        return Response(
            {'error': 'Acceso restringido: solo el Super Admin puede modificar o eliminar rubros.'},
            status=status.HTTP_403_FORBIDDEN,
        )

    rubro = Rubro.objects.filter(id=r_id).first()
    if not rubro:
        return Response({'error': 'Rubro no encontrado.'}, status=status.HTTP_404_NOT_FOUND)

    if request.method == 'DELETE':
        talleres_asoc = Taller.objects.filter(rubro_id=rubro.id).count()
        prov_asoc = ProveedorAsistencia.objects.filter(rubro_id=rubro.id).count()
        if talleres_asoc > 0 or prov_asoc > 0:
            return Response(
                {
                    'error': (
                        f"No se puede eliminar '{rubro.nombre}' porque está asignado a "
                        f"{talleres_asoc} taller(es) y {prov_asoc} prestador(es). "
                        "Podés desactivarlo o reasignarlos primero."
                    )
                },
                status=status.HTTP_400_BAD_REQUEST,
            )
        nombre_eliminado = rubro.nombre
        rubro.delete()
        return Response(
            {'success': True, 'message': f"Rubro '{nombre_eliminado}' eliminado."},
            status=status.HTTP_200_OK,
        )

    if 'nombre' in data:
        nombre = (data.get('nombre') or '').strip()
        if not nombre:
            return Response({'error': 'El nombre del rubro es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        if len(nombre) > 100:
            return Response({'error': 'El nombre del rubro no puede superar los 100 caracteres.'}, status=status.HTTP_400_BAD_REQUEST)
        if Rubro.objects.filter(nombre__iexact=nombre).exclude(id=rubro.id).exists():
            return Response({'error': f"Ya existe otro rubro llamado '{nombre}'."}, status=status.HTTP_400_BAD_REQUEST)
        rubro.nombre = nombre

    if 'descripcion' in data:
        rubro.descripcion = (data.get('descripcion') or '').strip()[:255] or None

    if 'tipo' in data:
        tipo = (data.get('tipo') or '').strip().lower()
        if tipo not in VALID_RUBRO_TIPOS:
            return Response({'error': 'Tipo de rubro inválido (use taller, prestador o ambos).'}, status=status.HTTP_400_BAD_REQUEST)
        rubro.tipo = tipo

    if 'activo' in data:
        rubro.activo = bool(data['activo'])

    rubro.save()
    return Response(
        {'success': True, 'message': f"Rubro '{rubro.nombre}' actualizado.", 'rubro': _rubro_to_dict_with_counts(rubro)},
        status=status.HTTP_200_OK,
    )


# ---------------- TALLERES ----------------
@api_view(['GET', 'POST'])
def talleres_list_create(request):
    _ensure_rubros_schema()

    if request.method == 'GET':
        estado = request.query_params.get('estado')
        rubro_id = request.query_params.get('rubro_id')
        qs = Taller.objects.select_related('rubro').all()
        if estado:
            qs = qs.filter(estado=estado)
        if rubro_id:
            qs = qs.filter(rubro_id=rubro_id)
        return Response([t.to_dict() for t in qs.order_by('id')], status=status.HTTP_200_OK)

    data = request.data or {}
    nombre = (data.get('nombre') or '').strip()
    direccion = (data.get('direccion') or '').strip()
    telefono = (data.get('telefono') or '').strip()
    email = (data.get('email') or '').strip()
    cuit = (data.get('cuit') or '').strip() or None
    rubro_id_raw = data.get('rubro_id')
    especialidad = (data.get('especialidad') or '').strip()
    horario = (data.get('horario_atencion') or 'Lun a Vie 08:00 - 18:00').strip()
    estado = data.get('estado') or 'aprobado'

    if not all([nombre, direccion, telefono, email]):
        return Response(
            {'error': 'Faltan datos obligatorios del taller (nombre, dirección, teléfono, email).'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    rubro_obj, rubro_err = resolve_active_rubro(rubro_id_raw, 'taller')
    if rubro_err:
        return Response({'error': rubro_err}, status=status.HTTP_400_BAD_REQUEST)

    if not especialidad:
        return Response(
            {'error': 'La especialidad del taller es obligatoria.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    admin_data = data.get('admin_usuario') or {}
    admin_nombre = (admin_data.get('nombre_completo') or '').strip()
    admin_username = (admin_data.get('username') or '').strip()
    admin_email = (admin_data.get('email') or '').strip()
    admin_password = admin_data.get('password') or ''
    admin_telefono = (admin_data.get('telefono') or telefono).strip()

    if not all([admin_nombre, admin_username, admin_email, admin_password]):
        return Response(
            {'error': 'Faltan datos obligatorios del usuario administrador del taller.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if len(admin_password) < 6:
        return Response(
            {'error': 'La contraseña del administrador debe tener al menos 6 caracteres.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(username__iexact=admin_username).exists():
        return Response(
            {'error': f"El nombre de usuario '{admin_username}' ya está en uso."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if User.objects.filter(email__iexact=admin_email).exists():
        return Response(
            {'error': f"Ya existe una cuenta registrada con el email '{admin_email}'."},
            status=status.HTTP_400_BAD_REQUEST,
        )

    try:
        calif = float(data.get('calificacion_promedio') if data.get('calificacion_promedio') is not None else 4.8)
        total_calif = int(data.get('total_calificaciones') if data.get('total_calificaciones') is not None else 0)
        lat = float(data.get('latitud') if data.get('latitud') is not None else -34.6037)
        lng = float(data.get('longitud') if data.get('longitud') is not None else -58.3816)
    except (TypeError, ValueError):
        return Response(
            {'error': 'Coordenadas o calificación inválidas.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    if not (1.0 <= calif <= 5.0):
        return Response(
            {'error': 'La calificación promedio debe estar entre 1.0 y 5.0.'},
            status=status.HTTP_400_BAD_REQUEST,
        )
    if total_calif < 0:
        return Response(
            {'error': 'El total de reseñas no puede ser negativo.'},
            status=status.HTTP_400_BAD_REQUEST,
        )

    try:
        with transaction.atomic():
            nuevo_taller = Taller.objects.create(
                nombre=nombre,
                direccion=direccion,
                telefono=telefono,
                email=email,
                cuit=cuit,
                rubro=rubro_obj,
                especialidad=especialidad,
                estado=estado,
                horario_atencion=horario,
                calificacion_promedio=round(calif, 1),
                total_calificaciones=total_calif,
                latitud=lat,
                longitud=lng,
            )

            nuevo_admin = User(
                username=admin_username,
                nombre_completo=admin_nombre,
                email=admin_email,
                telefono=admin_telefono,
                rol='admin_taller',
                taller_id=nuevo_taller.id,
                proveedor_id=None,
                suscripcion=get_default_plan_for_rol('admin_taller'),
                fecha_creacion=datetime.utcnow(),
            )
            nuevo_admin.set_password(admin_password)
            nuevo_admin.save()

        return Response(
            {
                'success': True,
                'message': f"Taller '{nuevo_taller.nombre}' y administrador '{nuevo_admin.username}' creados exitosamente.",
                'taller': nuevo_taller.to_dict(),
            },
            status=status.HTTP_201_CREATED,
        )
    except Exception:
        return Response(
            {'error': 'No se pudo crear el taller en la base de datos.'},
            status=status.HTTP_500_INTERNAL_SERVER_ERROR,
        )


@api_view(['PUT'])
def taller_update(request, t_id):
    _ensure_rubros_schema()
    t = Taller.objects.select_related('rubro').filter(id=t_id).first()
    if not t:
        return Response({'error': 'Taller no encontrado'}, status=status.HTTP_404_NOT_FOUND)

    data = request.data or {}
    if 'estado' in data:
        t.estado = data['estado']
    if 'nombre' in data:
        nombre = (data.get('nombre') or '').strip()
        if not nombre:
            return Response({'error': 'El nombre del taller es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        t.nombre = nombre
    if 'direccion' in data:
        direccion = (data.get('direccion') or '').strip()
        if not direccion:
            return Response({'error': 'La dirección del taller es obligatoria.'}, status=status.HTTP_400_BAD_REQUEST)
        t.direccion = direccion
    if 'telefono' in data:
        telefono = (data.get('telefono') or '').strip()
        if not telefono:
            return Response({'error': 'El teléfono del taller es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        t.telefono = telefono
    if 'email' in data:
        email = (data.get('email') or '').strip()
        if not email:
            return Response({'error': 'El email del taller es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        t.email = email
    if 'cuit' in data:
        t.cuit = (data.get('cuit') or '').strip() or None
    if 'rubro_id' in data:
        rubro_id_raw = data.get('rubro_id')
        if rubro_id_raw in (None, ''):
            return Response({'error': 'El rubro del taller es obligatorio.'}, status=status.HTTP_400_BAD_REQUEST)
        try:
            rubro_id_int = int(rubro_id_raw)
        except (TypeError, ValueError):
            return Response({'error': 'El rubro seleccionado es inválido.'}, status=status.HTTP_400_BAD_REQUEST)
        if rubro_id_int != t.rubro_id:
            rubro_obj, rubro_err = resolve_active_rubro(rubro_id_int, 'taller')
            if rubro_err:
                return Response({'error': rubro_err}, status=status.HTTP_400_BAD_REQUEST)
            t.rubro = rubro_obj
    if 'especialidad' in data:
        especialidad = (data.get('especialidad') or '').strip()
        if not especialidad:
            return Response({'error': 'La especialidad del taller es obligatoria.'}, status=status.HTTP_400_BAD_REQUEST)
        t.especialidad = especialidad
    if 'horario_atencion' in data:
        t.horario_atencion = (data.get('horario_atencion') or 'Lun a Vie 08:00 - 18:00').strip()
    if 'latitud' in data and data['latitud'] is not None:
        try:
            t.latitud = float(data['latitud'])
        except (TypeError, ValueError):
            return Response({'error': 'Latitud inválida.'}, status=status.HTTP_400_BAD_REQUEST)
    if 'longitud' in data and data['longitud'] is not None:
        try:
            t.longitud = float(data['longitud'])
        except (TypeError, ValueError):
            return Response({'error': 'Longitud inválida.'}, status=status.HTTP_400_BAD_REQUEST)
    if 'calificacion_promedio' in data and data['calificacion_promedio'] is not None:
        try:
            calif = float(data['calificacion_promedio'])
        except (TypeError, ValueError):
            return Response({'error': 'Calificación inválida.'}, status=status.HTTP_400_BAD_REQUEST)
        if not (1.0 <= calif <= 5.0):
            return Response(
                {'error': 'La calificación promedio debe estar entre 1.0 y 5.0.'},
                status=status.HTTP_400_BAD_REQUEST,
            )
        t.calificacion_promedio = round(calif, 1)
    if 'total_calificaciones' in data and data['total_calificaciones'] is not None:
        try:
            total_c = int(data['total_calificaciones'])
        except (TypeError, ValueError):
            return Response({'error': 'Total de reseñas inválido.'}, status=status.HTTP_400_BAD_REQUEST)
        if total_c < 0:
            return Response(
                {'error': 'El total de reseñas no puede ser negativo.'},
                status=status.HTTP_400_BAD_REQUEST,
            )
        t.total_calificaciones = total_c

    admin_data = data.get('admin_usuario')
    if isinstance(admin_data, dict):
        admin_actual = User.objects.filter(taller_id=t.id, rol='admin_taller').first()
        admin_nombre = (admin_data.get('nombre_completo') or '').strip()
        admin_username = (admin_data.get('username') or '').strip()
        admin_email = (admin_data.get('email') or '').strip()
        admin_password = admin_data.get('password') or ''
        admin_telefono = (admin_data.get('telefono') or t.telefono).strip()

        if admin_actual:
            if not all([admin_nombre, admin_username, admin_email]):
                return Response(
                    {'error': 'Nombre, usuario y email del administrador son obligatorios.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(username__iexact=admin_username).exclude(id=admin_actual.id).exists():
                return Response(
                    {'error': f"El nombre de usuario '{admin_username}' ya está en uso."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(email__iexact=admin_email).exclude(id=admin_actual.id).exists():
                return Response(
                    {'error': f"Ya existe una cuenta registrada con el email '{admin_email}'."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if admin_password and len(admin_password) < 6:
                return Response(
                    {'error': 'La nueva contraseña del administrador debe tener al menos 6 caracteres.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )

            admin_actual.nombre_completo = admin_nombre
            admin_actual.username = admin_username
            admin_actual.email = admin_email
            admin_actual.telefono = admin_telefono
            if admin_password:
                admin_actual.set_password(admin_password)
            admin_actual.save()
        elif any([admin_nombre, admin_username, admin_email, admin_password]):
            if not all([admin_nombre, admin_username, admin_email, admin_password]):
                return Response(
                    {'error': 'Completá todos los datos del administrador para vincularlo.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if len(admin_password) < 6:
                return Response(
                    {'error': 'La contraseña del administrador debe tener al menos 6 caracteres.'},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(username__iexact=admin_username).exists():
                return Response(
                    {'error': f"El nombre de usuario '{admin_username}' ya está en uso."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if User.objects.filter(email__iexact=admin_email).exists():
                return Response(
                    {'error': f"Ya existe una cuenta registrada con el email '{admin_email}'."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            nuevo_admin = User(
                username=admin_username,
                nombre_completo=admin_nombre,
                email=admin_email,
                telefono=admin_telefono,
                rol='admin_taller',
                taller_id=t.id,
                proveedor_id=None,
                suscripcion=get_default_plan_for_rol('admin_taller'),
                fecha_creacion=datetime.utcnow(),
            )
            nuevo_admin.set_password(admin_password)
            nuevo_admin.save()

    t.save()
    return Response(
        {
            'success': True,
            'message': f"Taller '{t.nombre}' actualizado exitosamente.",
            'taller': t.to_dict(),
        },
        status=status.HTTP_200_OK,
    )


# ---------------- CALIFICACIONES ----------------
@api_view(['GET', 'POST'])
def calificaciones_list_create(request):
    if request.method == 'GET':
        taller_id = request.query_params.get('taller_id')
        tipo = request.query_params.get('tipo')
        qs = Calificacion.objects.select_related('usuario', 'taller', 'proveedor').all()
        if taller_id:
            qs = qs.filter(taller_id=taller_id)
        if tipo:
            qs = qs.filter(tipo_entidad=tipo)
        return Response([c.to_dict() for c in qs.order_by('-id')], status=status.HTTP_200_OK)

    data = request.data or {}
    c = Calificacion.objects.create(
        usuario_id=data.get('usuario_id') or 1,
        taller_id=data.get('taller_id'),
        proveedor_id=data.get('proveedor_id'),
        tipo_entidad=data.get('tipo_entidad') or 'taller',
        puntuacion=int(data.get('puntuacion') or 5),
        comentario=data.get('comentario') or '',
        fecha=datetime.utcnow(),
        moderado=True,
        reportado=False,
    )
    return Response(c.to_dict(), status=status.HTTP_201_CREATED)


@api_view(['PUT'])
def calificacion_moderar(request, c_id):
    c = Calificacion.objects.select_related('usuario', 'taller', 'proveedor').filter(id=c_id).first()
    if not c:
        return Response({'error': 'Calificación no encontrada'}, status=status.HTTP_404_NOT_FOUND)

    data = request.data or {}
    if 'moderado' in data:
        c.moderado = bool(data['moderado'])
    if 'reportado' in data:
        c.reportado = bool(data['reportado'])
    c.save()
    return Response(c.to_dict(), status=status.HTTP_200_OK)


# ---------------- DASHBOARD STATS ----------------
@api_view(['GET'])
def dashboard_stats(request):
    return Response(
        {
            'total_vehiculos': Vehiculo.objects.count(),
            'total_talleres': Taller.objects.count(),
            'talleres_pendientes': Taller.objects.filter(estado='pendiente').count(),
            'total_ordenes': OrdenTrabajo.objects.count(),
            'ordenes_activas': OrdenTrabajo.objects.exclude(estado__in=['Finalizado', 'Entregado']).count(),
            'total_asistencias': SolicitudAsistencia.objects.count(),
            'asistencias_activas': SolicitudAsistencia.objects.filter(
                estado__in=['solicitada', 'asignada', 'en_camino']
            ).count(),
            'total_usuarios': User.objects.count(),
            'total_repuestos': InventarioRepuesto.objects.count(),
            'repuestos_bajo_stock': InventarioRepuesto.objects.filter(
                stock_actual__lte=F('stock_minimo')
            ).count(),
        },
        status=status.HTTP_200_OK,
    )
