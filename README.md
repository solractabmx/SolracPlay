# SolracPlay

**SolracPlay es una plataforma gratuita para descubrir y reproducir películas, series, documentales y televisión**, sin registro de usuario ni suscripciones.

La prioridad es encontrar contenido disponible legalmente, mostrar su información y ofrecer las fuentes de reproducción. La descarga será secundaria y solo se habilitará cuando los derechos lo permitan.

## Principios
- Sin registro, cuenta central ni suscripción.
- Reproducción dentro de la aplicación Android.
- Priorizar dominio público, licencias abiertas y proveedores autorizados.
- Mostrar procedencia, licencia y atribución.
- No asumir que un enlace público concede derechos de reproducción o retransmisión.
- La aplicación no aloja ni redistribuye copias de contenido ajeno.

## Módulos
- `android/`: Kotlin, Jetpack Compose y Media3.
- `android/app/.../server/`: servidor Ktor integrado y descubrimiento de metadatos desde el dispositivo.
- `server/`: backend Ktor independiente para desarrollo o futuras instalaciones; no es requisito para la aplicación Android local.
- `web/`: interfaz web experimental.
- `database/`: esquema inicial para una futura sincronización opcional.
- `docs/`: arquitectura, API, fuentes y políticas.

## Arquitectura Android
La aplicación arranca una instancia Ktor CIO dentro de su propio proceso y expone una API privada en `localhost:8787`. La API no se publica en la red local. El cliente Android consulta esa API interna; el servidor consulta proveedores externos únicamente cuando el usuario busca.

Los vídeos compatibles se reproducen directamente desde la fuente con Media3. Ktor no retransmite el vídeo ni duplica el consumo de ancho de banda.

La información de preferencias, historial, favoritos y caché se almacenará localmente con Room/SQLite en las siguientes etapas. No se necesita Firebase, Supabase, PostgreSQL ni un hosting para las funciones Android principales.

## Fuentes y derechos
Internet Archive y Wikimedia Commons se consultan inicialmente como catálogos de metadatos. Los resultados se marcan `REVIEW_REQUIRED`: encontrar un archivo o una licencia en un catálogo no demuestra por sí solo que la reproducción prevista esté autorizada. La reproducción permanece deshabilitada hasta implementar la verificación por elemento.

## Desarrollo
- Abre `android/` en Android Studio o CodeAssist y sincroniza Gradle.
- La aplicación Android no necesita configurar una URL de backend.
- `server/` y `web/` se mantienen como módulos independientes para desarrollo y expansión futura.

## Estado
La integración inicial del servidor Ktor local está implementada en el repositorio. **Aún requiere sincronización y compilación en Android/CodeAssist y pruebas en un dispositivo real** antes de considerarse validada.
