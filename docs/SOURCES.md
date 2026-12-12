# SolracPlay — fuentes abiertas y política de reproducción

## Objetivo
SolracPlay es una plataforma gratuita enfocada en **ver contenido en línea**. No requiere suscripciones, membresías ni pagos para reproducir. Los adaptadores descubren y normalizan contenido desde distintos catálogos, pero descubrir un enlace público no significa que el canal o video esté autorizado para retransmisión.

La descarga es secundaria y solo podrá habilitarse cuando los derechos del elemento permitan expresamente descargarlo.

## Fuentes iniciales

| Fuente | Tipo | Uso previsto | Regla |
|---|---|---|---|
| IPTV-org | Directorio IPTV comunitario | Descubrir canales y metadatos M3U | Cada emisora y stream requiere revisión; no habilitar la lista completa automáticamente |
| Internet Archive | Catálogo audiovisual | Buscar películas, cortos y documentales | Revisar derechos/uso del ítem individual; no asumir que todo el catálogo es reutilizable |
| Wikimedia Commons | API de medios | Buscar archivos audiovisuales | Guardar licencia, autor, atribución y URL de la página del archivo |
| NASA Image and Video Library | API multimedia pública | Buscar videos científicos, espaciales y documentales | Mantener revisión por recurso; comprobar aviso de uso y derechos de terceros |
| Wikidata | Base de conocimiento abierta | Enriquecer fichas con título original, géneros, países, fechas, reparto y dirección | Datos CC0; validar la identidad de la obra y conservar entidad/atribución |\n| TVmaze | Catálogo de televisión | Buscar series, temporadas, episodios, reparto y equipo | Datos CC BY-SA 4.0; atribuir y cumplir ShareAlike; no usar como fuente de video |

## Directorios y políticas
- IPTV-org: https://github.com/iptv-org/iptv
- Playlist IPTV-org: https://iptv-org.github.io/iptv/index.m3u
- Internet Archive Moving Images: https://archive.org/details/movies
- Internet Archive Advanced Search: https://archive.org/advancedsearch.php
- Wikimedia Commons: https://commons.wikimedia.org/
- Wikimedia Commons API: https://commons.wikimedia.org/w/api.php
- NASA Image and Video Library: https://images.nasa.gov/
- NASA Media API: https://images-api.nasa.gov/
- Aviso de uso NASA: https://www.nasa.gov/nasa-brand-center/images-and-media/
- Wikidata: https://www.wikidata.org/
- Wikidata API: https://www.wikidata.org/w/api.php
- Licencia de datos Wikidata: https://creativecommons.org/publicdomain/zero/1.0/\n- TVmaze API: https://www.tvmaze.com/api\n- Licencia TVmaze CC BY-SA 4.0: https://creativecommons.org/licenses/by-sa/4.0/

## Estados de derechos
- `VERIFIED_PUBLIC_DOMAIN`: dominio público verificado para el territorio previsto.
- `VERIFIED_OPEN_LICENSE`: licencia abierta identificada y compatible con el uso previsto.
- `AUTHORIZED_PROVIDER`: permiso o contrato documentado con el proveedor.
- `REVIEW_REQUIRED`: encontrado, pero no autorizado para reproducción.
- `RESTRICTED`: fuente no apta para publicar o reproducir.

## Reglas de publicación
1. Guardar el proveedor y el identificador original del elemento.
2. Conservar página de origen, autor, licencia, versión de licencia y atribución.
3. No convertir un resultado de búsqueda en una fuente reproducible sin revisión.
4. Distinguir “gratuito para ver”, “licencia abierta” y “autorizado para retransmitir”.
5. Respetar condiciones Creative Commons como BY, SA, NC y ND.
6. Para IPTV, comprobar que la emisora publica oficialmente el stream o concede permiso para su redistribución.
7. Desactivar enlaces caídos, redirigidos a dominios inesperados o con metadatos de derechos insuficientes.
8. Priorizar enlaces de reproducción oficiales o autorizados; no hacer proxy ni alojar videos de terceros sin permiso.
9. No exigir suscripción, pago o membresía para acceder al contenido aprobado.
10. Los datos de Wikidata enriquecen la ficha, pero no certifican que una película, imagen o stream sea de dominio público.

## Enriquecimiento de catálogo
Wikidata devuelve candidatos separados y puntuados por coincidencia textual. La ficha Android exige confirmación manual antes de guardar una coincidencia. La caché actual es temporal en memoria del proceso (12 horas). TVmaze aporta los datos de series, temporadas y episodios bajo CC BY-SA 4.0; la pantalla también exige selección manual y conserva la procedencia en SQLite.


## Metadatos de series con TVmaze
TVmaze ofrece endpoints públicos para buscar series, consultar la ficha, temporadas, episodios, reparto y equipo. La API pública es gratuita, sin clave, con límites de uso documentados. La licencia de sus datos es CC BY-SA: SolracPlay conserva el proveedor, ID externo, URL de la serie, atribución y licencia en la procedencia local. Los datos derivados deben respetar la condición ShareAlike; no se deben presentar como datos de dominio público o CC0.

La pantalla muestra candidatos y exige seleccionar la serie correcta antes de importar. Se guardan temporadas y episodios con los identificadores externos de TVmaze; los episodios sin número de temporada/episodio explícito se omiten en vez de inventar numeración. TVmaze solo entrega metadatos: no proporciona derechos para retransmitir ni enlaces de reproducción en esta integración.


## Administrador local de fuentes (0.9.0)
La pantalla **Más → Fuentes audiovisuales** permite registrar una fuente para un elemento del catálogo o para un episodio individual. Se conserva el proveedor, la página de origen, el stream directo, la licencia, la URL de licencia, la atribución y el estado de derechos.

La comprobación técnica se limita a una solicitud HTTPS (HEAD; GET con rango mínimo cuando HEAD no está soportado) y a comprobar el código HTTP y el tipo MIME de audio/vídeo/HLS/DASH. No sigue redirecciones y no interpreta páginas HTML como streams. Un resultado técnico correcto **no acredita derechos**.

Para habilitar una fuente se requieren simultáneamente:
- Página de origen HTTPS.
- Stream directo HTTPS accesible con MIME audiovisual reconocido.
- URL HTTPS de licencia o autorización.
- Nombre de licencia/autorización.
- Estado elegido manualmente como dominio público verificado, licencia abierta verificada o proveedor autorizado.
- Marca temporal de la comprobación técnica.

Si cualquiera de estos requisitos falta, la fuente se guarda bloqueada. Los enlaces que redirigen, devuelven errores o no confirman un MIME audiovisual quedan sin habilitar. La pantalla permite eliminar fuentes registradas. La administración y los datos permanecen en SQLite local; no hay cuenta ni backend alojado.


## Supervisión de fuentes y enlaces no verificados (0.10.0)
- WorkManager programa una revisión de conectividad cada 24 horas, con requisito de red conectada.
- El administrador también permite ejecutar una revisión manual de todas las fuentes conocidas.
- Las comprobaciones verifican HTTPS, respuesta HTTP y MIME audiovisual; no siguen redirecciones.
- SQLite schema v5 conserva transport_status (UNKNOWN, ONLINE, OFFLINE) para fuentes de catálogo y de episodios.
- Si una fuente que estaba habilitada falla la revisión técnica, se deshabilita para reproducción.
- Una comprobación correcta nunca promueve una fuente pendiente: el estado de derechos y la habilitación previa se mantienen como requisito independiente.
- Cualquier fuente que no tenga estado de derechos verificado se muestra solo como enlace externo a su página de origen y, si existe, al enlace directo. No se carga dentro de Media3 ni en un WebView.
- Abrir un enlace externo queda a decisión del usuario y usa el manejador de enlaces del sistema; SolracPlay no reproduce esa fuente dentro de su reproductor.


## Motor de descubrimiento y relevancia (0.11.0)
La búsqueda Android consulta el API Ktor local, normaliza los resultados y los ordena por coincidencia textual con el título y la sinopsis. La puntuación solo mide relevancia de búsqueda: no es una calificación de calidad, legitimidad ni autorización. Se eliminan IDs duplicados dentro de una respuesta y se conserva el candidato con mejor puntuación. La capa Android fuerza `REVIEW_REQUIRED` y `playable=false` para resultados recibidos de la API, de modo que una respuesta remota no pueda habilitar reproducción por sí sola. Las URLs de página y póster externas se aceptan únicamente si son HTTPS y no incluyen credenciales. Las coincidencias siguen requiriendo revisión individual de derechos y comprobación técnica antes de cualquier reproducción.


## Registro unificado de proveedores (0.12.0)
La app Android mantiene un registro central en `SourceProviderRegistry`. Cada proveedor declara ID estable, nombre, categoría, página principal, endpoint/lista, atribución, habilitación predeterminada, límite de resultados y si requiere revisión de derechos por elemento. La API local expone el inventario en `GET /api/discovery/providers`; la búsqueda consulta los adaptadores habilitados.

Proveedores registrados:
- Internet Archive: catálogo audiovisual, hasta 30 resultados.
- Wikimedia Commons: archivos audiovisuales con metadatos de licencia y atribución, hasta 30 resultados.
- NASA Image and Video Library: material científico y espacial; revisar derechos de terceros, hasta 30 resultados.
- IPTV-org: directorio comunitario de canales de México; los candidatos solo muestran la ficha del directorio y no exponen el stream al reproductor.
- TVmaze: metadatos de series bajo CC BY-SA 4.0, consultados mediante el flujo separado de series.

La habilitación de un proveedor solo controla si se consulta su catálogo. No es un interruptor de autorización. Los resultados de IPTV, Internet Archive, Wikimedia y NASA continúan con `REVIEW_REQUIRED` y `playable=false`. Los streams de listas IPTV no se entregan a Media3. Para cualquier reproducción futura se exige autorización documentada y verificación técnica individual.

## Administración local de proveedores (0.13.0)
El panel Centro de proveedores permite activar o pausar cada adaptador, ajustar su máximo de resultados y restablecer valores predeterminados. Las preferencias se almacenan en SharedPreferences del dispositivo; no se envían a un servidor remoto. Los límites efectivos se aplican a Internet Archive, Wikimedia Commons, NASA Media Library e IPTV-org. El endpoint local `GET /api/discovery/providers` muestra la configuración efectiva y el máximo permitido.

El interruptor controla exclusivamente las consultas de catálogo. No modifica `rightsStatus`, `playable`, la licencia ni la elegibilidad de Media3. TVmaze continúa limitado a metadatos de series y no ofrece streams.

## Diagnóstico local de proveedores (0.14.0)
El panel de proveedores muestra diagnósticos derivados de consultas reales de catálogo: último estado, hora, latencia, cantidad de resultados, número de consultas, tasa histórica de éxito y último error. Los datos se guardan localmente en SharedPreferences. El endpoint `GET /api/discovery/diagnostics` expone el resumen técnico sin credenciales ni URLs de streams.

Estados:
- `ONLINE`: la consulta del catálogo respondió y se procesó.
- `ERROR`: la consulta devolvió un error o advertencias de proveedor.
- `PAUSED`: el proveedor estaba desactivado cuando se solicitó su catálogo.

Estos indicadores no son una prueba de reproducción, no comprueban derechos y no autorizan ningún stream. Un proveedor puede responder correctamente y aun así no tener contenido reproducible.


## Selección inteligente de fuentes (0.15.0)
El orden de descubrimiento combina 85% de relevancia textual y 15% de señal técnica del proveedor. La señal técnica usa la tasa histórica de éxito y la duración de la última respuesta registrada. Se exige una muestra mínima de tres consultas; sin historial suficiente, el proveedor recibe una prioridad neutral para no perjudicar a fuentes nuevas. Los candidatos incluyen `rankingReason` para explicar la coincidencia y el historial utilizado.

La deduplicación entre proveedores usa título normalizado, año de cuatro dígitos y tipo de medio. Si no hay año, se conserva la identidad original del proveedor para no fusionar remakes o ediciones distintas. La selección técnica no verifica licencias ni autoriza reproducción: todos los resultados siguen `REVIEW_REQUIRED` y `playable=false`.

Las consultas marcadas `PAUSED` no incrementan el tamaño de muestra ni se cuentan como fallos en la tasa de éxito del proveedor. Así, desactivar temporalmente una fuente no deteriora artificialmente su puntuación cuando vuelva a habilitarse.


## Caché local de metadatos (0.16.0)
La caché privada del dispositivo conserva resultados de búsqueda por tipo y consulta. La vigencia fresca es de 6 horas; las copias se pueden recuperar como respaldo hasta 7 días. Se limita a 40 consultas recientes y elimina entradas caducadas. El botón Actualizar omite la caché fresca y consulta la red; si falla la conexión, se puede mostrar una copia anterior con advertencia. Solo se guardan metadatos descriptivos y de procedencia: nunca direcciones de stream ni autorización de reproducción. Al reconstruir resultados, el estado se fuerza a REVIEW_REQUIRED y playable=false.


## Recomendaciones locales (0.17.0)
El perfil se calcula en el dispositivo con favoritos, historial local, progreso de episodios y términos normalizados de búsqueda. No se envían títulos vistos, consultas ni preferencias a los proveedores. Se puede desactivar la personalización o borrar el aprendizaje de búsquedas desde Privacidad y seguridad; esta acción no elimina favoritos ni historial. La puntuación sirve únicamente para ordenar el catálogo; no constituye evidencia de licencia ni habilita reproducción.


## Revisión de fuentes (0.17.1)
La elegibilidad de reproducción requiere estado de derechos explícitamente verificado, página de origen HTTPS, licencia HTTPS, stream HTTPS, fecha de comprobación y transporte ONLINE. Un fallo de conectividad deshabilita la reproducción. Una comprobación posterior satisfactoria puede restaurar la elegibilidad técnica solo si la evidencia de derechos continúa completa; nunca convierte REVIEW_REQUIRED en autorizado. La ficha de películas usa el reproductor integrado para fuentes guardadas que cumplen todas estas condiciones.

- SolracPlay local health endpoint reports version 0.17.1.


## Persistencia de fuentes por episodio (0.17.2)
Las actualizaciones de temporadas y episodios hacen upsert por identificadores estables. Las fuentes manuales de episodios que siguen existiendo se conservan al refrescar TVmaze; solo se eliminan las asociadas a episodios que el proveedor ya no devuelve.
