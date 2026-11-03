# ☁️ Guía de Migración de Base de Datos a la Nube (AutoHub)

Esta carpeta contiene la estructura (**Schema DDL**) y los datos iniciales (**Seed DML**) listos para ser importados a cualquier motor de base de datos en la nube (PostgreSQL, Supabase, Neon, Railway, Render, AWS RDS o MySQL).

---

## 📁 Archivos Disponibles

1. **`schema.sql`**: Define todas las tablas relacionales, claves foráneas, restricciones e índices.
2. **`seed.sql`**: Contiene los registros iniciales representativos (usuarios con contraseñas seguras hash, talleres, proveedores, autos, repuestos, órdenes y asistencias).

---

## 🚀 Opción 1: Migración a Supabase (PostgreSQL Gratuito en la Nube - Recomendado)

Supabase ofrece una base de datos PostgreSQL completa en la nube sin costo.

1. Creá una cuenta gratuita en [https://supabase.com](https://supabase.com) y creá un nuevo proyecto (ej. `autohub-db`).
2. En el panel izquierdo de Supabase, andá a **SQL Editor**.
3. Abrí el archivo `schema.sql`, copiá todo su contenido y pegalo en el editor. Hacé clic en **Run**.
4. Abrí el archivo `seed.sql`, copiá su contenido y pegalo en el editor. Hacé clic en **Run**.
5. En la configuración de Supabase (`Settings` -> `Database`), copiá la **Connection String (URI)**.
   Tendrá un formato similar a:
   ```text
   postgresql://postgres.[ID]:[PASSWORD]@aws-0-sa-east-1.pooler.supabase.com:6543/postgres
   ```
6. En tu servidor backend, configurá la variable de entorno `DATABASE_URL`:
   * En Windows PowerShell:
     ```powershell
     $env:DATABASE_URL="postgresql://postgres.[ID]:[PASSWORD]@aws-0-sa-east-1.pooler.supabase.com:6543/postgres"
     python app.py
     ```
   * O creando un archivo `.env` en `backend/` con:
     ```text
     DATABASE_URL=postgresql://postgres.[ID]:[PASSWORD]@aws-0-sa-east-1.pooler.supabase.com:6543/postgres
     ```
¡El backend detectará automáticamente la URL en la nube y se conectará directamente a PostgreSQL!

---

## ⚡ Opción 2: Migración a Neon / Railway / Render

Tanto Neon como Railway y Render brindan URLs de conexión estándar:
1. Creá la base de datos en el proveedor.
2. Ejecutá `schema.sql` y luego `seed.sql` en su consola interactiva SQL.
3. Configurá la variable `DATABASE_URL` con la URL provista por el hosting.

---

## 🔒 Credenciales de Prueba Precargadas

| Rol | Usuario | Contraseña | Nombre Completo |
|---|---|---|---|
| **Propietario** | `juan_perez` | `autohub123` | Juan Carlos Pérez |
| **Admin Taller** | `admin_martin` | `autohub123` | Martín Rodríguez (Taller San Martín) |
| **Mecánico** | `mecanico_lucas` | `autohub123` | Lucas Gómez |
| **Proveedor Asistencia** | `auxilio_remolque` | `autohub123` | Carlos Méndez (Grúas 24hs) |
| **Super Admin** | `super_admin` | `autohub123` | Lic. Fernando Torres |
