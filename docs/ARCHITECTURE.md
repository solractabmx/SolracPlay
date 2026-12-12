# Arquitectura SolracPlay

## Principios
1. Separar catálogo, derechos y fuentes de reproducción.
2. Una ficha de catálogo no implica que exista un video disponible.
3. Activar fuentes solo después de validar licencia, HTTPS, MIME y reproducción.
4. Android y Web consumen la misma API Ktor.
5. La autenticación y sincronización multiusuario se incorporarán con migraciones y almacenamiento seguro.

## Componentes
- Android: Kotlin, Jetpack Compose, Media3.
- Web: Next.js 15, React 19, TypeScript, Vercel.
- API: Kotlin, Ktor 3, JSON.
- Datos: PostgreSQL en despliegue; Room/SQLite para caché local Android.

## Próximas etapas
- Fuentes legales verificadas.
- Persistencia PostgreSQL y panel editorial.
- Reproductores Media3 y web.
- Usuarios, perfiles, favoritos e historial.
- EPG y listas M3U autorizadas.
- CI para APK debug/release y despliegue web.
