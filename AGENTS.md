# PawlyApp

Aplicación Android universitaria para el cuidado de perros. El único módulo Gradle es `:app`. Usa Kotlin, Jetpack Compose con Material 3, Navigation Compose, corrutinas y MVVM. La configuración y las versiones vigentes están en `app/build.gradle.kts`, `gradle/libs.versions.toml` y los archivos del wrapper.

## Organización

- `app/src/main/java/com/example/pawlyapp/MainActivity.kt` inicia Compose y aplica el tema. `ui/navigation` contiene los grafos de entrada y navegación inferior.
- `ui/<funcionalidad>` agrupa vistas Compose, modelos y ViewModels. Coloca persistencia e integración en paquetes de datos, almacenamiento o red dentro de la funcionalidad. `common` contiene infraestructura compartida.
- `ui/theme` centraliza la paleta y la tipografía. `ui/components` contiene componentes reutilizables. Los recursos Android están en `app/src/main/res`.
- Las pruebas unitarias viven en `app/src/test` y las instrumentadas en `app/src/androidTest`.

## Funcionalidades

- Onboarding, autenticación y preferencias de sesión con opción biométrica.
- Inicio con consejos y paseos locales y remotos. Explorar consulta un catálogo de razas desde un Gist.
- Tracker registra paseos con ubicación y sensor de pasos mediante un servicio en primer plano. Inicio reutiliza su almacenamiento local.
- Salud usa un perfil local por cuenta, cartilla con fotos y PDF, vacunas programadas o aplicadas, desparasitaciones, historial y próximos vencimientos en pantalla. La edad y el peso se guardan con su unidad y el lector conserva los perfiles guardados con el formato anterior. Las firmas manuscritas de vacunas aplicadas y los documentos se guardan en el almacenamiento privado de Android.
- Salud sincroniza el expediente de Android con BDpawlyapp mediante **Salud → Sincronizar Salud**. Solo aparece con Cuenta Pawly y requiere elegir explícitamente una mascota de esa identidad. Después de la primera sincronización, el perfil local queda vinculado a esa mascota. Las cuentas del acceso anterior conservan su almacenamiento por separado.
- La copia incluye vacunas, desparasitaciones, documentos y firmas manuscritas. Se guarda como un ZIP privado asociado a la mascota y versionado mediante el SHA-256 del archivo. Si el teléfono y el servidor cambian desde la última sincronización, la app conserva ambos y muestra el conflicto. El flujo actual es manual y admite un expediente activo por cuenta de Android. La cartilla histórica del backend y Pawly Web conservan sus contratos existentes. Los ZIP no se publican en Dog ID.

## Convenciones y colaboración

- Lee `git status --short --branch` y los cambios locales antes de editar. Conserva el trabajo sin confirmar, incluidos los cambios en el índice.
- Conserva el diseño de paquetes y las rutas existentes. Reutiliza servicios y componentes. Evita refactorizaciones ajenas a la tarea y dependencias que la plataforma ya cubre.
- Expón el estado del ViewModel como `StateFlow` de solo lectura y mantén la lógica de persistencia fuera de los composables. Usa el tema para los colores. Mantén los textos de las funcionalidades nuevas en español.
- Usa fuentes de datos reales cuando existan. Documenta las integraciones pendientes. Mantén claves y credenciales fuera del código y de Git.
- Respeta las ramas del equipo. Para Salud se usa `health`. F07 y F10 se pueden desarrollar en ramas independientes después de validar Salud.
- Ejecuta `./gradlew :app:assembleDebug :app:testDebugUnitTest` (en Windows, `.\gradlew.bat`) y verifica los flujos en emulador con `:app:connectedDebugAndroidTest`. Informa el resultado, las limitaciones y los archivos tocados en español.
- Espera la aprobación explícita del usuario después de sus pruebas para hacer commits, push o merges.
