import json
import os
import urllib.error
import urllib.request
import uuid

MP_API_BASE = 'https://api.mercadopago.com'


class MercadoPagoError(Exception):
    def __init__(self, message, status_code=502, details=None):
        super().__init__(message)
        self.message = message
        self.status_code = status_code
        self.details = details


def get_mp_access_token():
    return (os.environ.get('MP_ACCESS_TOKEN') or '').strip().strip('"').strip("'")


def is_mp_configured():
    return bool(get_mp_access_token())


def _mp_request(method, path, body=None, idempotency_key=None):
    token = get_mp_access_token()
    if not token:
        raise MercadoPagoError(
            'Mercado Pago no está configurado en el servidor (falta MP_ACCESS_TOKEN).',
            status_code=503,
        )

    url = f"{MP_API_BASE}{path}"
    headers = {
        'Authorization': f"Bearer {token}",
        'Accept': 'application/json',
    }
    data_bytes = None
    if body is not None:
        headers['Content-Type'] = 'application/json'
        data_bytes = json.dumps(body).encode('utf-8')
    if idempotency_key:
        headers['X-Idempotency-Key'] = idempotency_key

    req = urllib.request.Request(url, data=data_bytes, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=15) as resp:
            raw = resp.read().decode('utf-8')
            return json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        raw_err = exc.read().decode('utf-8', errors='replace')
        try:
            parsed_err = json.loads(raw_err)
        except Exception:
            parsed_err = raw_err
        msg = 'Error al comunicarse con Mercado Pago Orders API.'
        if isinstance(parsed_err, dict):
            errors = parsed_err.get('errors') or []
            if errors and isinstance(errors[0], dict) and errors[0].get('message'):
                msg = errors[0]['message']
            elif parsed_err.get('message'):
                msg = parsed_err['message']
        raise MercadoPagoError(msg, status_code=exc.code or 502, details=parsed_err)
    except urllib.error.URLError as exc:
        raise MercadoPagoError(
            f"No se pudo conectar con Mercado Pago: {exc.reason}",
            status_code=502,
        )


def crear_orden_checkout(pago, plan, usuario, origin_url):
    """Crea una orden Checkout Pro en Mercado Pago via POST /v1/orders."""
    base = (origin_url or '').strip().rstrip('/')
    if not base.startswith('http://') and not base.startswith('https://'):
        raise MercadoPagoError('URL de origen inválida para generar el retorno de Checkout Pro.', status_code=400)

    total_str = f"{float(pago.monto):.2f}"
    payload = {
        'type': 'online',
        'processing_mode': 'manual',
        'total_amount': total_str,
        'external_reference': f"autohub_pago_{pago.id}",
        'payer': {
            'email': usuario.email,
        },
        'items': [
            {
                'title': f"AutoHub - Plan {plan.nombre}",
                'quantity': 1,
                'unit_price': total_str,
            }
        ],
        'config': {
            'online': {
                'success_url': f"{base}/?mp_status=success&pago_id={pago.id}",
                'failure_url': f"{base}/?mp_status=failure&pago_id={pago.id}",
                'pending_url': f"{base}/?mp_status=pending&pago_id={pago.id}",
                'auto_return': 'approved',
            }
        },
    }

    idem_key = f"autohub-pago-{pago.id}-{uuid.uuid4().hex[:12]}"
    data = _mp_request('POST', '/v1/orders', body=payload, idempotency_key=idem_key)

    order_id = data.get('id')
    checkout_url = (
        data.get('checkout_url')
        or (data.get('integration_data') or {}).get('checkout_url')
    )
    if not order_id or not checkout_url:
        raise MercadoPagoError(
            'Mercado Pago no devolvió checkout_url para la orden creada.',
            status_code=502,
            details=data,
        )
    return {
        'order_id': order_id,
        'checkout_url': checkout_url,
        'raw': data,
    }


def consultar_orden_mp(order_id):
    """Consulta el estado actual de una orden en Mercado Pago via GET /v1/orders/{id}."""
    if not order_id:
        raise MercadoPagoError('Falta order_id para consultar en Mercado Pago.', status_code=400)
    return _mp_request('GET', f"/v1/orders/{order_id}")


def interpretar_estado_orden(order_data):
    """Traduce el objeto Order de Mercado Pago al estado interno de PagoSuscripcion."""
    status = str(order_data.get('status') or '').lower()
    status_detail = str(order_data.get('status_detail') or '').lower()

    payments = (order_data.get('transactions') or {}).get('payments') or []
    first_payment = payments[0] if payments and isinstance(payments[0], dict) else {}
    payment_id = first_payment.get('id')
    payment_status = str(first_payment.get('status') or '').lower()
    payment_detail = str(first_payment.get('status_detail') or '').lower()

    if status == 'processed' or payment_status in ('processed', 'approved') or status_detail == 'accredited':
        estado_interno = 'aprobado'
    elif status in ('failed', 'rejected') or payment_status in ('failed', 'rejected'):
        estado_interno = 'rechazado'
    elif status in ('cancelled', 'canceled', 'expired', 'refunded') or payment_status in ('cancelled', 'canceled', 'refunded'):
        estado_interno = 'cancelado'
    else:
        estado_interno = 'en_proceso'

    detalle = f"order:{status or 'unknown'}"
    if status_detail:
        detalle += f" ({status_detail})"
    elif payment_detail:
        detalle += f" ({payment_detail})"

    return {
        'estado': estado_interno,
        'mp_payment_id': payment_id,
        'detalle': detalle,
    }
