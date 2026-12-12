# Arquitectura SolracPlay

## Principios
- Separar metadatos, derechos y fuentes de reproducción.
- Una ficha de catálogo no implica que exista un video reproducible.
- Activar una fuente solo tras verificar licencia, HTTPS, MIME y reproducción.
- Android y Web consumen la misma API Ktor.
- No incluir streams comerciales no autorizados ni enlaces de origen dudoso.

## Componentes
- Android: Kotlin, Jetpack Compose, Media3.
- Web: Next.js, React, TypeScript, Vercel.
- API: Kotlin, Ktor, JSON.
- Persistencia: PostgreSQL en servidor y Room/SQLite para caché local.
- Playback: Media3 en Android; reproductor HTML5/HLS compatible en web.

## Etapas
1. Base multiplataforma y API.
2. Catálogo y filtros.
3. Reproductores y control de fuentes.
4. Series, temporadas y episodios.
5. TV autorizada y EPG.
6. Perfiles, favoritos e historial.
7. Sincronización, panel administrativo y seguridad.
8. Pruebas integrales, compilación y despliegue.
