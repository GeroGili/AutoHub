"""
Configuración de Django para AutoHub.
Soporta PostgreSQL (Supabase via DATABASE_URL) en producción y SQLite local por defecto.
"""

import os
from pathlib import Path
import dj_database_url

BASE_DIR = Path(__file__).resolve().parent.parent

SECRET_KEY = os.environ.get('DJANGO_SECRET_KEY', 'autohub-django-dev-secret-key-2026')

DEBUG = os.environ.get(
    'DJANGO_DEBUG',
    'False' if os.environ.get('VERCEL') else 'True',
).lower() == 'true'

ALLOWED_HOSTS = ['*']

INSTALLED_APPS = [
    'django.contrib.admin',
    'django.contrib.auth',
    'django.contrib.contenttypes',
    'django.contrib.sessions',
    'django.contrib.messages',
    'django.contrib.staticfiles',
    'corsheaders',
    'rest_framework',
    'accounts',
    'talleres',
    'vehiculos',
    'asistencias',
]

MIDDLEWARE = [
    'corsheaders.middleware.CorsMiddleware',
    'django.middleware.security.SecurityMiddleware',
    'django.contrib.sessions.middleware.SessionMiddleware',
    'django.middleware.common.CommonMiddleware',
    'django.middleware.csrf.CsrfViewMiddleware',
    'django.contrib.auth.middleware.AuthenticationMiddleware',
    'django.contrib.messages.middleware.MessageMiddleware',
    'django.middleware.clickjacking.XFrameOptionsMiddleware',
]

ROOT_URLCONF = 'autohub_project.urls'

TEMPLATES = [
    {
        'BACKEND': 'django.template.backends.django.DjangoTemplates',
        'DIRS': [],
        'APP_DIRS': True,
        'OPTIONS': {
            'context_processors': [
                'django.template.context_processors.request',
                'django.contrib.auth.context_processors.auth',
                'django.contrib.messages.context_processors.messages',
            ],
        },
    },
]

WSGI_APPLICATION = 'autohub_project.wsgi.application'

cloud_db_url = (os.environ.get('DATABASE_URL') or '').strip().strip('"').strip("'")
if cloud_db_url:
    if cloud_db_url.startswith('postgres://'):
        cloud_db_url = cloud_db_url.replace('postgres://', 'postgresql://', 1)
    # conn_max_age=0 libera cada conexión al finalizar la request (ideal para Vercel Serverless + Supabase)
    DATABASES = {
        'default': dj_database_url.parse(cloud_db_url, conn_max_age=0),
    }
else:
    DATABASES = {
        'default': {
            'ENGINE': 'django.db.backends.sqlite3',
            'NAME': BASE_DIR / 'autohub.db',
        }
    }

LANGUAGE_CODE = 'es-ar'
TIME_ZONE = 'UTC'
USE_I18N = True
# Desactivado para mantener compatibilidad directa con TIMESTAMP naive de schema.sql y datetime.utcnow()
USE_TZ = False

# El frontend en React llama a /api/... sin barra final; evitar redirecciones 301 en POST/PUT
APPEND_SLASH = False

CORS_ALLOW_ALL_ORIGINS = True

REST_FRAMEWORK = {
    'DEFAULT_AUTHENTICATION_CLASSES': [],
    'DEFAULT_PERMISSION_CLASSES': [
        'rest_framework.permissions.AllowAny',
    ],
    'UNAUTHENTICATED_USER': None,
}

STATIC_URL = 'static/'
STATIC_ROOT = BASE_DIR / 'staticfiles'

DEFAULT_AUTO_FIELD = 'django.db.models.AutoField'
