# Registro de Decisiones Arquitectónicas (ADR) — Nodes Android

Este documento registra las decisiones arquitectónicas clave que definen la estructura actual de `nodes-android-nativo`.

---

## ADR-001: Arquitectura por Capas (Feature-First + Domain/Data/Core) con MVVM y UDF

### Contexto
La implementación inicial concentraba responsabilidades heterogéneas en un `NodesViewModel` monolítico (~680 líneas), mezclaba DTOs de Firestore con `UiState` en `data/model/Models.kt` (generando dependencias circulares entre `data` y `features`), y dejaba lógica compleja de edición dentro de Composables (`NoteEditorScreen` de ~760 líneas).

### Decisión
Adoptar una arquitectura **MVVM + Unidirectional Data Flow (UDF)** organizada en paquetes *feature-first* con separación estricta de capas:
- **`domain/`**: modelos puros e inmutables (`Node`, `NodeEntry`, `ChecklistItem`, `UserProfile`, `AppSettings`), interfaces de repositorio y validadores en Kotlin puro (`AuthValidator`). Sin dependencias de Android ni Firebase.
- **`data/`**: DTOs de Firestore (`data/remote/dto/`), `FirebaseStorageDataSource`, `SettingsDataStore` y repositorios concretos que implementan los contratos de `domain/repository/`. Las excepciones del SDK de Firebase se mapean a `AppError` en esta capa.
- **`core/`**:
  - `core/common/`: `UiText`, `AppError`, `DateFormatters`.
  - `core/designsystem/`: tema Edge-to-Edge, animaciones y componentes UI reutilizables.
  - `core/platform/`: adaptadores del framework Android (`ImageCompressor`, `MediaStorageSaver`, `ReminderAlarmScheduler`, `NotificationHelper`, `LocaleHelper`).
  - `core/navigation/`: grafo único Type-Safe, `NodesAppState` y `NodesBottomBar`.
- **`feature/`**: cada pantalla sigue el contrato `*Contract.kt` (`UiState`, `Action`, `Effect`) + `@HiltViewModel` + `*Route`/`*Screen` (Composable stateless).
- **`system/`**: `NodesMessagingService`, `ReminderReceiver` y `BootReceiver` anotados con `@AndroidEntryPoint`.

### Consecuencias
- Los ViewModels no importan `Context`, `Uri`, `Bitmap` ni `com.google.firebase.*`, habilitando tests unitarios rápidos en JVM con fakes de repositorio.
- Cada pantalla `*Screen` es stateless, previewable y desacoplada de `NavController`.

---

## ADR-002: Sistema de Navegación Único y Type-Safe (`Navigation Compose` + `kotlinx.serialization`)

### Contexto
Existían dos `NavHost` y dos `NavController` anidados (`AppNavigation` → `ContentNavigation`), rutas basadas en strings mágicos, colisión de la ruta `"home"`, hasta tres `Scaffold` anidados, visibilidad errónea de la barra inferior en pantallas de detalle y deep links de notificaciones que rompían el back stack.

### Decisión
- Consolidar toda la app en un **único `NavHost`** (`NodesNavHost`) controlado por **`NodesAppState`**.
- Definir todas las rutas como objetos/clases `@Serializable` (`SplashRoute`, `AuthGraph`, `LoginRoute`, `SignUpRoute`, `MainGraph`, `HomeRoute`, `NodesGraph`, `NodesListRoute(initialAction)`, `NodeChatRoute(nodeId)`, `NodeInfoRoute(nodeId)`, `NoteEditorRoute(nodeId, entryId?)`, `SettingsRoute`).
- Mostrar `NodesBottomBar` exclusivamente en los 3 destinos top-level (`HomeRoute`, `NodesListRoute`, `SettingsRoute`) con transiciones *crossfade*, y usar transiciones jerárquicas *slide + fade* en pantallas de detalle (`NodeChat`, `NodeInfo`, `NoteEditor`, `SignUp`).
- Construir un back stack sintético limpio (`HomeRoute` → `NodesListRoute` → `NodeChatRoute`) al abrir la app desde una notificación push o recordatorio (`MainActivity` → `AppDeepLink` → `NodesAppState`).
- Eliminar el paso de `NavController` a pantallas y componentes leaf; los eventos de navegación suben como lambdas hasta `*Navigation.kt`.

### Consecuencias
- Validación de rutas y argumentos en tiempo de compilación (`savedStateHandle.toRoute<...>()`).
- Los ViewModels de detalle (`NodeChatViewModel`, `NodeInfoViewModel`, `NoteEditorViewModel`) quedan estrictamente scoped al `NavBackStackEntry`, cancelando listeners de Firestore en `onCleared()` sin fugas de estado entre nodos.

---

## ADR-003: Inyección de Dependencias con Hilt + KSP sobre AGP 9

### Contexto
Las factories manuales (`NodesViewModelFactory`, `UserViewModelFactory`, etc.) se instanciaban dentro de la composición, creando repositorios descartables en cada recomposición, y los componentes de sistema (`BootReceiver`, `ReminderReceiver`, `FirebaseMessagingService`) accedían a singletons estáticos de Firebase directamente.

### Decisión
- Adoptar **Hilt `2.59.2`** con **KSP (`2.2.10-2.0.2`)** y **`hilt-navigation-compose` (`1.3.0`)** (evitando `kapt`, incompatible con AGP 9).
- Centralizar las provisiones en `di/` (`FirebaseModule`, `RepositoryModule`, `PlatformModule`, `DispatchersModule`).
- Anotar `NodesApplication` con `@HiltAndroidApp`, `MainActivity` y los componentes de `system/` con `@AndroidEntryPoint`, y todos los ViewModels con `@HiltViewModel`.

### Consecuencias
- Eliminación completa de `ViewModelProvider.Factory` manuales.
- `BootReceiver` y `ReminderReceiver` reciben sus dependencias por inyección y operan con `goAsync()` en `@IoDispatcher` sin bloquear el hilo principal.

---

## ADR-004: Fuente Única de Verdad (SSOT) para el Perfil de Usuario

### Contexto
`AuthViewModel` y `UserViewModel` mantenían copias separadas e independientes de `UserProfile`. Al editar el nombre o la foto en Configuración, `Home` y el chat seguían mostrando datos obsoletos hasta reiniciar la aplicación.

### Decisión
- Exponer `UserRepository.observeUserProfile(uid): Flow<UserProfile?>` respaldado por un snapshot listener de Firestore.
- Eliminar `UserViewModel` e integrar la edición de perfil en `SettingsViewModel`.
- `HomeViewModel`, `SettingsViewModel`, `NodeChatViewModel`, `NodeInfoViewModel` y `NoteEditorViewModel` observan el mismo perfil reactivo.

### Consecuencias
- Cualquier actualización de nombre, foto o usuarios bloqueados se propaga inmediatamente a todas las pantallas activas.

---

## ADR-005: Feedback al Usuario con Material 3 `SnackbarHost` Raíz

### Contexto
`ToastHelper` inflaba una vista XML personalizada (`custom_toast.xml`) mediante `Toast.view`, API deprecada y restringida por Android desde API 31+.

### Decisión
- Eliminar `ToastHelper`, `custom_toast.xml` y `toast_background.xml`.
- Gestionar un único `SnackbarHostState` dentro de `NodesAppState` montado en el `Scaffold` raíz de `NodesApp`.
- Los ViewModels emiten eventos efímeros (`Channel<Effect>`) que las rutas muestran mediante `onShowSnackbar`.

### Consecuencias
- Cumplimiento con Material 3 y UDF; los mensajes de confirmación sobreviven a transiciones de navegación (por ejemplo, al eliminar una nota o salir de un nodo).

---

## ADR-006: Compatibilidad Retroactiva con Producción (Firestore, DataStore y R8)

### Contexto
La aplicación ya cuenta con datos reales en Firestore y usuarios con preferencias persistidas en DataStore y accesos directos creados por el launcher.

### Decisión
- Conservar el paquete `com.maxigimenez.nodes.app` para `MainActivity` y `NodesApplication`.
- Mantener los nombres exactos de colecciones y campos de Firestore (`workspaces`, `entries`, `users`, `reports`, `workspacePicture`, `isChecked`) en `data/remote/dto/`.
- `AppTheme.fromStorage` y `AppLanguage.fromStorage` leen tanto las claves normalizadas nuevas (`light`/`dark`/`system`, `es`/`en`/`pt`) como los valores heredados en español (`Claro`/`Oscuro`/`Inglés`/`Portugués`).
- Actualizar `proguard-rules.pro` para preservar `data.remote.dto.**` y los serializers generados por `kotlinx.serialization` en builds Release minificados con R8.
