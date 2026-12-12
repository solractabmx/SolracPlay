# Android: conexión con el servidor SolracPlay

La aplicación Android consulta el endpoint de descubrimiento del backend:

`GET /api/discovery/search?q=big%20buck%20bunny&limit=20`

## Configuración

1. Despliega el módulo `server` en un hosting que permita ejecutar Java 17.
2. Configura la dirección pública HTTPS del backend, por ejemplo `https://api.midominio.com`.
3. Abre SolracPlay en Android y pega esa dirección en el campo **Servidor API (URL HTTPS)**.
4. Escribe al menos dos caracteres y pulsa **Buscar en fuentes abiertas**.

La aplicación conserva la dirección en las preferencias locales del dispositivo. No se debe introducir una URL HTTP pública: la app mantiene deshabilitado el tráfico cleartext.

## Fuentes consultadas

El backend puede consultar Internet Archive, Wikimedia Commons y la lista de canales de IPTV-org configurada en el servidor. Los proveedores que fallen se reportan en `warnings`.

## Derechos y reproducción

Los resultados de descubrimiento son metadatos y candidatos de fuente. No representan una autorización para retransmitir o descargar el contenido. La app muestra la procedencia y la licencia declarada, pero mantiene la reproducción deshabilitada mientras el registro no haya pasado una revisión individual y explícita de derechos.

La licencia del repositorio que publica una lista o un índice no equivale a una licencia de los videos o señales enlazados.
