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
- Abre la carpeta raíz `SolracPlay/` en CodeAssist o Android Studio; el proyecto raíz incluye el módulo Android ubicado en `android/app/`. También puedes abrir directamente `android/` como proyecto independiente.
- Configuración Gradle: Android Gradle Plugin 8.7.3, Kotlin 2.0.21 y JDK 17. El proyecto requiere Gradle 8.9 o compatible; CodeAssist debe poder descargar/resolver los plugins desde Google Maven y Maven Central.
- La aplicación Android no necesita configurar una URL de backend.
- `server/` y `web/` se mantienen como módulos independientes para desarrollo y expansión futura.

## Estado de desarrollo
Versión de trabajo: **0.17.2** (revisión de privacidad, persistencia y reproducción).

Implementado en esta etapa:
- Servidor Ktor local.
- Búsqueda inicial en Internet Archive, Wikimedia Commons y NASA Image and Video Library.
- Modelos normalizados para películas, series, documentales, episodios, TV y colecciones.
- Los resultados descubiertos se guardan en una base SQLite de catálogo separada de favoritos e historial.
- Inicio muestra recomendaciones personalizadas a partir de favoritos, historial, progreso de episodios y términos de búsqueda normalizados; cada sugerencia explica sus señales y aplica diversidad por género/proveedor.
- El perfil de recomendaciones se procesa exclusivamente en el dispositivo, permite desactivarse y borrar el aprendizaje de búsquedas, sin enviar gustos a servidores externos.
- Búsqueda local con filtros combinables de tipo, año, país y género; el apartado Series consulta TVmaze y guarda los resultados en el catálogo local.
- Resultados con arte de portada y fichas con secciones para sinopsis, créditos, temporadas, episodios y evidencia de fuentes.
- Seguimiento individual por episodio: posición, duración, porcentaje, estado visto/pendiente y fecha de última reproducción.
- Guardado periódico del progreso desde Media3, además de pausa, error y salida del reproductor; la posición se restaura al reabrir el episodio.
- Estante «Continuar viendo» en Inicio y resumen del último episodio visto dentro de la ficha de cada serie.
- Controles para marcar episodios como vistos, pendientes o reiniciar su progreso.
- Fuentes específicas de episodio en SQLite, con la misma validación estricta de HTTPS, licencia, derechos y fecha de revisión.
- Botón «Siguiente episodio» que avanza al siguiente episodio disponible con fuente autorizada.
- Reproducción automática configurable al terminar un episodio, respetando el orden de temporadas y episodios.
- El avance manual también inicia el siguiente episodio; al desactivar la reproducción automática, el reproductor espera al usuario al terminar.
- Base SQLite independiente para catálogo, temporadas, episodios, fuentes con evidencia de derechos y créditos.
- Filtros locales por texto, tipo, año, país, género e idioma.
- Preferencias persistentes de tema, idioma, subtítulos, audio, reproducción y personalización de recomendaciones.
- Temas oscuro, claro y sistema.
- Base SQLite local para historial y favoritos.
- Acción para guardar/quitar favoritos desde la ficha.
- Historial local consultable y opción para borrarlo.
- Favoritos consultables y opción para quitarlos desde el apartado Más.

Pendiente:
- Aplicar el idioma elegido a todos los textos de la interfaz (por ahora la preferencia se guarda, pero la traducción integral está pendiente).
- Vistas completas y gestión del historial/favoritos.
- Ampliar la cobertura de series y episodios con más proveedores y paginación; TVmaze ya aporta temporadas, episodios, sinopsis, duración, fechas y créditos.
- Recomendaciones, filtros y novedades.
- Herramientas editoriales para registrar y revisar fuentes autorizadas de cada episodio y película; el control de derechos ya bloquea fuentes incompletas.
- Ampliar la reproducción a películas y documentales, además de completar las preferencias de subtítulos/audio.

**La compilación y las pruebas en dispositivo se harán cuando completemos la arquitectura y los módulos principales, como se acordó. Esta versión aún no ha sido compilada ni validada en dispositivo.**


## Metadatos enriquecidos (0.5.0)
La ficha Android puede consultar Wikidata a través del servidor Ktor local. El usuario revisa candidatos y confirma cuál corresponde a la obra antes de guardar título original, año, país, géneros y créditos. La procedencia se conserva en SQLite con entidad externa, URL, licencia CC0 y atribución. Estos datos no habilitan reproducción ni sustituyen la revisión individual de derechos.


## Series y episodios (0.6.0)
Las fichas de series pueden buscar candidatos en TVmaze, mostrar sus datos de identificación y permitir importar la serie elegida. La importación guarda temporadas, episodios numerados, sinopsis, duración, fecha de emisión, reparto y equipo de producción en SQLite. Se conservan IDs externos y procedencia TVmaze bajo CC BY-SA 4.0. Los datos de TVmaze son informativos y no habilitan reproducción.


## Seguimiento de episodios (0.7.0)
El catálogo guarda progreso independiente por episodio en SQLite: posición, duración, estado de finalización y última fecha de reproducción. Media3 actualiza el registro periódicamente mientras reproduce y también al pausar, finalizar, producirse un error o cerrar el reproductor. Si la preferencia «Recordar posición de reproducción» está activa, el episodio restaura la última posición guardada.

Inicio incorpora «Continuar viendo» para episodios incompletos. La ficha de serie muestra el último episodio visto y permite marcar un episodio como visto, pendiente o reiniciar su progreso. El progreso se conserva aunque se vuelva a importar la metadata de TVmaze; las fuentes de reproducción de episodios se guardan en una tabla separada y solo se habilitan con evidencia de derechos verificada.

TVmaze continúa siendo un proveedor de metadatos, no de vídeo. Los episodios importados no adquieren automáticamente fuentes reproducibles. La función de reproducción aparece únicamente cuando se registra una fuente HTTPS individual que supera las validaciones de derechos.


## Continuidad de reproducción (0.10.0)
La ficha de una serie ordena los episodios según la temporada y el número de episodio almacenados por el proveedor. Desde el reproductor se puede avanzar manualmente al siguiente episodio que tenga una fuente HTTPS y derechos verificados. La opción «Reproducir siguiente episodio» de Ajustes controla el avance automático al recibir el evento de finalización de Media3. Si está desactivada, el episodio termina sin cambiar al siguiente; el usuario conserva el botón para avanzar manualmente. El siguiente episodio comienza reproduciéndose al avanzar manualmente o por reproducción automática. No se crean URLs ni se infieren permisos: cada episodio debe tener su propia fuente autorizada.


### Administrador de fuentes 0.10.0
La app incluye una pantalla local para registrar fuentes por película o episodio, documentar licencias y atribución, comprobar HTTPS/MIME y mantener bloqueadas las fuentes que no superen la revisión técnica o de derechos. La comprobación técnica no sustituye una autorización legal.


### Supervisión de fuentes 0.10.0
Las fuentes registradas se revisan mediante una tarea periódica de WorkManager cada 24 horas cuando hay conectividad. También se puede iniciar una revisión manual desde el administrador. El estado técnico ONLINE/OFFLINE se conserva en SQLite. Una revisión técnica fallida deshabilita una fuente que estaba habilitada; una revisión exitosa nunca concede derechos ni promociona fuentes pendientes.

Las fuentes sin derechos verificados permanecen visibles como enlaces externos a la página de origen y/o al stream, pero nunca se abren en el reproductor integrado de SolracPlay.


### Descubrimiento inteligente (0.11.0)
Los resultados se ordenan por relevancia textual, se eliminan IDs duplicados y el cliente mantiene bloqueada la reproducción de todo candidato no revisado. La puntuación no representa legalidad ni autorización. Las páginas y pósteres externos deben usar HTTPS. Consulta `docs/SOURCES.md` para la política de fuentes.


### Registro de proveedores (0.12.0)
SolracPlay centraliza sus conectores de descubrimiento en `SourceProviderRegistry`. Cada proveedor declara categoría, endpoint, atribución, límite y política de revisión. El endpoint local `/api/discovery/providers` expone el inventario. Se añade descubrimiento de canales IPTV-org de México, pero sus URLs de stream no se entregan al reproductor. La búsqueda sigue siendo de metadatos: ningún proveedor habilita reproducción automáticamente.


### Centro de proveedores (0.13.0)
Desde Más opciones se pueden activar o pausar los catálogos de descubrimiento, ajustar sus límites y restablecer la configuración. Las preferencias viven en el dispositivo. Estos controles no conceden derechos de reproducción: los elementos encontrados siguen sujetos a revisión individual.


### Diagnóstico de proveedores (0.14.0)
El Centro de proveedores registra las consultas reales de catálogo: estado, latencia, resultados, última actividad, tasa histórica de éxito y último error. El historial se guarda en el dispositivo y se puede borrar. Estos diagnósticos no comprueban ni autorizan streams; solo miden la respuesta de los catálogos de metadatos. La API local expone el resumen en `/api/discovery/diagnostics`.


## Motor inteligente de fuentes (0.15.0)
- Combina relevancia textual con un peso técnico conservador basado en diagnósticos reales de proveedores.
- Solo utiliza historial técnico cuando existen al menos tres consultas registradas; proveedores nuevos o sin muestra suficiente conservan prioridad neutral.
- Deduplica coincidencias entre proveedores por título normalizado, año y tipo; si falta el año, conserva IDs separados para evitar mezclar remakes.
- Cada candidato incluye una explicación breve del orden asignado.
- La puntuación técnica nunca acredita derechos ni compatibilidad de reproducción; todos los candidatos continúan como `REVIEW_REQUIRED` y `playable=false`.
- Versión Android: `versionCode 9`, `versionName 0.15.0`.


## Caché local inteligente (0.16.0)
- Guarda únicamente metadatos de descubrimiento en almacenamiento privado del dispositivo; no guarda streams ni permisos de reproducción.
- Las búsquedas normales usan caché fresca durante 6 horas y conservan copias recuperables hasta 7 días para contingencias de conexión.
- El botón Actualizar fuerza una consulta de red; si falla, la app puede mostrar la copia local disponible y advertir que está desactualizada.
- Mantiene hasta 40 consultas recientes y elimina entradas caducadas.
- Las respuestas recuperadas vuelven a conservar REVIEW_REQUIRED y playable=false.
- Android versionCode 10 / versionName 0.16.0.


## Milestone 0.17.0 — recomendaciones personalizadas locales
- Puntuación explicable basada en favoritos (señal fuerte), historial reciente, tipo, país, idioma, géneros y términos de búsqueda.
- Los términos se normalizan y almacenan localmente; no se conserva la consulta completa ni se envía el perfil a proveedores externos.
- Se excluyen títulos ya presentes en favoritos o historial y se limita la concentración por género/proveedor para dar variedad.
- Cada tarjeta recomendada muestra una razón breve; en un perfil nuevo se ofrece descubrimiento general sin inventar gustos.
- Interruptor para desactivar la personalización y acción para borrar el aprendizaje de búsquedas.
- La puntuación solo ordena metadatos: no altera derechos, licencias, estado ONLINE ni elegibilidad de reproducción.
- Android versionCode 11 / versionName 0.17.0. Compilación y validación en dispositivo siguen pendientes.


## Correcciones de revisión 0.17.1
- Las lecturas de catálogo, recomendaciones e historiales de Inicio se ejecutan fuera del hilo de interfaz.
- La reproducción de películas puede usar una fuente guardada únicamente si tiene derechos verificados, evidencia HTTPS completa y estado de transporte ONLINE.
- Las fuentes de episodios fuera de línea ya no aparecen como candidatas para el avance automático.
- Una fuente que vuelve a estar accesible puede recuperar la elegibilidad técnica solo si conserva derechos verificados y evidencia legal completa; la comprobación de conectividad nunca concede derechos.


Versión Android: versionCode 13 · versionName 0.17.2.


## Correcciones adicionales 0.17.2
- El interruptor de personalización también se aplica a las búsquedas de Películas y Series: cuando está apagado, no se registran nuevos términos.
- Borrar el aprendizaje de búsquedas ya no vuelve a activar la personalización.
- La actualización de metadatos de TVmaze conserva las fuentes manuales de episodios cuyo identificador sigue existiendo; las fuentes de episodios retirados se eliminan junto con ese episodio.
