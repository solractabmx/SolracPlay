# SolracPlay

**SolracPlay es una plataforma gratuita para descubrir y reproducir películas, series, documentales y televisión**, sin registro de usuario ni suscripciones.

La prioridad es encontrar contenido disponible legalmente, mostrar su información y ofrecer fuentes de reproducción. La descarga será secundaria y solo se habilitará cuando los derechos lo permitan.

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
- `android/app/.../data/`: biblioteca local SQLite para historial y favoritos.
- `android/app/.../catalog/`: modelos unificados y base SQLite independiente para títulos, temporadas, episodios, fuentes y créditos.
- `android/app/.../settings/`: preferencias locales de idioma, tema y reproducción.
- `server/`: backend Ktor independiente para desarrollo o futuras instalaciones; no es requisito para la aplicación Android local.
- `web/`: interfaz web experimental.
- `database/`: esquema inicial para una futura sincronización opcional.
- `docs/`: arquitectura, API, fuentes y políticas.

## Arquitectura Android
La aplicación arranca una instancia Ktor CIO dentro de su propio proceso y expone una API privada en `localhost:8787`. La API no se publica en la red local. El cliente Android consulta esa API interna; el servidor consulta proveedores externos únicamente cuando el usuario busca.

Los vídeos compatibles se reproducen directamente desde la fuente con Media3. Ktor no retransmite el vídeo ni duplica el consumo de ancho de banda.

Las preferencias, historial y favoritos se guardan localmente. No se necesita Firebase, Supabase, PostgreSQL ni un hosting para las funciones Android principales.

## Fuentes y derechos
Internet Archive, Wikimedia Commons y NASA Image and Video Library se consultan como catálogos de metadatos. Los resultados se marcan `REVIEW_REQUIRED`: encontrar un archivo o una licencia en un catálogo no demuestra por sí solo que la reproducción prevista esté autorizada. La reproducción permanece deshabilitada hasta implementar la verificación por elemento.

## Desarrollo
- Abre `android/` en Android Studio o CodeAssist y sincroniza Gradle.
- La aplicación Android no necesita configurar una URL de backend.
- `server/` y `web/` se mantienen como módulos independientes para desarrollo y expansión futura.

## Estado de desarrollo
Versión de trabajo de la interfaz: **0.3.0**. La arquitectura de catálogo 0.4.0 está en desarrollo.

Implementado en esta etapa:
- Servidor Ktor local.
- Búsqueda inicial en Internet Archive, Wikimedia Commons y NASA Image and Video Library.
- Modelos normalizados para películas, series, documentales, episodios, TV y colecciones.
- Base SQLite independiente para catálogo, temporadas, episodios, fuentes con evidencia de derechos y créditos.
- Filtros locales por texto, tipo, año, país, género e idioma.
- Preferencias persistentes de tema, idioma, subtítulos, audio y reproducción.
- Temas oscuro, claro y sistema.
- Base SQLite local para historial y favoritos.
- Acción para guardar/quitar favoritos desde la ficha.
- Historial local consultable y opción para borrarlo.
- Favoritos consultables y opción para quitarlos desde el apartado Más.

Pendiente:
- Aplicar el idioma elegido a todos los textos de la interfaz (por ahora la preferencia se guarda, pero la traducción integral está pendiente).
- Vistas completas y gestión del historial/favoritos.
- Conectar la nueva base de catálogo con la interfaz y los adaptadores de proveedores.
- Recomendaciones, filtros y novedades.
- Verificación de derechos por elemento y fuentes reproducibles.
- Reproductor conectado a fuentes verificadas y preferencias de subtítulos/audio.

**La compilación y las pruebas en dispositivo se harán cuando completemos la arquitectura y los módulos principales, como se acordó.**
