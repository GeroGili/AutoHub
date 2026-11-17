import os
import math
from datetime import datetime
from flask import Flask, request, jsonify
from flask_cors import CORS
from sqlalchemy import inspect, text
from sqlalchemy.pool import NullPool
from models import (
    db, User, Taller, ProveedorAsistencia, Vehiculo,
    Mantenimiento, NotificacionMantenimiento, Presupuesto, OrdenTrabajo,
    InventarioRepuesto, SolicitudAsistencia, Calificacion
)
from seed_data import populate_database

def _migrar_columnas_seguimiento():
    """db.create_all() no agrega columnas a tablas existentes: las agregamos si faltan
    (compatible con SQLite y Postgres) para no tener que recrear la base."""
    columnas_nuevas = {
        'movil_origen_latitud': 'FLOAT',
        'movil_origen_longitud': 'FLOAT',
        'fecha_en_camino': 'TIMESTAMP',
    }
    existentes = {c['name'] for c in inspect(db.engine).get_columns('solicitudes_asistencia')}
    with db.engine.begin() as conn:
        for nombre, tipo in columnas_nuevas.items():
            if nombre not in existentes:
                conn.execute(text(f'ALTER TABLE solicitudes_asistencia ADD COLUMN {nombre} {tipo}'))

def create_app():
    app = Flask(__name__)
    CORS(app)

    cloud_db_url = os.environ.get('DATABASE_URL')
    if cloud_db_url:
        if cloud_db_url.startswith('postgres://'):
            cloud_db_url = cloud_db_url.replace('postgres://', 'postgresql://', 1)
        app.config['SQLALCHEMY_DATABASE_URI'] = cloud_db_url
        app.config['SQLALCHEMY_ENGINE_OPTIONS'] = {
            'poolclass': NullPool
        }
    else:
        db_path = os.path.join(os.path.abspath(os.path.dirname(__file__)), 'autohub.db')
        app.config['SQLALCHEMY_DATABASE_URI'] = f'sqlite:///{db_path}'
    app.config['SQLALCHEMY_TRACK_MODIFICATIONS'] = False
    db.init_app(app)

    @app.teardown_appcontext
    def shutdown_session(exception=None):
        db.session.remove()

    # La base de datos se administra desde Supabase.
    # No modificar las tablas automáticamente al iniciar.

    # ------------------ AUTENTICACIÓN (LOGIN & REGISTRO) ------------------
    @app.route('/api/auth/login', methods=['POST'])
    def auth_login():
        try:
            data = request.json or {}
            email = (data.get('email') or '').strip().lower()
            password = data.get('password', '')

            if not email or not password:
                return jsonify({'error': 'Debe ingresar email y contraseña'}), 400

            user = User.query.filter(db.func.lower(User.email) == email).first()

            if not user or not user.check_password(password):
                return jsonify({'error': 'Credenciales inválidas. Verifique email y contraseña.'}), 401

            # Return user details and simulated auth token
            return jsonify({
                'success': True,
                'message': f'Bienvenido {user.nombre_completo}',
                'token': f'autohub_token_{user.id}_{int(datetime.utcnow().timestamp())}',
                'user': user.to_dict()
            })
        except Exception as e:
            db.session.rollback()
            return jsonify({'error': f'Error en el servidor al iniciar sesión: {str(e)}'}), 500

    # ── GOOGLE OAUTH ─────────────────────────────────────────────────────────────
    # ESTADO: PENDIENTE DE ACTIVACIÓN
    # Para activar:
    #   1. Crear proyecto en https://console.cloud.google.com
    #   2. Habilitar "Google Identity" / OAuth 2.0
    #   3. pip install google-auth
    #   4. Reemplazar GOOGLE_CLIENT_ID con el ID real
    #   5. Cambiar GOOGLE_AUTH_ENABLED = True (línea de abajo)
    # ─────────────────────────────────────────────────────────────────────────────
    GOOGLE_AUTH_ENABLED = False
    GOOGLE_CLIENT_ID = "TU_CLIENT_ID_AQUI.apps.googleusercontent.com"

    @app.route('/api/auth/google', methods=['POST'])
    def auth_google():
        if not GOOGLE_AUTH_ENABLED:
            return jsonify({
                'error': 'Google OAuth no está configurado aún en este servidor.',
                'pending': True
            }), 503

        # ── Descomentar cuando GOOGLE_AUTH_ENABLED = True ──────────────────────
        # from google.oauth2 import id_token
        # from google.auth.transport import requests as g_requests
        # data = request.json or {}
        # google_token = data.get('credential')
        # try:
        #     id_info = id_token.verify_oauth2_token(
        #         google_token, g_requests.Request(), GOOGLE_CLIENT_ID
        #     )
        # except ValueError:
        #     return jsonify({'error': 'Token de Google inválido'}), 401
        # email = id_info['email']
        # nombre = id_info.get('name', email.split('@')[0])
        # avatar = id_info.get('picture', None)
        # google_sub = id_info['sub']
        # user = User.query.filter_by(email=email).first()
        # if not user:
        #     base = email.split('@')[0].replace('.', '_')
        #     username = base
        #     i = 1
        #     while User.query.filter_by(username=username).first():
        #         username = f"{base}_{i}"; i += 1
        #     user = User(username=username, nombre_completo=nombre, email=email,
        #                 telefono='', rol='propietario', avatar=avatar)
        #     user.set_password(google_sub)
        #     db.session.add(user); db.session.commit()
        # return jsonify({'success': True, 'message': f'Bienvenido {user.nombre_completo}',
        #     'token': f'autohub_token_{user.id}_{int(datetime.utcnow().timestamp())}',
        #     'user': user.to_dict()})

    @app.route('/api/auth/cambiar-password', methods=['POST'])
    def auth_cambiar_password():
        data = request.json or {}
        email = (data.get('email') or '').strip().lower()
        password_actual = data.get('password_actual') or ''
        password_nueva = data.get('password_nueva') or ''

        if not email or not password_actual or not password_nueva:
            return jsonify({'error': 'Completá el email, la contraseña actual y la nueva contraseña.'}), 400

        user = User.query.filter(db.func.lower(User.email) == email).first()
        # Mismo mensaje si el email no existe o la clave es incorrecta: no revelamos qué emails están registrados
        if not user or not user.check_password(password_actual):
            return jsonify({'error': 'Email o contraseña actual incorrectos.'}), 401

        if len(password_nueva) < 8:
            return jsonify({'error': 'La nueva contraseña debe tener al menos 8 caracteres.'}), 400
        if password_nueva == password_actual:
            return jsonify({'error': 'La nueva contraseña debe ser distinta de la actual.'}), 400

        user.set_password(password_nueva)
        db.session.commit()
        return jsonify({'success': True, 'message': 'Contraseña actualizada correctamente.'})

    @app.route('/api/auth/register', methods=['POST'])
    def auth_register():
        data = request.json or {}
        username = data.get('username', '').strip()
        email = data.get('email', '').strip()
        password = data.get('password', '')
        nombre = data.get('nombre_completo', '').strip()
        rol = data.get('rol', 'propietario')
        telefono = data.get('telefono', '')

        if not username or not email or not password or not nombre:
            return jsonify({'error': 'Todos los campos obligatorios deben completarse'}), 400

        if rol == 'admin_taller':
            return jsonify({'error': 'El alta de talleres mecánicos y sus administradores la realiza exclusivamente el Super Administrador.'}), 403
        if rol == 'mecanico':
            return jsonify({'error': 'El alta de mecánicos la realiza exclusivamente el Administrador de cada Taller.'}), 403

        if User.query.filter_by(username=username).first():
            return jsonify({'error': f'El nombre de usuario "{username}" ya está registrado'}), 400

        if User.query.filter_by(email=email).first():
            return jsonify({'error': f'El email "{email}" ya está registrado'}), 400

        nuevo_user = User(
            username=username,
            nombre_completo=nombre,
            email=email,
            telefono=telefono,
            rol=rol,
            avatar=None,
            fecha_creacion=datetime.utcnow()
        )
        nuevo_user.set_password(password)

        db.session.add(nuevo_user)
        db.session.commit()

        return jsonify({
            'success': True,
            'message': 'Usuario registrado exitosamente',
            'token': f'autohub_token_{nuevo_user.id}_{int(datetime.utcnow().timestamp())}',
            'user': nuevo_user.to_dict()
        }), 201

    @app.route('/api/auth/me', methods=['GET'])
    def auth_me():
        user_id = request.args.get('user_id', type=int)
        if user_id:
            user = User.query.get(user_id)
            if user:
                return jsonify(user.to_dict())
        # Fallback to first user
        u = User.query.first()
        return jsonify(u.to_dict() if u else {})

    # ------------------ USERS / ROLES ------------------
    @app.route('/api/users', methods=['GET'])
    def get_users():
        rol = request.args.get('rol')
        taller_id = request.args.get('taller_id', type=int)
        query = User.query
        if rol:
            query = query.filter_by(rol=rol)
        if taller_id:
            query = query.filter_by(taller_id=taller_id)
        users = query.all()
        return jsonify([u.to_dict() for u in users])

    @app.route('/api/mecanicos', methods=['POST'])
    def add_mecanico():
        data = request.json or {}
        admin_user_id = data.get('admin_user_id')
        admin_user = db.session.get(User, int(admin_user_id)) if admin_user_id else None

        if not admin_user or admin_user.rol != 'admin_taller':
            return jsonify({'error': 'Acceso denegado: Solo el Administrador de un Taller puede crear mecánicos para su propio taller.'}), 403

        taller_id = admin_user.taller_id or 1

        username = (data.get('username') or '').strip()
        nombre_completo = (data.get('nombre_completo') or '').strip()
        email = (data.get('email') or '').strip().lower()
        telefono = (data.get('telefono') or '').strip()
        password = data.get('password') or ''

        if not username or not nombre_completo or not email or not password:
            return jsonify({'error': 'Nombre completo, usuario, email y contraseña son obligatorios.'}), 400

        if User.query.filter(db.func.lower(User.username) == username.lower()).first():
            return jsonify({'error': f'El nombre de usuario "{username}" ya está registrado.'}), 400

        if User.query.filter(db.func.lower(User.email) == email).first():
            return jsonify({'error': f'El email "{email}" ya está registrado.'}), 400

        nuevo_mecanico = User(
            username=username,
            nombre_completo=nombre_completo,
            email=email,
            telefono=telefono,
            rol='mecanico',
            taller_id=taller_id,
            proveedor_id=None,
            avatar=None,
            fecha_creacion=datetime.utcnow()
        )
        nuevo_mecanico.set_password(password)
        db.session.add(nuevo_mecanico)
        db.session.commit()

        return jsonify(nuevo_mecanico.to_dict()), 201

    @app.route('/api/users/<int:user_id>', methods=['GET'])
    def get_user(user_id):
        user = User.query.get_or_404(user_id)
        return jsonify(user.to_dict())

    # ------------------ VEHICULOS (Propietario / Admin Taller) ------------------
    @app.route('/api/vehiculos', methods=['GET'])
    def get_vehiculos():
        propietario_id = request.args.get('propietario_id', type=int)
        query = Vehiculo.query
        if propietario_id:
            query = query.filter_by(propietario_id=propietario_id)
        vehiculos = query.all()
        return jsonify([v.to_dict() for v in vehiculos])

    @app.route('/api/vehiculos', methods=['POST'])
    def add_vehiculo():
        data = request.json or {}
        propietario_id = data.get('propietario_id')
        if not propietario_id:
            return jsonify({'error': 'propietario_id es obligatorio'}), 400

        user = User.query.get(propietario_id)
        if not user or user.rol != 'propietario':
            rol_actual = user.rol if user else "desconocido"
            return jsonify({
                'error': f'Acceso denegado: Los usuarios con rol "{rol_actual}" (admin de taller, mecánico, proveedor o super admin) NO pueden registrar vehículos a su nombre. Esta función es exclusiva para Propietarios.'
            }), 403

        if not data.get('patente') or not data.get('marca') or not data.get('modelo'):
            return jsonify({'error': 'Patente, marca y modelo son obligatorios'}), 400

        # Check unique patente
        patente_norm = data['patente'].strip().upper()
        if Vehiculo.query.filter_by(patente=patente_norm).first():
            return jsonify({'error': f'La patente {patente_norm} ya está registrada'}), 400

        nuevo_v = Vehiculo(
            propietario_id=user.id,
            patente=patente_norm,
            marca=data.get('marca'),
            modelo=data.get('modelo'),
            anio=int(data.get('anio', datetime.now().year)),
            kilometraje=int(data.get('kilometraje', 0)),
            combustible=data.get('combustible', 'Nafta'),
            poliza_seguro=data.get('poliza_seguro', 'Sin especificar'),
            color=data.get('color', 'Gris'),
            nro_chasis=data.get('nro_chasis', '')
        )
        db.session.add(nuevo_v)
        db.session.commit()
        return jsonify(nuevo_v.to_dict()), 201

    @app.route('/api/vehiculos/<int:v_id>', methods=['GET'])
    def get_vehiculo_detail(v_id):
        v = Vehiculo.query.get_or_404(v_id)
        return jsonify(v.to_dict())

    @app.route('/api/vehiculos/<int:v_id>', methods=['PUT'])
    def update_vehiculo(v_id):
        v = Vehiculo.query.get_or_404(v_id)
        data = request.json or {}
        if 'kilometraje' in data:
            v.kilometraje = int(data['kilometraje'])
        if 'poliza_seguro' in data:
            v.poliza_seguro = data['poliza_seguro']
        if 'combustible' in data:
            v.combustible = data['combustible']
        if 'color' in data:
            v.color = data['color']
        db.session.commit()
        return jsonify(v.to_dict())

    @app.route('/api/vehiculos/<int:v_id>', methods=['DELETE'])
    def delete_vehiculo(v_id):
        v = Vehiculo.query.get_or_404(v_id)
        db.session.delete(v)
        db.session.commit()
        return jsonify({'message': 'Vehículo eliminado con éxito'})

    # ------------------ HISTORIAL VEHICULAR CONSOLIDADO ------------------
    @app.route('/api/historial/<int:v_id>', methods=['GET'])
    def get_historial_vehicular(v_id):
        v = Vehiculo.query.get_or_404(v_id)
        mantenimientos = Mantenimiento.query.filter_by(vehiculo_id=v_id).all()
        ordenes = OrdenTrabajo.query.filter_by(vehiculo_id=v_id).all()
        asistencias = SolicitudAsistencia.query.filter_by(vehiculo_id=v_id).all()

        timeline = []
        for m in mantenimientos:
            taller_obj = db.session.get(Taller, m.taller_id) if m.taller_id else None
            mec_m = User.query.filter_by(taller_id=m.taller_id, rol='mecanico').first() if m.taller_id else None
            timeline.append({
                'id': f'm_{m.id}',
                'tipo': 'Mantenimiento Preventivo',
                'titulo': m.tipo_servicio,
                'descripcion': m.descripcion,
                'fecha': m.fecha,
                'kilometraje': m.kilometraje,
                'costo': m.costo,
                'entidad': taller_obj.nombre if taller_obj else m.taller_nombre,
                'estado': 'Completado',
                'icono': 'wrench',
                'mecanico_nombre': mec_m.nombre_completo if mec_m else 'Técnico de Service Oficial',
                'detalles': {
                    'codigo_referencia': f'SRV-2026-{m.id:04d}',
                    'tipo_intervencion': m.tipo_servicio,
                    'mecanico_nombre': mec_m.nombre_completo if mec_m else 'Técnico de Service Oficial',
                    'mecanico_username': mec_m.username if mec_m else None,
                    'mecanico_email': mec_m.email if mec_m else None,
                    'mecanico_telefono': mec_m.telefono if mec_m else None,
                    'taller_nombre': taller_obj.nombre if taller_obj else m.taller_nombre,
                    'taller_direccion': taller_obj.direccion if taller_obj else None,
                    'taller_telefono': taller_obj.telefono if taller_obj else None,
                    'taller_cuit': taller_obj.cuit if taller_obj else None,
                    'problema_reportado': f'Mantenimiento preventivo programado: {m.tipo_servicio}',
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
                    'fecha_finalizacion': m.fecha
                }
            })

        for o in ordenes:
            mec_o = o.mecanico
            if not mec_o and o.taller_id:
                mec_o = User.query.filter_by(taller_id=o.taller_id, rol='mecanico').first()
            fecha_ing_str = (
                o.fecha_ingreso.strftime('%Y-%m-%d')
                if hasattr(o.fecha_ingreso, 'strftime')
                else str(o.fecha_ingreso or 'N/A')
            )
            fecha_fin_str = (
                o.fecha_finalizacion.strftime('%Y-%m-%d %H:%M')
                if hasattr(o.fecha_finalizacion, 'strftime')
                else (str(o.fecha_finalizacion) if o.fecha_finalizacion else None)
            )
            timeline.append({
                'id': f'o_{o.id}',
                'tipo': 'Orden de Taller',
                'titulo': f'Orden {o.numero_orden}',
                'descripcion': f'Diagnóstico: {o.diagnostico or o.descripcion_problema}',
                'fecha': fecha_ing_str,
                'kilometraje': None,
                'costo': o.costo_total,
                'entidad': o.taller.nombre if o.taller else 'Taller',
                'estado': o.estado,
                'repuestos': o.repuestos_usados,
                'icono': 'tool',
                'mecanico_nombre': mec_o.nombre_completo if mec_o else 'Sin asignar',
                'detalles': {
                    'codigo_referencia': o.numero_orden,
                    'tipo_intervencion': 'Orden de Trabajo en Taller',
                    'mecanico_nombre': mec_o.nombre_completo if mec_o else 'Sin asignar',
                    'mecanico_username': mec_o.username if mec_o else None,
                    'mecanico_email': mec_o.email if mec_o else None,
                    'mecanico_telefono': mec_o.telefono if mec_o else None,
                    'taller_nombre': o.taller.nombre if o.taller else 'Taller',
                    'taller_direccion': o.taller.direccion if o.taller else None,
                    'taller_telefono': o.taller.telefono if o.taller else None,
                    'taller_cuit': o.taller.cuit if o.taller else None,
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
                    'fecha_finalizacion': fecha_fin_str
                }
            })

        for a in asistencias:
            timeline.append({
                'id': f'a_{a.id}',
                'tipo': 'Asistencia SOS',
                'titulo': f'Emergencia: {a.tipo_asistencia}',
                'descripcion': f'Ubicación: {a.direccion_incidente}. Detalle: {a.descripcion or "Auxilio solicitado"}',
                'fecha': a.fecha_solicitud.strftime('%Y-%m-%d') if a.fecha_solicitud else 'N/A',
                'kilometraje': None,
                'costo': 0.0,
                'entidad': a.proveedor.nombre if a.proveedor else 'Proveedor Asistencia',
                'estado': a.estado.capitalize(),
                'icono': 'alert-circle'
            })

        # Sort timeline by date descending
        timeline.sort(key=lambda x: str(x.get('fecha', '')), reverse=True)

        # Check proximity alert for next service
        alertas = []
        for m in mantenimientos:
            if m.proximo_kilometraje and v.kilometraje:
                diferencia_km = m.proximo_kilometraje - v.kilometraje
                if diferencia_km <= 1500:
                    alertas.append({
                        'tipo': 'alerta_service',
                        'mensaje': f'Próximo service recomendado ({m.tipo_servicio}) en {max(0, diferencia_km)} km (A los {m.proximo_kilometraje:,} km).',
                        'urgente': diferencia_km <= 500
                    })

        return jsonify({
            'vehiculo': v.to_dict(),
            'timeline': timeline,
            'alertas': alertas,
            'resumen': {
                'total_servicios': len(mantenimientos),
                'total_reparaciones': len(ordenes),
                'total_asistencias': len(asistencias),
                'gasto_total_acumulado': sum(m.costo for m in mantenimientos) + sum(o.costo_total for o in ordenes)
            }
        })

    # ------------------ REGISTRAR MANTENIMIENTO ------------------
    @app.route('/api/mantenimientos', methods=['GET'])
    def get_mantenimientos():
        v_id = request.args.get('vehiculo_id', type=int)
        query = Mantenimiento.query
        if v_id:
            query = query.filter_by(vehiculo_id=v_id)
        mants = query.order_by(Mantenimiento.id.desc()).all()
        return jsonify([m.to_dict() for m in mants])

    @app.route('/api/mantenimientos', methods=['POST'])
    def add_mantenimiento():
        data = request.json or {}
        v_id = data.get('vehiculo_id')
        if not v_id:
            return jsonify({'error': 'vehiculo_id es requerido'}), 400

        v = Vehiculo.query.get(v_id)
        if not v:
            return jsonify({'error': 'Vehículo no encontrado'}), 404

        km = int(data.get('kilometraje', v.kilometraje))
        # Update vehicle mileage if this maintenance was done at higher mileage
        if km > v.kilometraje:
            v.kilometraje = km

        nuevo_m = Mantenimiento(
            vehiculo_id=v_id,
            usuario_id=data.get('usuario_id', v.propietario_id),
            taller_id=data.get('taller_id'),
            taller_nombre=data.get('taller_nombre', 'Taller Particular'),
            tipo_servicio=data.get('tipo_servicio', 'Service General'),
            descripcion=data.get('descripcion', ''),
            fecha=data.get('fecha', datetime.now().strftime('%Y-%m-%d')),
            kilometraje=km,
            proximo_kilometraje=int(data.get('proximo_kilometraje', km + 10000)),
            costo=float(data.get('costo', 0.0))
        )
        db.session.add(nuevo_m)
        db.session.commit()
        return jsonify(nuevo_m.to_dict()), 201

     # ------------------ NOTIFICACIONES DE MANTENIMIENTO ------------------
    @app.route('/api/notificaciones-mantenimiento', methods=['GET'])
    def get_notificaciones_mantenimiento():
        usuario_id = request.args.get('usuario_id', type=int)
        if not usuario_id:
            return jsonify({'error': 'usuario_id es obligatorio'}), 400
        vehiculos = Vehiculo.query.filter_by(propietario_id=usuario_id).all()
        notificaciones = []
        for v in vehiculos:
            mantenimientos = Mantenimiento.query.filter_by(vehiculo_id=v.id).order_by(Mantenimiento.fecha.desc(), Mantenimiento.id.desc()).all()
            ultimos_por_tipo = {}
            for m in mantenimientos:
                if m.tipo_servicio not in ultimos_por_tipo:
                    ultimos_por_tipo[m.tipo_servicio] = m
            pendientes = []
            for m in ultimos_por_tipo.values():
                if m.proximo_kilometraje is None:
                    continue
                diferencia = m.proximo_kilometraje - (v.kilometraje or 0)
                if diferencia > 3000:
                    continue
                confirmado = NotificacionMantenimiento.query.filter_by(usuario_id=usuario_id, vehiculo_id=v.id, mantenimiento_id=m.id).first()
                if confirmado:
                    continue
                pendientes.append({
                    'mantenimiento_id': m.id,
                    'tipo_servicio': m.tipo_servicio,
                    'proximo_kilometraje': m.proximo_kilometraje,
                    'kilometros_restantes': diferencia,
                    'estado': 'vencido' if diferencia <= 0 else 'urgente' if diferencia <= 500 else 'proximo'
                })
            if pendientes:
                notificaciones.append({
                    'vehiculo_id': v.id,
                    'vehiculo': f'{v.marca} {v.modelo}',
                    'patente': v.patente,
                    'kilometraje_actual': v.kilometraje,
                    'mantenimientos': pendientes
                })
        return jsonify(notificaciones)

    @app.route('/api/notificaciones-mantenimiento/realizado', methods=['POST'])
    def confirmar_notificaciones_mantenimiento():
        data = request.json or {}
        usuario_id = data.get('usuario_id')
        vehiculo_id = data.get('vehiculo_id')
        ids = data.get('mantenimiento_ids')
        if not isinstance(usuario_id, int) or not isinstance(vehiculo_id, int) or not isinstance(ids, list) or not ids:
            return jsonify({'error': 'Datos de confirmación inválidos'}), 400
        vehiculo = Vehiculo.query.filter_by(id=vehiculo_id, propietario_id=usuario_id).first()
        if not vehiculo:
            return jsonify({'error': 'Vehículo no encontrado para ese propietario'}), 404
        if any(type(mid) is not int for mid in ids):
            return jsonify({'error': 'Los IDs de mantenimiento deben ser enteros'}), 400
        ids = list(set(ids))
        mantenimientos = Mantenimiento.query.filter(Mantenimiento.id.in_(ids), Mantenimiento.vehiculo_id == vehiculo_id).all()
        if len(mantenimientos) != len(ids):
            return jsonify({'error': 'Uno o más mantenimientos no pertenecen al vehículo'}), 400
        for m in mantenimientos:
            existe = NotificacionMantenimiento.query.filter_by(usuario_id=usuario_id, vehiculo_id=vehiculo_id, mantenimiento_id=m.id).first()
            if not existe:
                db.session.add(NotificacionMantenimiento(usuario_id=usuario_id, vehiculo_id=vehiculo_id, mantenimiento_id=m.id))
        db.session.commit()
        return jsonify({'success': True, 'message': 'Notificaciones marcadas como realizadas'})


    

    # ------------------ SOLICITAR / GESTIONAR PRESUPUESTOS ------------------
    @app.route('/api/presupuestos', methods=['GET'])
    def get_presupuestos():
        taller_id = request.args.get('taller_id', type=int)
        propietario_id = request.args.get('propietario_id', type=int)
        query = Presupuesto.query
        if taller_id:
            query = query.filter_by(taller_id=taller_id)
        if propietario_id:
            query = query.filter_by(propietario_id=propietario_id)
        presupuestos = query.order_by(Presupuesto.id.desc()).all()
        return jsonify([p.to_dict() for p in presupuestos])

    @app.route('/api/presupuestos', methods=['POST'])
    def add_presupuesto():
        data = request.json or {}
        v_id = data.get('vehiculo_id')
        taller_id = data.get('taller_id')
        propietario_id = data.get('propietario_id')

        if not v_id or not taller_id or not propietario_id:
            return jsonify({'error': 'vehiculo_id, taller_id y propietario_id son requeridos'}), 400

        user = User.query.get(propietario_id)
        if not user or user.rol != 'propietario':
            rol_actual = user.rol if user else "desconocido"
            return jsonify({
                'error': f'Acceso denegado: El usuario tiene rol "{rol_actual}". El administrador de taller, mecánico, proveedor de auxilio y super admin NO pueden pedir presupuestos. Esta función es exclusiva para clientes Propietarios.'
            }), 403

        v = Vehiculo.query.get(v_id)
        if not v:
            return jsonify({'error': 'Vehículo no encontrado'}), 404
        if v.propietario_id != user.id:
            return jsonify({'error': 'Solo puedes solicitar cotizaciones para tus propios vehículos registrados.'}), 403

        nuevo_p = Presupuesto(
            vehiculo_id=v_id,
            propietario_id=user.id,
            taller_id=taller_id,
            descripcion_problema=data.get('descripcion_problema', 'Consulta general'),
            monto_estimado=0.0,
            estado="pendiente",
            fecha_solicitud=datetime.utcnow()
        )
        db.session.add(nuevo_p)
        db.session.commit()
        return jsonify(nuevo_p.to_dict()), 201

    @app.route('/api/presupuestos/<int:p_id>', methods=['PUT'])
    def update_presupuesto(p_id):
        p = Presupuesto.query.get_or_404(p_id)
        data = request.json or {}
        if 'monto_estimado' in data:
            p.monto_estimado = float(data['monto_estimado'])
        if 'detalle_items' in data:
            p.detalle_items = data['detalle_items']
        if 'estado' in data:
            p.estado = data['estado'] # 'cotizado', 'aceptado', 'rechazado'
        p.fecha_respuesta = datetime.utcnow()
        db.session.commit()
        return jsonify(p.to_dict())

    # ------------------ ORDENES DE TRABAJO (Mecanico / Admin Taller) ------------------
    @app.route('/api/ordenes', methods=['GET'])
    def get_ordenes():
        taller_id = request.args.get('taller_id', type=int)
        mecanico_id = request.args.get('mecanico_id', type=int)
        query = OrdenTrabajo.query
        if taller_id:
            query = query.filter_by(taller_id=taller_id)
        if mecanico_id:
            query = query.filter_by(mecanico_id=mecanico_id)
        ordenes = query.order_by(OrdenTrabajo.id.desc()).all()
        return jsonify([o.to_dict() for o in ordenes])

    @app.route('/api/ordenes', methods=['POST'])
    def add_orden():
        data = request.json or {}
        v_id = data.get('vehiculo_id')
        taller_id = data.get('taller_id')
        if not v_id or not taller_id:
            return jsonify({'error': 'vehiculo_id y taller_id son obligatorios'}), 400

        count = OrdenTrabajo.query.count() + 1
        num_orden = f"OT-{datetime.now().year}-{count:05d}"

        nueva_o = OrdenTrabajo(
            numero_orden=num_orden,
            vehiculo_id=v_id,
            taller_id=taller_id,
            mecanico_id=data.get('mecanico_id'),
            descripcion_problema=data.get('descripcion_problema', 'Ingreso al taller'),
            diagnostico=data.get('diagnostico', ''),
            estado="Ingresado",
            costo_mano_obra=float(data.get('costo_mano_obra', 0.0)),
            costo_repuestos=float(data.get('costo_repuestos', 0.0)),
            costo_total=float(data.get('costo_mano_obra', 0.0)) + float(data.get('costo_repuestos', 0.0)),
            repuestos_usados=data.get('repuestos_usados', ''),
            fecha_estimada=data.get('fecha_estimada', 'A coordinar')
        )
        db.session.add(nueva_o)
        db.session.commit()
        return jsonify(nueva_o.to_dict()), 201

    @app.route('/api/ordenes/<int:o_id>', methods=['PUT'])
    def update_orden(o_id):
        o = OrdenTrabajo.query.get_or_404(o_id)
        data = request.json or {}
        if 'estado' in data:
            o.estado = data['estado']
            if data['estado'] in ['Finalizado', 'Entregado']:
                o.fecha_finalizacion = datetime.utcnow()
        if 'diagnostico' in data:
            o.diagnostico = data['diagnostico']
        if 'mecanico_id' in data:
            o.mecanico_id = data['mecanico_id']
        if 'costo_mano_obra' in data:
            o.costo_mano_obra = float(data['costo_mano_obra'])
        if 'costo_repuestos' in data:
            o.costo_repuestos = float(data['costo_repuestos'])
        if 'repuestos_usados' in data:
            o.repuestos_usados = data['repuestos_usados']
        if 'fecha_estimada' in data:
            o.fecha_estimada = data['fecha_estimada']
        o.costo_total = o.costo_mano_obra + o.costo_repuestos
        db.session.commit()
        return jsonify(o.to_dict())

    # ------------------ GESTIONAR INVENTARIO (Mecanico / Taller) ------------------
    @app.route('/api/inventario', methods=['GET'])
    def get_inventario():
        taller_id = request.args.get('taller_id', type=int)
        query = InventarioRepuesto.query
        if taller_id:
            query = query.filter_by(taller_id=taller_id)
        items = query.order_by(InventarioRepuesto.nombre.asc()).all()
        return jsonify([i.to_dict() for i in items])

    @app.route('/api/inventario', methods=['POST'])
    def add_inventario():
        data = request.json or {}
        taller_id = data.get('taller_id', 1)
        nuevo_item = InventarioRepuesto(
            taller_id=taller_id,
            codigo=data.get('codigo', f"REP-{datetime.now().strftime('%M%S')}"),
            nombre=data.get('nombre', 'Nuevo Repuesto'),
            categoria=data.get('categoria', 'General'),
            stock_actual=int(data.get('stock_actual', 0)),
            stock_minimo=int(data.get('stock_minimo', 5)),
            precio_unitario=float(data.get('precio_unitario', 0.0)),
            ubicacion=data.get('ubicacion', 'Estante Principal')
        )
        db.session.add(nuevo_item)
        db.session.commit()
        return jsonify(nuevo_item.to_dict()), 201

    @app.route('/api/inventario/<int:item_id>', methods=['PUT'])
    def update_inventario(item_id):
        item = InventarioRepuesto.query.get_or_404(item_id)
        data = request.json or {}
        if 'stock_actual' in data:
            item.stock_actual = int(data['stock_actual'])
        if 'precio_unitario' in data:
            item.precio_unitario = float(data['precio_unitario'])
        if 'stock_minimo' in data:
            item.stock_minimo = int(data['stock_minimo'])
        if 'nombre' in data:
            item.nombre = data['nombre']
        if 'ubicacion' in data:
            item.ubicacion = data['ubicacion']
        db.session.commit()
        return jsonify(item.to_dict())

    # ------------------ SOLICITAR ASISTENCIA (SOS Propietario / Proveedor) ------------------
    @app.route('/api/asistencias', methods=['GET'])
    def get_asistencias():
        proveedor_id = request.args.get('proveedor_id', type=int)
        usuario_id = request.args.get('usuario_id', type=int)
        query = SolicitudAsistencia.query
        if proveedor_id:
            # El proveedor ve las asistencias asignadas a él y cualquier solicitud pendiente de confirmación ('solicitada')
            query = query.filter(
                (SolicitudAsistencia.proveedor_id == proveedor_id) |
                (SolicitudAsistencia.proveedor_id.is_(None)) |
                (SolicitudAsistencia.estado == 'solicitada')
            )
        if usuario_id:
            query = query.filter_by(usuario_id=usuario_id)
        asistencias = query.order_by(SolicitudAsistencia.id.desc()).all()
        return jsonify([a.to_dict() for a in asistencias])

    @app.route('/api/asistencias', methods=['POST'])
    def solicitar_asistencia():
        data = request.json or {}
        v_id = data.get('vehiculo_id')
        usuario_id = data.get('usuario_id')
        if not v_id:
            return jsonify({'error': 'vehiculo_id es requerido'}), 400

        v = Vehiculo.query.get(v_id)
        if not v:
            return jsonify({'error': 'Vehículo no encontrado'}), 404

        # Si el frontend no envió usuario_id explícito, se toma el propietario registrado del auto
        if not usuario_id:
            usuario_id = v.propietario_id

        user = User.query.get(usuario_id)
        if not user or user.rol != 'propietario':
            rol_actual = user.rol if user else "desconocido"
            return jsonify({
                'error': f'Acceso denegado: El usuario tiene rol "{rol_actual}". Solo los clientes con rol Propietario pueden solicitar auxilio vial SOS para sus vehículos.'
            }), 403

        if v.propietario_id != user.id:
            return jsonify({'error': 'Solo puedes solicitar asistencia para vehículos propios registrados a tu nombre.'}), 403

        tipo = data.get('tipo_asistencia', 'Mecánica Ligera')
        prov = ProveedorAsistencia.query.filter_by(estado='disponible').first()

        lat = data.get('latitud')
        lng = data.get('longitud')
        nueva_asistencia = SolicitudAsistencia(
            vehiculo_id=v_id,
            usuario_id=user.id,
            proveedor_id=prov.id if prov else None,
            tipo_asistencia=tipo,
            descripcion=data.get('descripcion', 'Solicitud de auxilio vial'),
            direccion_incidente=data.get('direccion_incidente', 'Ubicación actual compartida por GPS'),
            latitud=float(lat) if lat is not None else -34.6037,
            longitud=float(lng) if lng is not None else -58.3816,
            estado="solicitada", # Arranca siempre en 'solicitada' hasta que el proveedor la confirme
            telefono_contacto=data.get('telefono_contacto', user.telefono or '+54 11 5566-7788'),
            tiempo_estimado_min=20
        )
        db.session.add(nueva_asistencia)
        db.session.commit()
        return jsonify(nueva_asistencia.to_dict()), 201

    @app.route('/api/asistencias/<int:a_id>', methods=['PUT'])
    def update_asistencia(a_id):
        a = SolicitudAsistencia.query.get_or_404(a_id)
        data = request.json or {}
        if 'proveedor_id' in data:
            a.proveedor_id = data['proveedor_id']
            db.session.flush()
        if 'estado' in data:
            nuevo_estado = data['estado']
            if nuevo_estado in ('asignada', 'en_camino') and a.movil_origen_latitud is None:
                _definir_origen_movil(a)
            if nuevo_estado == 'en_camino' and a.estado != 'en_camino':
                a.fecha_en_camino = datetime.utcnow()
            a.estado = nuevo_estado
            if nuevo_estado == 'finalizada':
                a.fecha_cierre = datetime.utcnow()
        if 'tiempo_estimado_min' in data:
            a.tiempo_estimado_min = int(data['tiempo_estimado_min'])
        db.session.commit()
        return jsonify(a.to_dict())

    def _definir_origen_movil(a):
        """Punto de partida simulado del móvil: la base del proveedor, o un punto
        a ~3 km del incidente si la base queda demasiado lejos (ej. GPS fuera de AMBA)."""
        prov = db.session.get(ProveedorAsistencia, a.proveedor_id) if a.proveedor_id else None
        lat_inc, lng_inc = a.latitud, a.longitud
        if prov and prov.latitud is not None:
            base_lat, base_lng = prov.latitud, prov.longitud
            if _distancia_km(base_lat, base_lng, lat_inc, lng_inc) <= 30:
                a.movil_origen_latitud, a.movil_origen_longitud = base_lat, base_lng
                return
        angulo = math.radians((a.id * 67) % 360)
        a.movil_origen_latitud = lat_inc + 0.027 * math.cos(angulo)
        a.movil_origen_longitud = lng_inc + 0.027 * math.sin(angulo) / max(math.cos(math.radians(lat_inc)), 0.2)

    def _distancia_km(lat1, lng1, lat2, lng2):
        r = 6371.0
        p1, p2 = math.radians(lat1), math.radians(lat2)
        dp, dl = math.radians(lat2 - lat1), math.radians(lng2 - lng1)
        h = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
        return 2 * r * math.asin(math.sqrt(h))

    # ------------------ GESTIONAR TALLERES (Super Admin) ------------------
    @app.route('/api/talleres', methods=['GET'])
    def get_talleres():
        estado = request.args.get('estado')
        query = Taller.query
        if estado:
            query = query.filter_by(estado=estado)
        talleres = query.all()
        return jsonify([t.to_dict() for t in talleres])

    @app.route('/api/talleres', methods=['POST'])
    def add_taller():
        data = request.json or {}
        nombre = (data.get('nombre') or '').strip()
        direccion = (data.get('direccion') or '').strip()
        telefono = (data.get('telefono') or '').strip()
        email = (data.get('email') or '').strip()

        if not nombre or not direccion or not telefono or not email:
            return jsonify({'error': 'Nombre, dirección, teléfono y email del taller son obligatorios.'}), 400

        # Datos del usuario administrador del taller
        admin_username = (data.get('admin_username') or '').strip()
        admin_nombre = (data.get('admin_nombre') or '').strip()
        admin_email = (data.get('admin_email') or '').strip().lower()
        admin_password = data.get('admin_password') or ''
        admin_telefono = (data.get('admin_telefono') or telefono).strip()

        if not admin_username or not admin_nombre or not admin_email or not admin_password:
            return jsonify({'error': 'Debés completar nombre, usuario, email y contraseña para el administrador del taller.'}), 400

        if User.query.filter(db.func.lower(User.username) == admin_username.lower()).first():
            return jsonify({'error': f'El nombre de usuario "{admin_username}" ya está en uso.'}), 400

        if User.query.filter(db.func.lower(User.email) == admin_email).first():
            return jsonify({'error': f'El email "{admin_email}" ya está registrado para otro usuario.'}), 400

        try:
            calif_prom = float(data.get('calificacion_promedio', 4.9))
            calif_prom = max(1.0, min(5.0, calif_prom))
        except (TypeError, ValueError):
            calif_prom = 4.9

        try:
            total_calif = max(0, int(data.get('total_calificaciones', 0)))
        except (TypeError, ValueError):
            total_calif = 0

        try:
            lat = float(data.get('latitud', -34.6037))
            lng = float(data.get('longitud', -58.3816))
        except (TypeError, ValueError):
            lat, lng = -34.6037, -58.3816

        nuevo_t = Taller(
            nombre=nombre,
            direccion=direccion,
            telefono=telefono,
            email=email,
            cuit=(data.get('cuit') or '').strip(),
            especialidad=(data.get('especialidad') or 'Mecánica General').strip(),
            estado=data.get('estado', 'aprobado'),
            calificacion_promedio=calif_prom,
            total_calificaciones=total_calif,
            horario_atencion=(data.get('horario_atencion') or 'Lun a Vie 08:00 - 18:30 / Sáb 08:30 - 13:00').strip(),
            latitud=lat,
            longitud=lng
        )
        db.session.add(nuevo_t)
        db.session.flush()  # Genera nuevo_t.id antes de crear el usuario

        nuevo_admin = User(
            username=admin_username,
            nombre_completo=admin_nombre,
            email=admin_email,
            telefono=admin_telefono,
            rol='admin_taller',
            taller_id=nuevo_t.id,
            avatar=None,
            fecha_creacion=datetime.utcnow()
        )
        nuevo_admin.set_password(admin_password)
        db.session.add(nuevo_admin)
        db.session.commit()

        return jsonify(nuevo_t.to_dict()), 201

    @app.route('/api/talleres/<int:t_id>', methods=['PUT'])
    def update_taller(t_id):
        t = Taller.query.get_or_404(t_id)
        data = request.json or {}

        if 'estado' in data and data['estado'] in ('aprobado', 'pendiente', 'suspendido'):
            t.estado = data['estado']
        if 'nombre' in data:
            nombre = (data.get('nombre') or '').strip()
            if not nombre:
                return jsonify({'error': 'El nombre del taller no puede estar vacío.'}), 400
            t.nombre = nombre
        if 'direccion' in data:
            direccion = (data.get('direccion') or '').strip()
            if not direccion:
                return jsonify({'error': 'La dirección del taller no puede estar vacía.'}), 400
            t.direccion = direccion
        if 'telefono' in data:
            telefono = (data.get('telefono') or '').strip()
            if not telefono:
                return jsonify({'error': 'El teléfono del taller no puede estar vacío.'}), 400
            t.telefono = telefono
        if 'email' in data:
            email = (data.get('email') or '').strip()
            if not email:
                return jsonify({'error': 'El email del taller no puede estar vacío.'}), 400
            t.email = email
        if 'cuit' in data:
            t.cuit = (data.get('cuit') or '').strip()
        if 'especialidad' in data:
            t.especialidad = (data.get('especialidad') or 'Mecánica General').strip()
        if 'horario_atencion' in data:
            t.horario_atencion = (data.get('horario_atencion') or '').strip()
        if 'calificacion_promedio' in data:
            try:
                calif = float(data['calificacion_promedio'])
                t.calificacion_promedio = max(1.0, min(5.0, calif))
            except (TypeError, ValueError):
                pass
        if 'total_calificaciones' in data:
            try:
                t.total_calificaciones = max(0, int(data['total_calificaciones']))
            except (TypeError, ValueError):
                pass
        if 'latitud' in data:
            try:
                t.latitud = float(data['latitud'])
            except (TypeError, ValueError):
                pass
        if 'longitud' in data:
            try:
                t.longitud = float(data['longitud'])
            except (TypeError, ValueError):
                pass

        # Gestión opcional del usuario administrador vinculado al taller
        tiene_campos_admin = any(
            k in data for k in ('admin_nombre', 'admin_username', 'admin_email', 'admin_password', 'admin_telefono')
        )
        if tiene_campos_admin:
            admin_nombre = (data.get('admin_nombre') or '').strip()
            admin_username = (data.get('admin_username') or '').strip()
            admin_email = (data.get('admin_email') or '').strip().lower()
            admin_telefono = (data.get('admin_telefono') or t.telefono or '').strip()
            admin_password = data.get('admin_password') or ''

            admin_actual = User.query.filter_by(taller_id=t.id, rol='admin_taller').first()

            if admin_actual:
                if admin_username:
                    otro_u = User.query.filter(
                        db.func.lower(User.username) == admin_username.lower(),
                        User.id != admin_actual.id
                    ).first()
                    if otro_u:
                        return jsonify({'error': f'El nombre de usuario "{admin_username}" ya está en uso.'}), 400
                    admin_actual.username = admin_username
                if admin_email:
                    otro_e = User.query.filter(
                        db.func.lower(User.email) == admin_email,
                        User.id != admin_actual.id
                    ).first()
                    if otro_e:
                        return jsonify({'error': f'El email "{admin_email}" ya está registrado para otro usuario.'}), 400
                    admin_actual.email = admin_email
                if admin_nombre:
                    admin_actual.nombre_completo = admin_nombre
                if 'admin_telefono' in data:
                    admin_actual.telefono = admin_telefono
                if admin_password:
                    admin_actual.set_password(admin_password)
            elif admin_nombre or admin_username or admin_email or admin_password:
                # Taller sin administrador previo: si completaron alguno, exigir todos para crearlo
                if not admin_nombre or not admin_username or not admin_email or not admin_password:
                    return jsonify({'error': 'Para asignar un administrador nuevo completá nombre, usuario, email y contraseña.'}), 400
                if User.query.filter(db.func.lower(User.username) == admin_username.lower()).first():
                    return jsonify({'error': f'El nombre de usuario "{admin_username}" ya está en uso.'}), 400
                if User.query.filter(db.func.lower(User.email) == admin_email).first():
                    return jsonify({'error': f'El email "{admin_email}" ya está registrado para otro usuario.'}), 400

                nuevo_admin = User(
                    username=admin_username,
                    nombre_completo=admin_nombre,
                    email=admin_email,
                    telefono=admin_telefono,
                    rol='admin_taller',
                    taller_id=t.id,
                    avatar=None,
                    fecha_creacion=datetime.utcnow()
                )
                nuevo_admin.set_password(admin_password)
                db.session.add(nuevo_admin)

        db.session.commit()
        return jsonify(t.to_dict())

    # ------------------ CALIFICAR SERVICIO (Propietario / Super Admin) ------------------
    @app.route('/api/calificaciones', methods=['GET'])
    def get_calificaciones():
        taller_id = request.args.get('taller_id', type=int)
        tipo = request.args.get('tipo')
        query = Calificacion.query
        if taller_id:
            query = query.filter_by(taller_id=taller_id)
        if tipo:
            query = query.filter_by(tipo_entidad=tipo)
        califs = query.order_by(Calificacion.id.desc()).all()
        return jsonify([c.to_dict() for c in califs])

    @app.route('/api/calificaciones', methods=['POST'])
    def add_calificacion():
        data = request.json or {}
        puntuacion = int(data.get('puntuacion', 5))
        puntuacion = max(1, min(5, puntuacion))

        nueva_c = Calificacion(
            usuario_id=data.get('usuario_id', 1),
            taller_id=data.get('taller_id'),
            proveedor_id=data.get('proveedor_id'),
            tipo_entidad=data.get('tipo_entidad', 'taller'),
            puntuacion=puntuacion,
            comentario=data.get('comentario', ''),
            moderado=True,
            reportado=False
        )
        db.session.add(nueva_c)
        db.session.commit()
        return jsonify(nueva_c.to_dict()), 201

    @app.route('/api/calificaciones/<int:c_id>/moderar', methods=['PUT'])
    def moderar_calificacion(c_id):
        c = Calificacion.query.get_or_404(c_id)
        data = request.json or {}
        if 'moderado' in data:
            c.moderado = bool(data['moderado'])
        if 'reportado' in data:
            c.reportado = bool(data['reportado'])
        db.session.commit()
        return jsonify(c.to_dict())

    # ------------------ PROVEEDORES ASISTENCIA ------------------
    @app.route('/api/proveedores', methods=['GET'])
    def get_proveedores():
        provs = ProveedorAsistencia.query.all()
        return jsonify([p.to_dict() for p in provs])

    # ------------------ ESTADISTICAS SUPER ADMIN & DASHBOARD ------------------
    @app.route('/api/dashboard/stats', methods=['GET'])
    def get_dashboard_stats():
        total_vehiculos = Vehiculo.query.count()
        total_talleres = Taller.query.count()
        talleres_pendientes = Taller.query.filter_by(estado='pendiente').count()
        total_ordenes = OrdenTrabajo.query.count()
        ordenes_activas = OrdenTrabajo.query.filter(OrdenTrabajo.estado.notin_(['Finalizado', 'Entregado'])).count()
        total_asistencias = SolicitudAsistencia.query.count()
        asistencias_activas = SolicitudAsistencia.query.filter(SolicitudAsistencia.estado.notin_(['finalizada', 'cancelada'])).count()
        total_usuarios = User.query.count()
        total_repuestos = InventarioRepuesto.query.count()
        repuestos_bajo_stock = InventarioRepuesto.query.filter(InventarioRepuesto.stock_actual <= InventarioRepuesto.stock_minimo).count()

        return jsonify({
            'total_vehiculos': total_vehiculos,
            'total_talleres': total_talleres,
            'talleres_pendientes': talleres_pendientes,
            'total_ordenes': total_ordenes,
            'ordenes_activas': ordenes_activas,
            'total_asistencias': total_asistencias,
            'asistencias_activas': asistencias_activas,
            'total_usuarios': total_usuarios,
            'total_repuestos': total_repuestos,
            'repuestos_bajo_stock': repuestos_bajo_stock
        })

    return app

app = create_app()

if __name__ == '__main__':
    port = int(os.environ.get('PORT', 5000))
    print(f"AutoHub Backend running on http://127.0.0.1:{port}")
    app.run(host='0.0.0.0', port=port, debug=True)