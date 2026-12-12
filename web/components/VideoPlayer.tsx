"use client";

import { useState } from "react";

type Props = {
  src: string;
  title: string;
  poster?: string;
  captions?: { src: string; label: string; language: string; isDefault?: boolean }[];
};

export default function VideoPlayer({ src, title, poster, captions = [] }: Props) {
  const [error, setError] = useState("");
  let safeSource = false;
  try {
    safeSource = new URL(src).protocol === "https:";
  } catch {
    safeSource = false;
  }

  if (!safeSource) {
    return <div className="card" role="alert">La fuente de video debe ser una URL HTTPS válida.</div>;
  }

  return <section className="card">
    <video
      controls
      playsInline
      preload="metadata"
      poster={poster}
      aria-label={title}
      onError={() => setError("No se pudo cargar el video. Comprueba la fuente y su autorización.")}
      style={{ width: "100%", maxHeight: "70vh", background: "#000", borderRadius: 12 }}
    >
      <source src={src} />
      {captions.map(track => (
        <track
          key={track.src}
          kind="captions"
          src={track.src}
          srcLang={track.language}
          label={track.label}
          default={track.isDefault}
        />
      ))}
      Tu navegador no admite la reproducción de video HTML5.
    </video>
    {error && <p className="muted" role="status">{error}</p>}
  </section>;
}
