# API inicial

Base URL local: `http://localhost:8080`

## Catálogo
- `GET /api/catalog` — catálogo general.
- `GET /api/catalog?type=movie` — filtrar por tipo.
- `GET /api/catalog?q=sintel` — buscar por título, título original, sinopsis o descripción.
- `GET /api/catalog?genre=Animation` — filtrar por género.
- `GET /api/catalog?language=English` — filtrar por idioma.
- `GET /api/catalog?country=Netherlands` — filtrar por país.
- `GET /api/catalog/{id}` — ficha completa del contenido.

La ficha incluye título original, sinopsis, tagline, año/fecha de estreno, clasificación por edad, géneros, países, dirección, reparto, productoras, duración, idiomas de audio, subtítulos, licencia, estado de derechos y fuentes asociadas.

## Fuentes y TV
- `GET /api/sources` — directorio de proveedores y catálogos abiertos.
- `GET /api/live` — canales con derechos verificados y stream activo.

## Estado
- `GET /` — información básica del servicio.
- `GET /api/health` — estado de salud del servicio.

## Flujo de reproducción
1. Buscar en el catálogo.
2. Abrir `/catalog/{id}` para consultar la ficha.
3. Revisar las fuentes vinculadas.
4. Reproducir únicamente una fuente marcada como reproducible y con derechos verificados.

La descarga es secundaria y solo se habilitará cuando la licencia lo permita. Los resultados externos no se deben publicar como reproducibles hasta completar su revisión.
