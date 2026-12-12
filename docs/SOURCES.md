# SolracPlay — fuentes abiertas y política de derechos

## Objetivo

SolracPlay usa adaptadores independientes para descubrir contenido de distintos catálogos y normalizarlo en un único modelo. Descubrir un enlace público no significa que el canal o video esté autorizado para retransmisión, descarga, alojamiento o uso comercial.

## Fuentes iniciales para investigar e integrar

| Fuente | Tipo | Uso previsto | Regla |
|---|---|---|---|
| IPTV-org | Directorio IPTV comunitario | Descubrir canales y metadatos M3U | Cada emisora y stream requiere revisión; no habilitar la lista completa automáticamente |
| Internet Archive | Catálogo audiovisual | Buscar películas, cortos y documentales | Revisar derechos/uso del ítem individual; no asumir que todo el catálogo es reutilizable |
| Wikimedia Commons | API de medios | Buscar archivos audiovisuales | Guardar licencia, autor, atribución y URL de la página del archivo |
| NASA Image and Video Library | API multimedia pública | Contenido espacial y científico | Revisar avisos por recurso, terceros, marcas y restricciones aplicables |
| Fuentes propias | Biblioteca del usuario/editor | Contenido propio o licenciado | Requerir declaración y evidencia de autorización |

## Directorios oficiales

- IPTV-org: https://github.com/iptv-org/iptv
- Playlist IPTV-org: https://iptv-org.github.io/iptv/index.m3u
- Internet Archive Moving Images: https://archive.org/details/movies
- Internet Archive Advanced Search: https://archive.org/advancedsearch.php
- Wikimedia Commons: https://commons.wikimedia.org/
- Wikimedia Commons API: https://commons.wikimedia.org/w/api.php
- NASA Image and Video Library: https://images.nasa.gov/
- NASA Media API: https://images-api.nasa.gov/

## Estados de derechos

- `VERIFIED_PUBLIC_DOMAIN`: dominio público verificado para el territorio previsto.
- `VERIFIED_OPEN_LICENSE`: licencia abierta identificada y compatible con el uso previsto.
- `AUTHORIZED_PROVIDER`: permiso o contrato documentado con el proveedor.
- `REVIEW_REQUIRED`: encontrado, pero no autorizado para reproducción.
- `REJECTED`: fuente retirada o no apta.

## Reglas de publicación

1. Guardar el proveedor y el identificador original del elemento.
2. Conservar página de origen, autor, licencia, versión de licencia y atribución.
3. No convertir un resultado de búsqueda en una fuente reproducible sin revisión.
4. Mostrar por separado “gratis para ver”, “licencia abierta” y “autorizado para retransmitir”.
5. Para Creative Commons, respetar condiciones como BY, SA, NC y ND; NC impide usos comerciales y ND restringe obras adaptadas.
6. Para IPTV, comprobar que la emisora publica oficialmente el stream o concede permiso para su redistribución.
7. Desactivar enlaces caídos, redirigidos a dominios inesperados o con metadatos de derechos insuficientes.
8. No hacer proxy ni almacenar videos de terceros sin permiso.

## Próximas implementaciones

- Adaptador IPTV M3U + EPG con importación en cuarentena.
- Adaptador Internet Archive con Advanced Search y metadatos de derechos por ítem.
- Adaptador Wikimedia Commons con metadatos de licencia y atribución.
- Adaptador NASA con búsqueda de colecciones audiovisuales.
- Panel editorial para revisar, aprobar, suspender y auditar fuentes.
