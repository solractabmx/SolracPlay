import Link from "next/link";
import { getCatalog, searchDiscovery } from "../../lib/api";

export const dynamic = "force-dynamic";

export default async function CatalogPage({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  const params = await searchParams;
  const query = params.q?.trim() ?? "";
  const [items, discovery] = await Promise.all([
    getCatalog(undefined, query),
    query.length >= 2 ? searchDiscovery(query) : Promise.resolve(null)
  ]);
  return <main className="shell">
    <header className="top">
      <Link className="brand" href="/">SOLRACPLAY</Link>
      <nav className="nav"><Link href="/">Inicio</Link><Link href="/catalog">Catálogo</Link><Link href="/sources">Fuentes</Link></nav>
    </header>
    <section className="section">
      <span className="pill">CATÁLOGO GRATUITO</span>
      <h1>{query ? `Resultados para “${query}”` : "Descubre qué ver"}</h1>
      <p className="muted">Busca en nuestro catálogo y en fuentes audiovisuales abiertas. Los resultados externos muestran su procedencia y licencia; no se reproducen hasta validar los derechos.</p>
      <form action="/catalog" method="get" className="search-form">
        <input name="q" type="search" defaultValue={query} placeholder="Buscar películas, cortos, documentales o canales..." aria-label="Buscar contenido"/>
        <button type="submit">Buscar</button>
      </form>

      <h2>Catálogo SolracPlay</h2>
      {items.length === 0 ? (
        <div className="card"><p className="muted">{query ? "No hay coincidencias en el catálogo interno." : "El catálogo editorial todavía no tiene elementos publicados."}</p></div>
      ) : (
        <div className="grid">
          {items.map(item => <article className="card media-card" key={item.id}>
            {item.posterUrl ? <img className="poster" src={item.posterUrl} alt={`Póster de ${item.title}`}/> : <div className="poster-placeholder">{item.type.toUpperCase()}</div>}
            <span className="pill">{item.type.toUpperCase()}</span>
            <h2>{item.title}</h2>
            <p className="muted">{item.year} · {item.genres.join(" · ")}</p>
            <p className="muted">{item.description}</p>
            <small className="muted">{item.rightsVerified ? "Derechos verificados" : "Información en revisión"} · {item.playbackAvailable ? "Disponible para ver" : "Reproducción pendiente"}</small>
            <p><Link className="detail-link" href={`/catalog/${encodeURIComponent(item.id)}`}>Ver ficha completa →</Link></p>
          </article>)}
        </div>
      )}

      {discovery && <>
        <div className="discovery-heading">
          <h2>Encontrado en fuentes abiertas</h2>
          <p className="muted">Proveedores consultados: {discovery.providersSearched.join(", ") || "ninguno"}</p>
        </div>
        {discovery.warnings.length > 0 && <div className="card"><strong>Algunas fuentes no respondieron</strong>{discovery.warnings.map(warning => <p className="muted" key={warning}>{warning}</p>)}</div>}
        {discovery.results.length === 0 ? <div className="card"><p className="muted">No encontramos coincidencias externas para esta búsqueda.</p></div> :
          <div className="grid">
            {discovery.results.map(item => <article className="card media-card" key={item.id}>
              {item.posterUrl ? <img className="poster" src={item.posterUrl} alt={`Imagen de ${item.title}`}/> : <div className="poster-placeholder">{item.mediaType.toUpperCase()}</div>}
              <span className="pill">{item.providerName}</span>
              <h3>{item.title}</h3>
              <p className="muted">{[item.year, item.country, item.language].filter(Boolean).join(" · ")}</p>
              <p className="muted">{item.synopsis || "El proveedor no publicó una sinopsis."}</p>
              <small className="muted">Licencia: {item.licenseName || "No identificada"} · Derechos: pendientes de revisión</small>
              <p><Link className="detail-link" href={`/discover/${encodeURIComponent(item.id)}?q=${encodeURIComponent(query)}`}>Abrir ficha y metadatos →</Link></p>
            </article>)}
          </div>}
      </>}
    </section>
  </main>;
}
