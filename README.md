# AutoHub: Plataforma Integral de Mantenimiento y Asistencia Vehicular

> **Proyecto Final - Análisis de Sistemas**  
> Plataforma web y móvil que centraliza el historial digital vehicular, la gestión de talleres mecánicos, el auxilio vial SOS con seguimiento en vivo y el modelo de suscripciones por categoría.

---

## 📂 Estructura del Proyecto

```text
c:\AutoHub\
├── backend/                              # API REST en Django 5 + Django REST Framework
│   ├── autohub_project/                  # Configuración, URLs (/api/*) y WSGI
│   ├── accounts/                         # Usuarios, autenticación local/Google OAuth, suscripciones y Mercado Pago
│   ├── vehiculos/                        # Vehículos, mantenimientos preventivos, historial y alertas
│   ├── talleres/                         # Rubros, talleres, presupuestos, órdenes de trabajo, inventario y estadísticas
│   ├── asistencias/                      # Proveedores SOS, despacho, ETA y seguimiento
│   ├── manage.py                         # CLI administrativo de Django
│   └── requirements.txt                  # Dependencias Python
│
├── frontend/                             # SPA en React 19 + Vite + Tailwind CSS + Mapbox GL JS
│   ├── vite.config.js                    # Proxy local de /api hacia http://127.0.0.1:5000
│   ├── package.json                      # Dependencias y scripts de Node.js
│   └── src/
│       ├── api.js                        # Cliente HTTP hacia la API REST (/api)
│       ├── App.jsx                       # Enrutamiento por rol, sesión y estado global
│       ├── config/                       # Configuración de Mapbox GL, Geocoding y Directions
│       ├── components/                   # Modales y componentes reutilizables (Navbar, Mapas, Tablero, SOS, OT, etc.)
│       └── views/                        # Vistas principales por rol y sección
│           ├── AuthLandingView.jsx       # Inicio de sesión (Email / Google OAuth) y registro de Propietarios
│           ├── PropietarioView.jsx       # Mis vehículos, alertas preventivas, Mis presupuestos y Mapa de servicios
│           ├── AdminTallerView.jsx       # Presupuestos, órdenes de trabajo, mecánicos, inventario y trazabilidad
│           ├── MecanicoView.jsx          # Rampa técnica, diagnósticos, imputación de repuestos y estado de OT
│           ├── AsistenciaView.jsx        # Bandeja de emergencias SOS, despacho y seguimiento en mapa
│           ├── SuperAdminView.jsx        # Estadísticas, tablero de suscripciones, rubros, talleres y prestadores SOS
│           └── PlanesView.jsx            # Catálogo de planes, consumo y upgrades vía Mercado Pago (Orders API / QR)
│
├── database/                             # Esquema DDL (schema.sql) y guía de despliegue en la nube (README_CLOUD.md)
├── mobile/                               # Proyecto Android nativo (Kotlin / Gradle)
├── vercel.json                           # Configuración de despliegue unificado en Vercel (frontend Vite + backend Django)
├── PL04_DocumentoAlcance_AutoHub_GilibertiGeronimo.docx
└── requisitos_web_autohub.docx
```

---

## 🎯 Funcionalidades Principales por Rol

| Rol | Funcionalidades Implementadas |
|---|---|
| **Propietario** | Registro con Email (o acceso con Google OAuth), ABM de vehículos con cupo por plan, actualización de odómetro, historial digital unificado, carga de mantenimientos y alertas preventivas por km, **Mis presupuestos**, **Mapa de servicios** (Mapbox), solicitud de auxilio SOS desde cada vehículo con seguimiento en vivo, y upgrade de planes vía Mercado Pago. |
| **Admin de Taller** | Respuesta de presupuestos recibidos, alta y modificación de órdenes de trabajo (`OT-AAAA-NNNNN`), asignación de mecánicos, alta de mecánicos del taller, ABM de inventario con alertas de stock mínimo y consulta de trazabilidad vehicular. |
| **Mecánico** | Visualización de órdenes asignadas en taller, actualización de diagnóstico y estado (`Ingresado` → `En Diagnostico` → `En Reparacion` → `Esperando Repuestos` → `Finalizado` → `Entregado`), e imputación de repuestos con descuento automático de stock. |
| **Prestador de Auxilio SOS** | Recepción periódica de alertas SOS, aceptación y despacho de móvil, actualización de estado (`solicitada` → `asignada` → `en_camino` → `en_lugar` → `finalizada`), ajuste de ETA y ruta en vivo con Mapbox Directions. |
| **Super Admin** | Tablero ejecutivo y métricas globales, administración de **Rubros** (talleres y prestadores), alta/aprobación/suspensión de talleres y prestadores SOS, gestión de planes/precios y asignación de suscripciones. |

---

## 🛠️ Tecnologías Utilizadas

- **Backend:** Python 3, Django 5, Django REST Framework, `django-cors-headers`, `dj-database-url`, `psycopg2-binary`, Werkzeug.
- **Frontend:** React 19, Vite, Tailwind CSS, Lucide Icons, Mapbox GL JS (mapas, geocodificación y ruteo).
- **Base de Datos:** PostgreSQL en **Supabase** vía `DATABASE_URL` (producción) y SQLite local (`backend/autohub.db`) cuando no se define `DATABASE_URL`.
- **Integraciones y Despliegue:** Google Identity Services (OAuth 2.0), Mercado Pago Orders API (`/v1/orders` + Webhook), **Vercel** (`vercel.json`).

---

## 🚀 Cómo Iniciar en Entorno Local

### 1. Iniciar el Backend Django (Terminal 1)
```powershell
cd c:\AutoHub\backend
python manage.py check
python manage.py runserver 5000
```
*El servidor escuchará en `http://127.0.0.1:5000/api` (coincidiendo con el proxy configurado en `frontend/vite.config.js`). Si configurás `$env:DATABASE_URL`, se conectará a Supabase/PostgreSQL.*

### 2. Iniciar el Frontend React + Vite (Terminal 2)
```powershell
cd c:\AutoHub\frontend
npm.cmd run dev
```
*El frontend abrirá en `http://localhost:5173`.*
