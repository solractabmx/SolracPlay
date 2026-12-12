import Link from "next/link";
import { getCatalog } from "../../lib/api";

export const revalidate = 60;

export default async function CatalogPage({ searchParams }: { searchParams: Promise<{ q?: string }> }) {
  const params = await searchParams;
  const query = params.q?.trim() ?? "";
  const items = await getCatalog(undefined, query);
  return <main className="shell">
    <header className="top">
      <Link className="brand" href="/">SOLRACPLAY</Link>
      <nav className="nav"><Link href="/">Inicio</Link><Link href="/catalog">Catálogo</Link><Link href="/sources">Fuentes</Link></nav>
    </header>
    <section className="section">
      <span className="pill">CATÁLOGO GRATUITO</span>
      <h1>{query ? `Resultados para “${query}”` : "Descubre qué ver"}</h1>
      <p className="muted">Busca películas, series y documentales. Abre cualquier ficha para consultar su sinopsis, reparto, detalles y fuentes disponibles.</p>
      <form action="/catalog" method="get" className="search-form">
        <input name="q" type="search" defaultValue={query} placeholder="Buscar por título, sinopsis o palabra clave..." aria-label="Buscar contenido"/>
        <button type="submit">Buscar</button>
      </form>
      {items.length === 0 ? (
        <div className="card">
          <h2>{query ? "No encontramos resultados" : "Catálogo todavía no conectado"}</h2>
          <p className="muted">{query ? "Prueba con otro título o palabra clave." : "Configura API_BASE_URL con la dirección del servidor SolracPlay para cargar el catálogo."}</p>
        </div>
      ) : (
        <div className="grid">
          {items.map(item => <article className="card media-card" key={item.id}>
            {item.posterUrl ? <img className="poster" src={item.posterUrl} alt={`Póster de ${item.title}`}/> : <div className="poster-placeholder">{item.type.toUpperCase()}</div>}
            <span className="pill">{item.type.toUpperCase()}</span>
            <h2>{item.title}</h2>
            <p className="muted">{item.year} · {item.genres.join(" · ")}</p>
            <p className="muted">{item.description}</p>
            <small className="muted">{item.rightsVerified ? "Derechos verificados" : "Información en revisión"} · {item.playbackAvailable ? "Disponible para ver" : "Reproducción pendiente"}</small>
            <p><Link className="detail-link" href={`/catalog/${encodeURIComponent(item.id)}`}>Ver detalles y fuentes →</Link></p>
          </article>)}
        </div>
      )}
    </section>
  </main>;
}
