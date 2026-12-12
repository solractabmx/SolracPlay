export type PlaybackSource = {
  id: string;
  providerName: string;
  providerPageUrl?: string | null;
  playbackUrl?: string | null;
  format?: string | null;
  language?: string | null;
  rightsStatus: string;
  playable: boolean;
};

export type MediaItem = {
  id: string;
  title: string;
  type: "movie" | "series" | "episode" | "live";
  year: number;
  description: string;
  synopsis: string;
  tagline?: string | null;
  originalTitle?: string | null;
  ageRating?: string | null;
  releaseDate?: string | null;
  posterUrl?: string | null;
  backdropUrl?: string | null;
  genres: string[];
  countries: string[];
  languages: string[];
  durationMinutes?: number | null;
  seasonCount?: number | null;
  directors: string[];
  cast: string[];
  productionCompanies: string[];
  audioLanguages: string[];
  subtitleLanguages: string[];
  sourcePageUrl?: string | null;
  sources: PlaybackSource[];
  licenseName: string;
  rightsVerified: boolean;
  playbackAvailable: boolean;
};

const API_BASE = process.env.API_BASE_URL ?? "http://localhost:8080";

export async function getCatalog(type?: string, query?: string): Promise<MediaItem[]> {
  const url = new URL("/api/catalog", API_BASE);
  if (type) url.searchParams.set("type", type);
  if (query) url.searchParams.set("q", query);

  try {
    const response = await fetch(url, {
      headers: { Accept: "application/json" },
      next: { revalidate: 60 }
    });
    if (!response.ok) return [];
    const data: unknown = await response.json();
    return Array.isArray(data) ? (data as MediaItem[]) : [];
  } catch {
    return [];
  }
}

export async function getCatalogItem(id: string): Promise<MediaItem | null> {
  try {
    const response = await fetch(new URL(`/api/catalog/${encodeURIComponent(id)}`, API_BASE), {
      headers: { Accept: "application/json" },
      next: { revalidate: 60 }
    });
    if (response.status === 404 || !response.ok) return null;
    return await response.json() as MediaItem;
  } catch {
    return null;
  }
}

export type DiscoveryItem = {
  id: string;
  providerId: string;
  providerName: string;
  providerItemId: string;
  title: string;
  mediaType: string;
  synopsis: string;
  year?: number | null;
  language?: string | null;
  country?: string | null;
  posterUrl?: string | null;
  sourcePageUrl: string;
  licenseName?: string | null;
  licenseUrl?: string | null;
  attribution?: string | null;
  rightsStatus: string;
  streamUrlCandidate?: string | null;
  playable: boolean;
};

export type DiscoveryResponse = {
  query: string;
  results: DiscoveryItem[];
  providersSearched: string[];
  warnings: string[];
};

export async function searchDiscovery(query: string): Promise<DiscoveryResponse> {
  try {
    const url = new URL("/api/discovery/search", API_BASE);
    url.searchParams.set("q", query);
    url.searchParams.set("limit", "15");
    const response = await fetch(url, {
      headers: { Accept: "application/json" },
      cache: "no-store"
    });
    if (!response.ok) {
      return { query, results: [], providersSearched: [], warnings: [`Discovery API respondió HTTP ${response.status}`] };
    }
    return await response.json() as DiscoveryResponse;
  } catch {
    return { query, results: [], providersSearched: [], warnings: ["No se pudo conectar con el servicio de descubrimiento."] };
  }
}
