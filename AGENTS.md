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
- Dog ID (F07) está en **Perfil → Placa QR**. Consulta las mascotas propias en BDpawlyapp, guarda la configuración autenticada y presenta la ficha pública `/p/{public_id}`. El UUID v4 es persistente e independiente de los datos locales de Salud. La ficha solo muestra los datos autorizados. La placa PNG con ZXing se puede guardar o compartir para una ficha con origen HTTPS público.
- **Cuenta Pawly** usa el login real de [BDpawlyapp](https://github.com/Beca1804/BDpawlyapp). Android guarda el token cifrado y llama al logout para revocarlo en Redis. **Acceso anterior** conserva el REST y su biometría como identidad separada. Los perfiles locales de Salud usan espacios distintos por identidad.
- En Debug la API GraphQL predeterminada es `http://10.0.2.2:4000/`. Dog ID permite abrir la ficha y previsualizar el QR local. Configura `PAWLY_GRAPHQL_URL` en `local.properties` para otro origen. Release requiere HTTPS. En Pawly Web configura `VITE_PREVIEW=false` y `VITE_API_URL=http://localhost:4000/` en desarrollo para usar los mismos usuarios y mascotas. La API usa `PAWLY_PUBLIC_URL` para emitir enlaces HTTPS aptos para exportación y uso fuera del emulador.
- **Perfil → Mis mascotas** permite registrar mascotas con Cuenta Pawly usando las razas de BDpawlyapp y la autorización RBAC del servidor. La mascota guardada queda disponible en F07, F10 y Salud.
- **Perfil → Alertas de extravío** guarda el consentimiento por cuenta. La bandeja muestra avisos activos de otras cuentas emitidos desde la activación del consentimiento. Cuando Android lo permite, una consulta periódica con red emite notificaciones del canal de extravío. El periodo mínimo es de 15 minutos y Android puede aplazar la ejecución. Tracker y F10 tienen sus propios canales.
- Salud sincroniza el expediente de Android con BDpawlyapp mediante **Salud → Sincronizar Salud**. Solo aparece con Cuenta Pawly y requiere elegir explícitamente una mascota de esa identidad. Después de la primera sincronización, el perfil local queda vinculado a esa mascota. Las cuentas del acceso anterior conservan su almacenamiento por separado.
- La copia incluye vacunas, desparasitaciones, documentos y firmas manuscritas. Se guarda como un ZIP privado asociado a la mascota y versionado mediante el SHA-256 del archivo. Si el teléfono y el servidor cambian desde la última sincronización, la app conserva ambos y muestra el conflicto. El flujo actual es manual y admite un expediente activo por cuenta de Android. La cartilla histórica del backend y Pawly Web conservan sus contratos existentes. Los ZIP no se publican en Dog ID.
- F10 está en **Paseo → Recordatorios de paseo**. Con Cuenta Pawly consulta las mascotas propias en BDpawlyapp. El acceso anterior conserva el perfil local guardado en Salud. Los avisos ya programados funcionan sin conexión. AlarmManager programa la siguiente ocurrencia y los aplazamientos. El receptor reconstruye las alarmas al reiniciar, actualizar la app, cambiar la hora o conceder alarmas exactas. Si el permiso exacto está desactivado, Android puede retrasar el aviso.
- **Términos y condiciones** y **Aviso de privacidad** se leen de BDpawlyapp con la consulta pública `documentoLegal` (colección `documentos_legales` de MongoDB). La pantalla reutilizable `ui/legal` se abre desde Registro, antes de iniciar sesión, y desde Perfil. No hay copia local del texto.
- El canal `walk_reminders` pertenece a los recordatorios locales de paseo. **Ya lo paseé** guarda un registro manual sin métricas de GPS en el almacenamiento de Tracker, una vez por ocurrencia. **Posponer 30 min** conserva la ocurrencia original. F10 funciona con las API del sistema Android, incluidos dispositivos Huawei con Android compatible.

## Convenciones y colaboración

- Lee `git status --short --branch` y los cambios locales antes de editar. Conserva el trabajo sin confirmar, incluidos los cambios en el índice.
- Conserva el diseño de paquetes y las rutas existentes. Reutiliza servicios y componentes. Evita refactorizaciones ajenas a la tarea y dependencias que la plataforma ya cubre.
- Expón el estado del ViewModel como `StateFlow` de solo lectura y mantén la lógica de persistencia fuera de los composables. Usa el tema para los colores. Mantén los textos de las funcionalidades nuevas en español.
- Usa fuentes de datos reales cuando existan. Documenta las integraciones pendientes. Mantén claves y credenciales fuera del código y de Git.
- Respeta las ramas del equipo. Para Salud se usa `health`. `feature/f07-dog-id` y `feature/f10-walk-reminders` parten de la versión aprobada de Salud. Valida F07 antes de implementar F10.
- Ejecuta `./gradlew :app:assembleDebug :app:testDebugUnitTest` (en Windows, `.\gradlew.bat`) y verifica los flujos en emulador con `:app:connectedDebugAndroidTest`. Informa el resultado, las limitaciones y los archivos tocados en español.
- Espera la aprobación explícita del usuario después de sus pruebas para hacer commits, push o merges.
