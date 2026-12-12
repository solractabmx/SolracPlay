import Link from "next/link";
import { notFound } from "next/navigation";
import { searchDiscovery } from "../../../lib/api";

export const dynamic = "force-dynamic";

export default async function DiscoveryDetailPage({ params, searchParams }: {
  params: Promise<{ id: string }>;
  searchParams: Promise<{ q?: string }>;
}) {
  const [{ id }, queryParams] = await Promise.all([params, searchParams]);
  const query = queryParams.q?.trim() ?? "";
  if (query.length < 2) notFound();
  const discovery = await searchDiscovery(query);
  const item = discovery.results.find(result => result.id === id);
  if (!item) notFound();

  return <main className="shell">
    <header className="top">
      <Link className="brand" href="/">SOLRACPLAY</Link>
      <nav className="nav"><Link href="/">Inicio</Link><Link href="/catalog">Catálogo</Link><Link href="/sources">Fuentes</Link></nav>
    </header>
    <section className="detail-hero">
      <div className="detail-layout">
        {item.posterUrl ? <img className="detail-poster" src={item.posterUrl} alt={`Imagen de ${item.title}`}/> : <div className="detail-poster poster-placeholder">{item.mediaType.toUpperCase()}</div>}
        <div className="detail-copy">
          <span className="pill">{item.providerName}</span>
          <h1>{item.title}</h1>
          <p className="muted">{[item.year, item.country, item.language].filter(Boolean).join(" · ")}</p>
          <p>{item.synopsis || "El proveedor no proporcionó una sinopsis para este elemento."}</p>
          <p className="muted">Tipo de contenido: {item.mediaType}</p>
          <p className="muted">Estado: metadatos descubiertos; derechos pendientes de revisión.</p>
        </div>
      </div>
    </section>
    <section className="section">
      <h2>Licencia y atribución</h2>
      <div className="metadata-grid">
        <div className="card"><small className="muted">Licencia declarada por el proveedor</small><p>{item.licenseName || "No identificada"}</p></div>
        <div className="card"><small className="muted">Autor / atribución</small><p>{item.attribution || "No disponible"}</p></div>
        <div className="card"><small className="muted">Identificador de origen</small><p>{item.providerItemId}</p></div>
        <div className="card"><small className="muted">Estado de derechos</small><p>{item.rightsStatus}</p></div>
      </div>
      {item.licenseUrl && <p><a className="detail-link" href={item.licenseUrl} target="_blank" rel="noreferrer">Consultar licencia ↗</a></p>}
    </section>
    <section className="section">
      <h2>Fuente original</h2>
      <div className="card">
        <p>El registro fue descubierto mediante {item.providerName}. Consulta la ficha original para revisar su contexto y las condiciones indicadas por el proveedor.</p>
        <a className="detail-link" href={item.sourcePageUrl} target="_blank" rel="noreferrer">Abrir elemento original ↗</a>
      </div>
    </section>
    <section className="section">
      <h2>Reproducción</h2>
      <div className="card">
        <h3>Disponible para revisión, no para reproducir todavía</h3>
        <p className="muted">SolracPlay no activa automáticamente el enlace multimedia. Primero debe comprobarse que el titular permite la reproducción o retransmisión en nuestra plataforma y en los territorios correspondientes.</p>
      </div>
    </section>
    <p><Link className="detail-link" href={`/catalog?q=${encodeURIComponent(query)}`}>← Volver a resultados</Link></p>
  </main>;
}
