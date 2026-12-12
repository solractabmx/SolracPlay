# Arquitectura SolracPlay

## Objetivo del producto
SolracPlay es una plataforma gratuita, streaming-first, para ver contenido audiovisual sin suscripciones ni membresías. La descarga no es una función central: solo podrá ofrecerse como opción secundaria cuando los permisos del contenido lo permitan.

## Principios
- Reproducción en línea como flujo principal.
- Acceso gratuito al catálogo; no implementar paywalls, suscripciones ni pagos por reproducción.
- Separar metadatos, derechos y fuentes de reproducción.
- Una ficha de catálogo no implica que exista un video reproducible.
- Activar una fuente solo tras verificar derechos, HTTPS, MIME y disponibilidad.
- Mostrar atribución y licencia cuando sean necesarias.
- Android y Web consumen la misma API Ktor.
- No incluir streams comerciales no autorizados ni enlaces de origen dudoso.

## Experiencia principal
1. Abrir la app o web y explorar contenido gratuito.
2. Buscar por título, género, país, idioma o tipo.
3. Abrir la ficha con sinopsis, idioma, subtítulos, fuente y licencia.
4. Reproducir en línea con controles, selección de audio y subtítulos cuando estén disponibles.
5. Continuar viendo desde el historial y guardar favoritos, sin necesidad de suscripción.

## Componentes
- Android: Kotlin, Jetpack Compose, Media3.
- Web: Next.js, React, TypeScript.
- API: Kotlin, Ktor, JSON.
- Persistencia: PostgreSQL en servidor y Room/SQLite para caché local.
- Playback: Media3 en Android; reproductor HTML5/HLS compatible en web.
- Source Engine: adaptadores por proveedor, normalización de metadatos y revisión de derechos.

## Etapas priorizadas
1. Catálogo unificado y búsqueda de fuentes gratuitas.
2. Reproductor estable en Android y Web.
3. Adaptadores de catálogos abiertos y validación de derechos.
4. IPTV autorizada, M3U/EPG y canales en directo.
5. Series, temporadas, episodios, audio y subtítulos.
6. Favoritos, historial y continuar viendo.
7. Panel editorial para revisar fuentes y derechos.
8. Descarga opcional solo para contenidos que lo permitan.
9. Pruebas integrales, compilación y despliegue.
