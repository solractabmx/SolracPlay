import Link from "next/link";
import { getCatalog } from "../../lib/api";

export const revalidate = 60;

export default async function CatalogPage() {
  const items = await getCatalog();
  return <main className="shell">
    <header className="top">
      <Link className="brand" href="/">SOLRACPLAY</Link>
      <nav className="nav"><Link href="/">Inicio</Link><Link href="/catalog">Catálogo</Link></nav>
    </header>
    <section className="section">
      <span className="pill">BIBLIOTECA</span>
      <h1>Catálogo público</h1>
      <p className="muted">Las fichas informativas se separan de las fuentes de reproducción verificadas.</p>
      {items.length === 0 ? (
        <div className="card">
          <h2>Catálogo todavía no conectado</h2>
          <p className="muted">Configura API_BASE_URL con la dirección HTTPS del servidor SolracPlay para cargar el catálogo.</p>
        </div>
      ) : (
        <div className="grid">
          {items.map(item => <article className="card" key={item.id}>
            <span className="pill">{item.type.toUpperCase()}</span>
            <h2>{item.title}</h2>
            <p className="muted">{item.year} · {item.genres.join(" · ")}</p>
            <p className="muted">{item.description}</p>
            <small className="muted">{item.rightsVerified ? "Derechos verificados" : "Derechos pendientes"} · {item.playbackAvailable ? "Reproducción disponible" : "Sin reproducción habilitada"}</small>
          </article>)}
        </div>
      )}
    </section>
  </main>;
}
