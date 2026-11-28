"""Configuración WSGI para despliegue de Django en Vercel / servidores WSGI."""

import os
from django.core.wsgi import get_wsgi_application

os.environ.setdefault('DJANGO_SETTINGS_MODULE', 'autohub_project.settings')

application = get_wsgi_application()
app = application
