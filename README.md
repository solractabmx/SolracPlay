# SolracPlay

Plataforma multimedia Android + Web para descubrir y reproducir contenido gratuito de dominio público o con autorización expresa.

## Módulos
- `android/`: aplicación Android Kotlin + Jetpack Compose + Media3.
- `web/`: interfaz Next.js preparada para Vercel.
- `server/`: API Kotlin + Ktor.
- `database/`: esquema SQL inicial.
- `docs/`: arquitectura y contrato API.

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
4. Configura `NEXT_PUBLIC_API_BASE_URL` y `API_BASE_URL` según el entorno.

La API incluye datos demostrativos. Antes de publicar, sustituye las entradas de demostración por registros cuya licencia y URL de reproducción hayan sido verificadas.

## Aviso de derechos
SolracPlay no incluye ni distribuye películas comerciales sin autorización. Solo debe indexar o reproducir archivos de dominio público, contenido propio o contenido cuya licencia permita expresamente su uso.
