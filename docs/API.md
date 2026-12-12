# API inicial

Base URL local: `http://localhost:8080`

- `GET /api/health` — estado del servicio.
- `GET /api/catalog` — catálogo.
- `GET /api/catalog?type=movie` — filtrar por tipo.
- `GET /api/catalog?q=sintel` — búsqueda por título.
- `GET /api/catalog/{id}` — detalle.
- `GET /api/categories` — categorías disponibles.
- `GET /api/live` — canales con derechos verificados y fuente activa.
- `GET /api/sources` — directorio de proveedores y catálogos abiertos.

Los resultados de proveedores externos deben pasar por revisión de derechos antes de habilitar reproducción.
