import Link from "next/link";
import { notFound } from "next/navigation";
import VideoPlayer from "../../../components/VideoPlayer";
import { getCatalogItem } from "../../../lib/api";

export const revalidate = 60;

export default async function CatalogDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const { id } = await params;
  const item = await getCatalogItem(id);
  if (!item) notFound();

  const verifiedSources = item.sources.filter(source =>
    source.playable && item.rightsVerified && source.rightsStatus !== "REVIEW_REQUIRED" && !!source.playbackUrl
  );

  return <main className="shell">
    <header className="top">
      <Link className="brand" href="/">SOLRACPLAY</Link>
      <nav className="nav"><Link href="/">Inicio</Link><Link href="/catalog">Catálogo</Link><Link href="/sources">Fuentes</Link></nav>
    </header>

    <section className="detail-hero" style={item.backdropUrl ? { backgroundImage: `linear-gradient(90deg,rgba(8,12,22,.98),rgba(8,12,22,.68)),url("${item.backdropUrl}")` } : undefined}>
      <div className="detail-layout">
        {item.posterUrl ? <img className="detail-poster" src={item.posterUrl} alt={`Póster de ${item.title}`}/> : <div className="detail-poster poster-placeholder">{item.type.toUpperCase()}</div>}
        <div className="detail-copy">
          <span className="pill">{item.type.toUpperCase()}</span>
          <h1>{item.title}</h1>
          {item.tagline && <p className="tagline">{item.tagline}</p>}
          <p className="muted">{[item.year, item.ageRating, item.durationMinutes ? `${item.durationMinutes} min` : null, item.countries.join(", ")].filter(Boolean).join(" · ")}</p>
          <p>{item.synopsis || item.description}</p>
          <div className="metadata-tags">{item.genres.map(genre => <span className="pill" key={genre}>{genre}</span>)}</div>
          <p className="muted">{item.playbackAvailable && verifiedSources.length ? "Hay una fuente autorizada disponible." : "Estamos reuniendo y verificando fuentes gratuitas para este título."}</p>
        </div>
      </div>
    </section>

    <section className="section">
      <h2>Reproducir</h2>
      {verifiedSources.length ? <div className="source-list">
        {verifiedSources.map(source => <div className="card" key={source.id}>
          <h3>{source.providerName}</h3>
          <p className="muted">{source.format ?? "Video"}{source.language ? ` · ${source.language}` : ""}</p>
          <VideoPlayer src={source.playbackUrl!} title={item.title} poster={item.posterUrl ?? undefined}/>
          {source.providerPageUrl && <a className="detail-link" href={source.providerPageUrl} target="_blank" rel="noreferrer">Información de la fuente ↗</a>}
        </div>)}
      </div> : <div className="card">
        <h3>Reproducción todavía no disponible</h3>
        <p className="muted">La ficha ya está disponible, pero no hemos aprobado una fuente que podamos reproducir legalmente. SolracPlay no mostrará enlaces sin verificar.</p>
      </div>}
    </section>

    <section className="section">
      <h2>Información y metadatos</h2>
      <div className="metadata-grid">
        <div className="card"><small className="muted">Título original</small><p>{item.originalTitle || "No disponible"}</p></div>
        <div className="card"><small className="muted">Fecha de estreno</small><p>{item.releaseDate || item.year || "No disponible"}</p></div>
        <div className="card"><small className="muted">Dirección</small><p>{item.directors.join(", ") || "No disponible"}</p></div>
        <div className="card"><small className="muted">Productora</small><p>{item.productionCompanies.join(", ") || "No disponible"}</p></div>
        <div className="card"><small className="muted">País</small><p>{item.countries.join(", ") || "No disponible"}</p></div>
        <div className="card"><small className="muted">Duración / temporadas</small><p>{item.durationMinutes ? `${item.durationMinutes} minutos` : item.seasonCount ? `${item.seasonCount} temporadas` : "No disponible"}</p></div>
        <div className="card"><small className="muted">Audio</small><p>{item.audioLanguages.join(", ") || item.languages.join(", ") || "No disponible"}</p></div>
        <div className="card"><small className="muted">Subtítulos</small><p>{item.subtitleLanguages.join(", ") || "No especificados"}</p></div>
        <div className="card"><small className="muted">Licencia</small><p>{item.licenseName}</p></div>
        <div className="card"><small className="muted">Estado de derechos</small><p>{item.rightsVerified ? "Verificados" : "Pendientes de revisión"}</p></div>
      </div>
    </section>

    <section className="section">
      <h2>Reparto</h2>
      <div className="card"><p>{item.cast.length ? item.cast.join(" · ") : "Información de reparto todavía no disponible."}</p></div>
    </section>

    {item.sourcePageUrl && <p className="muted">Ficha de origen: <a className="detail-link" href={item.sourcePageUrl} target="_blank" rel="noreferrer">consultar proveedor ↗</a></p>}
    <p><Link className="detail-link" href="/catalog">← Volver al catálogo</Link></p>
  </main>;
}
