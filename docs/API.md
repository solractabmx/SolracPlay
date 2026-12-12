# API local de SolracPlay

Base URL Android: `http://localhost:8787` (solo loopback; no se expone a la red local).

## Estado
- `GET /` — información básica del servicio.
- `GET /api/health` — estado del servicio y versión.

## Descubrimiento audiovisual
- `GET /api/discovery/search?q=big%20buck%20bunny&limit=20` — consulta catálogos audiovisuales abiertos.
- La respuesta contiene `results`, `providersSearched` y `warnings`.
- Los resultados conservan proveedor, identificador, título, descripción, año, idioma/país cuando existen, página original, licencia, atribución y estado de derechos.

## Enriquecimiento de metadatos
- `GET /api/metadata/search?q=Metropolis&limit=5` — busca coincidencias en Wikidata y devuelve candidatos con datos descriptivos.
- Campos disponibles: `entityId`, `label`, `description`, `matchScore`, `metadata.originalTitle`, `metadata.releaseDate`, `metadata.genres`, `metadata.countries`, `metadata.cast` y `metadata.directors`.
- La API incluye la entidad de origen, atribución y licencia CC0 1.0.
- La caché del proceso tiene una duración de 12 horas. Es memoria local temporal: se vacía cuando Android termina el proceso.
- Se limita la consulta a 8 candidatos, se serializan las peticiones a Wikidata y se aplican límites de tamaño y tiempo de espera.
- La ficha Android presenta candidatos y requiere confirmación manual antes de aplicar los metadatos.

## Derechos y reproducción
Los metadatos no son evidencia de derechos. Una coincidencia en Wikidata no añade streams, no modifica licencias de contenido y no marca fuentes como reproducibles. Todo resultado externo sigue sujeto a revisión individual.

La reproducción solo se habilitará para una fuente individual con derechos verificados, URL HTTPS compatible y evidencia de autorización. La descarga es secundaria y depende de los permisos específicos del contenido.


## Integración en la ficha Android
La pantalla de detalle permite buscar candidatos de Wikidata, revisar sus datos y confirmar manualmente uno. Al aceptarlo, guarda los campos descriptivos, créditos y la procedencia de metadatos en SQLite. La tabla de procedencia conserva proveedor, ID externo, URL de entidad, licencia CC0, atribución y fecha de recuperación. La migración de catálogo v1 a v2 crea esta tabla sin borrar títulos ni relaciones existentes.


## Series y episodios (TVmaze)
- `GET /api/series/search?q=The%20Office&limit=6` — devuelve candidatos de series con ID TVmaze, nombre, sinopsis, estreno, estado, idioma, país, géneros, imagen y URL oficial. El buscador de la pestaña Series usa este endpoint.
- `GET /api/series/details?id=1` — devuelve ficha, temporadas, episodios, reparto y equipo de producción de una serie elegida.
- Los resultados se consultan en TVmaze y se presentan para selección manual; la aplicación no toma automáticamente una coincidencia ambigua.
- La importación Android guarda IDs TVmaze estables en las relaciones de temporada y episodio, junto con los enlaces de cada episodio.
- Se conserva la atribución y la licencia CC BY-SA 4.0 en la tabla de procedencia del catálogo.
- La caché local en memoria dura 6 horas; las peticiones se serializan, se limita el tamaño de respuesta y se realiza un único reintento breve ante HTTP 429.
- TVmaze aporta metadatos de programación, no URLs de reproducción ni autorización para retransmitir contenido.


## Seguimiento de reproducción (0.7.0)
El seguimiento de episodios es local a SQLite y no agrega endpoints HTTP:
- `episode_playback_progress` conserva ID de episodio, ID de serie, posición en milisegundos, duración, finalización y fecha de última reproducción.
- Los IDs de episodio son los IDs externos estables de TVmaze. La tabla no tiene clave foránea hacia `catalog_episodes`, por lo que la actualización de temporadas y episodios no borra el progreso.
- `catalog_episode_sources` guarda fuentes específicas de episodio. Solo se marca `playable=1` cuando la fuente aporta página HTTPS, licencia HTTPS, stream HTTPS, estado de derechos verificado y fecha de revisión.
- Media3 guarda checkpoints cada 15 segundos mientras reproduce y al pausar, terminar, fallar o cerrar el reproductor. La restauración depende de la preferencia local de recordar posición.
- La pantalla Inicio lee el progreso local para construir la estantería «Continuar viendo». La ficha de serie muestra el último episodio visto y permite actualizar manualmente el estado.


## Continuidad de episodios (0.8.0)
No se agregan endpoints HTTP: la cola de episodios se construye desde las temporadas y episodios ya guardados en SQLite. La navegación respeta los números explícitos del proveedor y busca el siguiente episodio con una fuente individual marcada como reproducible después de validar HTTPS, URL de licencia, estado de derechos y fecha de revisión. Media3 notifica la finalización del episodio; la preferencia local `auto_play_next` decide si se avanza automáticamente. Si está desactivada, el usuario puede avanzar manualmente desde el botón «Siguiente episodio». El siguiente elemento se reproduce al seleccionarlo, tanto manualmente como por autoplay.
