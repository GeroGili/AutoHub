import json
import os
import urllib.error
import urllib.parse
import urllib.request


class GoogleAuthError(Exception):
    def __init__(self, message, status_code=401):
        super().__init__(message)
        self.message = message
        self.status_code = status_code


def get_google_client_id():
    return (os.environ.get('GOOGLE_CLIENT_ID') or '').strip().strip('"').strip("'")


def is_google_auth_configured():
    return bool(get_google_client_id())


def _fetch_json(url, headers=None):
    req = urllib.request.Request(url, headers=headers or {'Accept': 'application/json'}, method='GET')
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            raw = resp.read().decode('utf-8')
            return json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        raw_err = exc.read().decode('utf-8', errors='replace')
        try:
            parsed = json.loads(raw_err)
            detail = parsed.get('error_description') or parsed.get('error') or raw_err
        except Exception:
            detail = raw_err
        raise GoogleAuthError(f"Token de Google inválido o expirado ({detail}).", status_code=401)
    except urllib.error.URLError as exc:
        raise GoogleAuthError(f"No se pudo conectar con Google para validar tu cuenta: {exc.reason}", status_code=502)


def verify_google_token(access_token=None, credential=None):
    """Verifica un access_token o ID token (credential) emitido para GOOGLE_CLIENT_ID."""
    expected_client_id = get_google_client_id()
    if not expected_client_id:
        raise GoogleAuthError(
            'La autenticación con Google aún no está configurada en el servidor (falta GOOGLE_CLIENT_ID).',
            status_code=503,
        )

    if credential:
        qs = urllib.parse.urlencode({'id_token': credential})
        info = _fetch_json(f"https://oauth2.googleapis.com/tokeninfo?{qs}")
        aud = info.get('aud') or info.get('azp')
        if aud != expected_client_id:
            raise GoogleAuthError('El token de Google no corresponde a esta aplicación.', status_code=403)
        if str(info.get('email_verified')).lower() != 'true':
            raise GoogleAuthError('Tu cuenta de Google debe tener el correo verificado.', status_code=403)
        email = (info.get('email') or '').strip()
        if not email:
            raise GoogleAuthError('Google no devolvió una dirección de correo electrónico.', status_code=400)
        return {
            'email': email,
            'nombre': (info.get('name') or email.split('@')[0]).strip(),
            'avatar': (info.get('picture') or '').strip() or None,
        }

    if access_token:
        qs = urllib.parse.urlencode({'access_token': access_token})
        token_info = _fetch_json(f"https://www.googleapis.com/oauth2/v3/tokeninfo?{qs}")
        aud = token_info.get('aud') or token_info.get('azp')
        if aud != expected_client_id:
            raise GoogleAuthError('El token de acceso de Google no corresponde a AutoHub.', status_code=403)

        profile = _fetch_json(
            'https://www.googleapis.com/oauth2/v3/userinfo',
            headers={
                'Authorization': f"Bearer {access_token}",
                'Accept': 'application/json',
            },
        )
        if str(profile.get('email_verified')).lower() != 'true':
            raise GoogleAuthError('Tu cuenta de Google debe tener el correo verificado.', status_code=403)
        email = (profile.get('email') or '').strip()
        if not email:
            raise GoogleAuthError('Google no devolvió una dirección de correo electrónico.', status_code=400)
        return {
            'email': email,
            'nombre': (profile.get('name') or email.split('@')[0]).strip(),
            'avatar': (profile.get('picture') or '').strip() or None,
        }

    raise GoogleAuthError('Falta el token de Google para iniciar sesión.', status_code=400)
