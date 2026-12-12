type Source = {
  id: string;
  name: string;
  kind: string;
  homepage: string;
  catalogUrl?: string | null;
  description: string;
  enabled: boolean;
  requiresItemLevelRightsReview: boolean;
};

const API_BASE = process.env.API_BASE_URL ?? "http://localhost:8080";

async function getSources(): Promise<Source[]> {
  try {
    const response = await fetch(new URL("/api/sources", API_BASE), { next: { revalidate: 300 } });
    if (!response.ok) return [];
    const data: unknown = await response.json();
    return Array.isArray(data) ? data as Source[] : [];
  } catch {
    return [];
  }
}

export default async function SourcesPage() {
  const sources = await getSources();
  return <main className="shell">
    <header className="top">
      <a className="brand" href="/">SOLRACPLAY</a>
      <nav className="nav"><a href="/">Inicio</a><a href="/catalog">Catálogo</a></nav>
    </header>
    <section className="section">
      <span className="pill">SOURCE ENGINE</span>
      <h1>Fuentes de contenido</h1>
      <p className="muted">SolracPlay reúne directorios y bibliotecas externas. Cada elemento necesita una revisión individual de derechos antes de habilitar reproducción.</p>
      {sources.length === 0 ? <div className="card"><h2>Registro de fuentes sin conexión</h2><p className="muted">Configura API_BASE_URL para consultar el servidor.</p></div> :
        <div className="grid">{sources.map(source => <article className="card" key={source.id}>
          <span className="pill">{source.kind.replaceAll("_", " ")}</span>
          <h2>{source.name}</h2>
          <p className="muted">{source.description}</p>
          <p className="muted">{source.requiresItemLevelRightsReview ? "Revisión por elemento requerida" : "Revisión especial no requerida"}</p>
          <a href={source.homepage} target="_blank" rel="noreferrer">Abrir fuente ↗</a>
        </article>)}</div>}
    </section>
  </main>;
}
