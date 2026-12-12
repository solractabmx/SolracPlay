export type MediaItem = {
  id: string;
  title: string;
  type: "movie" | "series" | "episode" | "live";
  year: number;
  description: string;
  posterUrl?: string | null;
  backdropUrl?: string | null;
  genres: string[];
  countries: string[];
  languages: string[];
  durationMinutes?: number | null;
  seasonCount?: number | null;
  licenseName: string;
  rightsVerified: boolean;
  playbackAvailable: boolean;
};

const API_BASE = process.env.API_BASE_URL ?? "http://localhost:8080";

export async function getCatalog(type?: string): Promise<MediaItem[]> {
  const url = new URL("/api/catalog", API_BASE);
  if (type) url.searchParams.set("type", type);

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
