# AutoHub: Plataforma Integral de Mantenimiento y Asistencia Vehicular

> **Proyecto de Tesis - Analista de Sistemas**  
> Solución integral que centraliza el historial digital vehicular, gestión de talleres mecánicos y auxilio vial de emergencia en un único ecosistema.

---

## 📂 Estructura del Proyecto (Separación Front / Back)

El proyecto está organizado en **dos carpetas principales e independientes** según lo solicitado:

```text
c:\AutoHub\
├── backend/                       # Servidor de API REST y Base de Datos Relacional
│   ├── app.py                    # Aplicación Flask, endpoints y lógica de negocio
│   ├── models.py                 # Modelos SQLAlchemy de las entidades del sistema
│   ├── seed_data.py              # Poblado de datos iniciales realistas (demo funcional)
│   ├── autohub.db                 # Base de datos SQLite generada
│   └── requirements.txt          # Dependencias Python
│
├── frontend/                      # Aplicación Web SPA (React + Tailwind CSS + Lucide Icons)
│   ├── index.html                # Entrada principal y configuración visual
│   ├── vite.config.js            # Configuración de Vite con proxy hacia el backend (/api)
│   ├── package.json              # Dependencias y scripts de Node.js
│   └── src/
│       ├── api.js                # Cliente HTTP para comunicar con la API REST
│       ├── App.jsx               # Enrutamiento de roles y lógica global
│       ├── components/           # Modales y componentes interactivos
│       │   ├── Navbar.jsx        # Barra superior con selector de roles y botón SOS
│       │   ├── HistorialModal.jsx# Trazabilidad y timeline del vehículo
│       │   ├── MaintenanceModal.jsx # Carga de services con cálculo de alertas de km
│       │   ├── SosModal.jsx      # Protocolo de auxilio vial y despacho GPS
│       │   ├── VehiclesModal.jsx # Alta y edición de unidades
│       │   ├── QuoteModal.jsx    # Solicitud de cotización formal
│       │   └── RateModal.jsx     # Calificación y auditoría de servicio
│       └── views/                # Pantallas por cada rol del Diagrama de Casos de Uso
│           ├── PropietarioView.jsx  # Vista de dueños de vehículos
│           ├── AdminTallerView.jsx  # Vista de administración de taller mecánico
│           ├── MecanicoView.jsx     # Puesto técnico de rampa y diagnóstico
│           ├── AsistenciaView.jsx   # Central de despacho de grúas y auxilio 24hs
│           ├── SuperAdminView.jsx   # Control global, auditoría y habilitación
│           └── ComparativaView.jsx  # Matriz diferencial vs Drivvo, ACA y TallerApp
│
├── iniciar_todo.bat               # Script lanzador con un solo clic (abre backend, frontend y navegador)
├── iniciar_backend.bat            # Script para ejecutar solo el backend
├── iniciar_frontend.bat           # Script para ejecutar solo el frontend
├── AutoHub - Diagrama casos de uso.png # Diagrama UML original
├── Plan_de_Negocios_AutoHub.docx   # Documento del plan de negocios y alcance
└── competidores_AutoHub.docx       # Análisis comparativo de mercado
```

---

## 🎯 Cobertura de los 3 Documentos de Entrada

### 1. Diagrama de Casos de Uso (`AutoHub - Diagrama casos de uso.png`)
Todos los actores y casos de uso representados en el diagrama UML están implementados con pantallas y endpoints funcionales:

| Actor | Caso de Uso en el Diagrama | Implementación en la Web |
|---|---|---|
| **Propietario** | *Gestionar vehículos* | Alta, edición de kilometraje, datos de póliza y visualización en tarjetas. |
| **Propietario / Admin taller** | *Historial vehicular* | Modal de trazabilidad completa con línea de vida (services, reparaciones, gastos y asistencias). |
| **Propietario / Mecánico / Admin taller** | *Registrar mantenimiento* | Carga de services preventivos con cálculo automático de alerta de próximo kilometraje. |
| **Propietario / Admin taller** | *Solicitar presupuesto* | El propietario solicita cotización; el taller elabora presupuesto con desglose y monto. |
| **Mecánico / Admin taller** | *Gestionar órdenes de trabajo* | Flujo completo de estados: `Ingresado` → `En Diagnostico` → `En Reparacion` → `Esperando Repuestos` → `Finalizado` → `Entregado`. |
| **Mecánico** | *Gestionar inventario* | Control de stock de repuestos, alertas de reposición por stock mínimo y consumo directo en órdenes. |
| **Propietario / Proveedor asistencia** | *Solicitar asistencia* | Botón de pánico SOS con selector de fallas (grúa, batería, neumáticos, combustible, cerrajería) y despacho en vivo. |
| **Propietario / Super admin** | *Calificar servicio* | Sistema de puntuación (1 a 5 estrellas) con comentarios y panel de moderación para el Super Admin. |
| **Super admin** | *Gestionar Talleres* | Panel para autorizar nuevos talleres (`aprobado`, `pendiente`, `suspendido`) y verificar documentación. |

---

### 2. Plan de Negocios (`Plan_de_Negocios_AutoHub.docx`)
- **Regla de Alerta de Service Preventivo**: El sistema calcula cuándo restan menos de 1.500 km para el service (ejemplo activo en el Ford Fiesta: 69.200 km con próximo service a los 70.000 km, disparando alerta visual automática).
- **Modelo de Negocio**: Distinción entre plan freemium para conductores particulares y servicios profesionales para talleres mecánicos.
- **Datos Iniciales Precargados**: Incluye vehículos reales, órdenes en curso, repuestos en stock y proveedores de grúa para demostración inmediata en la defensa de tesis.

---

### 3. Competidores y Oportunidad de Mercado (`competidores_AutoHub.docx`)
En la pestaña **"Competidores"** de la barra de navegación se expone la matriz comparativa interactiva:
- **Drivvo**: Se limita al registro de gastos sin vinculación con talleres ni auxilio de emergencia.
- **ACA Móvil**: Resuelve la emergencia puntual pero carece de historial digital y conexión con la gestión del taller.
- **TallerApp**: Enfocado exclusivamente en el taller sin empoderar al conductor ni conectar auxilios viales.
- **Métodos Tradicionales (Papel/WhatsApp)**: Información dispersa, comprobantes extraviados y falta de alertas preventivas.
- **AutoHub**: Centraliza el ecosistema completo en una sola plataforma.

---

## 🚀 Cómo Iniciar la Aplicación

### Opción 1: Un solo clic (Recomendado)
Ejecutá el archivo:
```bat
iniciar_todo.bat
```
Este archivo abrirá dos terminales en paralelo (backend y frontend) y lanzará automáticamente tu navegador en `http://localhost:5173`.

---

### Opción 2: Ejecución manual por terminales separadas

#### 1. Iniciar el Backend (Terminal 1):
```powershell
cd c:\AutoHub\backend
python app.py
```
*El backend quedará escuchando en `http://127.0.0.1:5000/api`.*

#### 2. Iniciar el Frontend (Terminal 2):
```powershell
cd c:\AutoHub\frontend
npm.cmd run dev
```
*El frontend iniciará en `http://localhost:5173` con proxy automático al backend.*
