# SolracPlay

**SolracPlay es una plataforma gratuita para descubrir y ver películas, series, documentales y televisión en directo**, sin suscripciones, membresías ni pagos para acceder al catálogo.

La función principal es la reproducción en línea. La descarga, cuando una licencia la permita y exista una razón válida para ofrecerla, será una opción secundaria y no el centro del producto.

## Principios del producto
- Ver contenido gratis, sin crear una suscripción ni pagar una membresía.
- Priorizar reproducción en streaming en Android y Web.
- Reunir fuentes abiertas, dominio público, contenido propio y proveedores con autorización expresa.
- No confundir “encontrado en Internet” o “gratis para ver” con permiso de retransmisión.
- Mostrar atribución y condiciones de licencia cuando correspondan.
- No bloquear el catálogo detrás de planes premium ni introducir pagos para reproducir.
- Mantener descargas como función secundaria, desactivada por defecto y solo cuando los derechos lo permitan.

## Módulos
- `android/`: aplicación Android Kotlin + Jetpack Compose + Media3.
- `web/`: interfaz Next.js preparada para Vercel.
- `server/`: API Kotlin + Ktor.
- `database/`: esquema SQL inicial.
- `docs/`: arquitectura, fuentes y contrato API.

## Requisitos
- JDK 17
- Android SDK (compileSdk 35)
- Node.js 20+
- Gradle 8.10+
- PostgreSQL (opcional para despliegue; el primer prototipo usa datos de demostración)

## Desarrollo
1. Ejecuta el servidor desde `server/` con `./gradlew run`.
2. Ejecuta la web desde `web/` con `npm install && npm run dev`.
3. Abre `android/` en Android Studio o CodeAssist y sincroniza Gradle.
4. Configura `API_BASE_URL` para que web y Android consulten el servidor correcto.

La API incluye datos demostrativos. Antes de publicar, sustituye las entradas de demostración por registros cuya licencia y URL de reproducción hayan sido verificadas.

## Aviso de derechos
SolracPlay no incluye ni distribuye películas comerciales sin autorización. Solo debe indexar o reproducir archivos de dominio público, contenido propio o contenido cuya licencia o autorización permita expresamente el uso previsto.
