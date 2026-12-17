# ☁️ Guía de Migración de Base de Datos a la Nube (AutoHub)

Esta carpeta contiene el **Schema DDL** (`schema.sql`) listo para desplegar en PostgreSQL en la nube (Supabase, Neon, Railway, Render o AWS RDS).

---

## 📁 Archivos Disponibles

- **`schema.sql`**: Define las tablas relacionales (`rubros`, `talleres`, `proveedores_asistencia`, `suscripciones`, `users`, `pagos_suscripcion`, `vehiculos`, `mantenimientos`, `presupuestos`, `ordenes_trabajo`, `inventario_repuestos`, `solicitudes_asistencia`), claves foráneas, índices y el trigger `trg_validar_suscripcion_super_admin`.
  *(Nota: el modelo `NotificacionMantenimiento` de `backend/vehiculos/models.py` mapea además la tabla `notificaciones_mantenimiento` en la base).*

---

## 🚀 Opción 1: Migración a Supabase (PostgreSQL en la Nube - Recomendado)

1. Creá un proyecto en [https://supabase.com](https://supabase.com) (por ejemplo, `autohub-db`).
2. En el panel izquierdo de Supabase, ingresá a **SQL Editor**.
3. Copiá el contenido de `schema.sql`, pegalo en el editor y hacé clic en **Run**.
4. Cargá los planes base en `suscripciones` y los usuarios iniciales requeridos para tu entorno (el backend inicializa los rubros base automáticamente si `rubros` está vacía).
5. En **Settings -> Database**, copiá la **Connection String (URI)** (formato pooler para serverless):
   ```text
   postgresql://postgres.[ID]:[PASSWORD]@aws-0-sa-east-1.pooler.supabase.com:6543/postgres
   ```
6. Configurá la variable de entorno `DATABASE_URL` en **Vercel** (producción) o en tu terminal local antes de iniciar Django:
   ```powershell
   $env:DATABASE_URL="postgresql://postgres.[ID]:[PASSWORD]@aws-0-sa-east-1.pooler.supabase.com:6543/postgres"
   cd c:\AutoHub\backend
   python manage.py runserver 5000
   ```
El backend Django (`autohub_project/settings.py`) detecta `DATABASE_URL` vía `dj-database-url` con `conn_max_age=0` y se conecta directamente a PostgreSQL; si no está definida, utiliza `backend/autohub.db` (SQLite local).

---

## ⚡ Opción 2: Migración a Neon / Railway / Render

1. Creá la base de datos PostgreSQL en el proveedor.
2. Ejecutá `schema.sql` en su consola SQL.
3. Configurá la variable `DATABASE_URL` con la URI provista por el hosting.

---

## 🔒 Credenciales de Referencia (Entorno Demo)

El acceso se realiza ingresando **Email** y **Contraseña** (además de **Google OAuth 2.0** para Propietarios):

| Rol | Email | Contraseña | Nombre Completo |
|---|---|---|---|
| **Propietario** | `juan.perez@email.com` | `autohub123` | Juan Carlos Pérez |
| **Admin Taller** | `martin@tallersanmartin.com.ar` | `autohub123` | Martín Rodríguez (Taller San Martín) |
| **Mecánico** | `lucas.mecanica@tallersanmartin.com.ar` | `autohub123` | Lucas Gómez |
| **Proveedor Asistencia** | `operaciones@gruasrapidas24.com` | `autohub123` | Carlos Méndez (Grúas 24hs) |
| **Super Admin** | `admin@autohub.com.ar` | `autohub123` | Lic. Fernando Torres |
