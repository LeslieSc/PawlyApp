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
- La sincronización de Salud depende del contrato de backend y de identificadores de mascotas reales. Dog ID (F07) se desarrolla en su propia rama. Las alertas remotas de extravío requieren un transporte de backend y destinatarios con consentimiento.
- F10 está en **Paseo → Recordatorios de paseo**. Con Cuenta Pawly consulta las mascotas propias en BDpawlyapp. El acceso anterior conserva el perfil local guardado en Salud. Los avisos ya programados funcionan sin conexión. AlarmManager programa la siguiente ocurrencia y los aplazamientos. El receptor reconstruye las alarmas al reiniciar, actualizar la app, cambiar la hora o conceder alarmas exactas. Si el permiso exacto está desactivado, Android puede retrasar el aviso.
- El canal `walk_reminders` pertenece a los recordatorios locales de paseo. **Ya lo paseé** guarda un registro manual sin métricas de GPS en el almacenamiento de Tracker, una vez por ocurrencia. **Posponer 30 min** conserva la ocurrencia original. F10 funciona con las API del sistema Android, incluidos dispositivos Huawei con Android compatible.

## Convenciones y colaboración

- Lee `git status --short --branch` y los cambios locales antes de editar. Conserva el trabajo sin confirmar, incluidos los cambios en el índice.
- Conserva el diseño de paquetes y las rutas existentes. Reutiliza servicios y componentes. Evita refactorizaciones ajenas a la tarea y dependencias que la plataforma ya cubre.
- Expón el estado del ViewModel como `StateFlow` de solo lectura y mantén la lógica de persistencia fuera de los composables. Usa el tema para los colores. Mantén los textos de las funcionalidades nuevas en español.
- Usa fuentes de datos reales cuando existan. Documenta las integraciones pendientes. Mantén claves y credenciales fuera del código y de Git.
- Respeta las ramas del equipo. Para Salud se usa `health`. F07 y F10 se pueden desarrollar en ramas independientes después de validar Salud.
- Ejecuta `./gradlew :app:assembleDebug :app:testDebugUnitTest` (en Windows, `.\gradlew.bat`) y verifica los flujos en emulador con `:app:connectedDebugAndroidTest`. Informa el resultado, las limitaciones y los archivos tocados en español.
- Espera la aprobación explícita del usuario después de sus pruebas para hacer commits, push o merges.
