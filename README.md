# Control de Asistencia

> Aplicación Android nativa para la gestión y control de asistencia de personal en obras/sucursales, con sincronización en tiempo real, modo offline-first y recordatorios automáticos.

![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.09-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Room-2.6.1-3DDC84?logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Firestore%20%7C%20Auth-FFCA28?logo=firebase&logoColor=black)
![Min SDK](https://img.shields.io/badge/minSdk-24-orange)
![License](https://img.shields.io/badge/license-Privado-lightgrey)

---

## Descripción

**Control de Asistencia** es una app Android diseñada para que encargados de obra/sucursal registren la entrada y salida de los trabajadores, controlen horas extra, generen reportes en PDF y administren la información de múltiples sucursales desde un solo dispositivo.

La aplicación funciona **offline-first**: toda la información se persiste localmente con **Room** y se sincroniza de forma bidireccional y en tiempo real contra **Firebase Firestore**, permitiendo que varios encargados trabajen simultáneamente sobre los mismos datos desde distintos dispositivos.

---

## Funcionalidades principales

- **Autenticación de encargados** con roles (`ADMIN` / `ENCARGADO`) y contraseñas hasheadas (SHA-256).
- **Gestión de sucursales/proyectos**: alta, edición, listado y asignación de encargados.
- **Gestión de trabajadores**: alta, edición, asignación a sucursales y reutilización de trabajadores entre proyectos.
- **Registro de asistencia** con control de entrada/salida, soporte para turnos nocturnos, cálculo automático de horas extra y estados (`EN_CURSO`, `COMPLETO`, `INCOMPLETO`).
- **Historial filtrable** por trabajador, sucursal y rango de fechas, con generación de **reportes PDF** (iText7).
- **Sincronización en tiempo real** con Firebase Firestore (listeners en vivo + descarga inicial con upsert seguro, sin disparar cascadas de borrado).
- **Recordatorios automáticos**: alarmas programadas (`AlarmManager`) que notifican a los encargados sobre registros de asistencia que quedaron sin cerrar, con canales de notificación diferenciados (alerta vs. estado).
- **Vigilancia de estado de cuenta**: si un administrador desactiva a un encargado desde Firestore, la sesión se cierra automáticamente en el dispositivo.
- **Arranque inteligente**: el flujo de inicio redirige automáticamente según el estado de sesión (Login → Selección de sucursal → Dashboard).

---

## Arquitectura

El proyecto sigue una arquitectura **MVVM** con separación por capas, inspirada en las recomendaciones de Android Architecture Components:

```
┌─────────────────────────────┐
│      UI (Jetpack Compose)    │  Activities + Composables (iu/)
├─────────────────────────────┤
│         ViewModel            │  Estado de UI, lógica de presentación
├─────────────────────────────┤
│         Repository           │  Única fuente de verdad para cada entidad
├─────────────────┬───────────┤
│   Room (local)  │  Firestore (remoto) │  Persistencia + sincronización
└─────────────────┴───────────┘
```

- **UI**: pantallas construidas 100% con **Jetpack Compose** y Material 3.
- **ViewModel**: expone estado mediante `StateFlow`/`LiveData` y orquesta las operaciones de los repositorios.
- **Repository**: abstrae el acceso a datos (Room) y expone operaciones de sincronización hacia Firebase.
- **Room**: base de datos local (`AppDatabase`) como fuente de datos primaria para la UI (offline-first).
- **Firestore**: fuente de verdad compartida entre dispositivos; los datos se descargan al iniciar la app y luego se escuchan cambios en tiempo real (`FirestoreListeners`).
- **WorkManager / AlarmManager**: tareas en segundo plano para recordatorios y reprogramación de alarmas tras reinicios del dispositivo (`BootReceiver`).

---

## Modelo de datos

| Entidad | Descripción |
|---|---|
| `Sucursal` | Proyecto/obra donde se registra asistencia |
| `Trabajador` | Personal asociado a una sucursal |
| `Asistencia` | Registro de entrada/salida, fecha, horas extra y estado |
| `Encargado` | Usuario con acceso a la app (rol ADMIN/ENCARGADO) |
| `EncargadoSucursal` | Relación N:M entre encargados y sucursales que administran |

Relaciones gestionadas con claves foráneas y `CASCADE` para mantener la integridad referencial en Room.

---

## Stack tecnológico

| Categoría | Tecnología |
|---|---|
| Lenguaje | [Kotlin](https://kotlinlang.org/) |
| UI | [Jetpack Compose](https://developer.android.com/jetpack/compose) + Material 3 |
| Arquitectura | MVVM + Repository Pattern |
| Persistencia local | [Room](https://developer.android.com/training/data-storage/room) |
| Backend / Sync | [Firebase Firestore](https://firebase.google.com/products/firestore) + Firebase Auth |
| Concurrencia | Kotlin Coroutines + Flow |
| Tareas en segundo plano | WorkManager, AlarmManager, BroadcastReceiver |
| Reportes | [iText7](https://itextpdf.com/) (generación de PDF) |
| Build system | Gradle (Kotlin DSL) + Version Catalog |

---

## Estructura del proyecto

```
app/src/main/java/com/jucha/controlasistencia/
├── data/
│   ├── dao/            # Interfaces DAO de Room
│   ├── database/        # AppDatabase (Room)
│   ├── entity/           # Entidades (Sucursal, Trabajador, Asistencia, Encargado...)
│   └── repository/       # Repositorios: puente entre Room y Firestore
├── iu/                   # Pantallas (Compose) organizadas por feature
│   ├── login/
│   ├── sucursal/         # Dashboard, listado y formulario de sucursales
│   ├── trabajador/        # Listado, formulario y asignación de trabajadores
│   ├── asistencia/        # Registro de entrada/salida
│   ├── historial/         # Historial filtrable + exportación PDF
│   └── encargado/         # Administración de encargados
├── viewmodel/            # ViewModels por pantalla
├── sync/                 # FirebaseSyncManager, FirebaseDownloadSync, FirestoreListeners
├── notifications/        # AlarmScheduler, AsistenciaAlarmReceiver, BootReceiver
├── utils/                # SessionManager, PasswordUtils
└── ui/theme/             # Tema centralizado de Compose (colores, tipografía)
```

---

## Puesta en marcha

### Requisitos
- Android Studio (Ladybug o superior)
- JDK 11
- Cuenta de Firebase con un proyecto creado

### Pasos

1. Clonar el repositorio:
   ```bash
   git clone https://github.com/JUCHAuH/ControlAsistencia.git
   ```
2. Agregar el archivo `google-services.json` del proyecto de Firebase en `app/`.
3. Configurar las reglas de Firestore (ver [`FIREBASE_SETUP.md`](FIREBASE_SETUP.md)).
4. Compilar y ejecutar:
   ```bash
   ./gradlew assembleDebug
   ```

---

## Roadmap

- [ ] Autenticación con Firebase Auth (actualmente login propio con hash local)
- [ ] Migración de migraciones destructivas de Room a migraciones versionadas
- [ ] Tests unitarios e instrumentados para ViewModels y repositorios
- [ ] Soporte multi-idioma

---

## Autor

Desarrollado como solución a medida para gestión de asistencia de personal en proyectos/obras.
