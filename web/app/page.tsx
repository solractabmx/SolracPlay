const features = [
  { title: "Películas", text: "Explora obras audiovisuales gratuitas, de dominio público o con licencia abierta." },
  { title: "Series", text: "Organiza temporadas, episodios y colecciones disponibles legalmente." },
  { title: "TV en vivo", text: "Canales públicos y emisiones autorizadas con una guía sencilla." }
];
export default function Home() {
  return <main className="shell">
    <header className="top">
      <a className="brand" href="/">SOLRACPLAY</a>
      <nav className="nav"><a href="/catalog">Catálogo</a><a href="/sources">Fuentes</a><a href="#peliculas">Películas</a><a href="#series">Series</a><a href="#tv">TV en vivo</a></nav>
    </header>
    <section className="hero">
      <span className="eyebrow">Tu centro de entretenimiento</span>
      <h1>Historias para descubrir. Contenido para disfrutar.</h1>
      <p className="muted">Una plataforma para explorar películas, series y televisión gratuita con fuentes verificadas.</p>
      <span className="pill">Proyecto SolracPlay · Versión 0.2</span>
      <p><a className="pill" href="/catalog">Explorar catálogo →</a></p>
    </section>
    <section className="section">
      <h2>Explora SolracPlay</h2>
      <div className="grid">
        {features.map((f, i) => <article className="card" id={["peliculas","series","tv"][i]} key={f.title}>
          <span className="pill">{["CINE","SERIES","DIRECTO"][i]}</span>
          <h3>{f.title}</h3><p className="muted">{f.text}</p>
        </article>)}
      </div>
    </section>
    <section className="section card">
      <h2>Catálogo en preparación</h2>
      <p className="muted">Las fichas y los reproductores se habilitarán cuando la fuente del contenido y sus derechos estén verificados. No se mostrarán enlaces de reproducción no comprobados.</p>
    </section>
    <footer className="footer">© {new Date().getFullYear()} SolracPlay · Solo contenido propio, de dominio público o debidamente autorizado.</footer>
  </main>;
}
