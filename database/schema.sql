CREATE TABLE media_items (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  original_title TEXT,
  tagline TEXT,
  media_type TEXT NOT NULL CHECK (media_type IN ('movie','series','episode','live')),
  description TEXT NOT NULL DEFAULT '',
  synopsis TEXT NOT NULL DEFAULT '',
  release_year INTEGER,
  release_date DATE,
  age_rating TEXT,
  poster_url TEXT,
  backdrop_url TEXT,
  source_page_url TEXT,
  directors JSONB NOT NULL DEFAULT '[]'::jsonb,
  cast_members JSONB NOT NULL DEFAULT '[]'::jsonb,
  production_companies JSONB NOT NULL DEFAULT '[]'::jsonb,
  genres JSONB NOT NULL DEFAULT '[]'::jsonb,
  countries JSONB NOT NULL DEFAULT '[]'::jsonb,
  languages JSONB NOT NULL DEFAULT '[]'::jsonb,
  audio_languages JSONB NOT NULL DEFAULT '[]'::jsonb,
  subtitle_languages JSONB NOT NULL DEFAULT '[]'::jsonb,
  duration_minutes INTEGER,
  season_count INTEGER,
  license_name TEXT NOT NULL,
  rights_verified BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE media_sources (
  id BIGSERIAL PRIMARY KEY,
  media_id TEXT NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
  provider_id TEXT NOT NULL,
  provider_name TEXT NOT NULL,
  provider_page_url TEXT,
  source_url TEXT,
  mime_type TEXT,
  source_type TEXT NOT NULL CHECK (source_type IN ('mp4','hls','dash','other')),
  rights_status TEXT NOT NULL DEFAULT 'REVIEW_REQUIRED',
  license_name TEXT,
  license_url TEXT,
  attribution TEXT,
  verified_at TIMESTAMPTZ,
  is_active BOOLEAN NOT NULL DEFAULT FALSE,
  allow_download BOOLEAN NOT NULL DEFAULT FALSE,
  CHECK (source_url IS NULL OR source_url LIKE 'https://%')
);

CREATE TABLE seasons (
  id BIGSERIAL PRIMARY KEY,
  series_id TEXT NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
  season_number INTEGER NOT NULL CHECK (season_number >= 0),
  title TEXT,
  UNIQUE(series_id, season_number)
);

CREATE TABLE episodes (
  id TEXT PRIMARY KEY,
  season_id BIGINT NOT NULL REFERENCES seasons(id) ON DELETE CASCADE,
  episode_number INTEGER NOT NULL CHECK (episode_number > 0),
  title TEXT NOT NULL,
  description TEXT NOT NULL DEFAULT '',
  duration_minutes INTEGER,
  UNIQUE(season_id, episode_number)
);

CREATE TABLE live_channels (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  category TEXT NOT NULL,
  country TEXT NOT NULL,
  language TEXT NOT NULL,
  logo_url TEXT,
  stream_url TEXT,
  epg_channel_id TEXT,
  rights_verified BOOLEAN NOT NULL DEFAULT FALSE,
  enabled BOOLEAN NOT NULL DEFAULT FALSE,
  CHECK (stream_url IS NULL OR stream_url LIKE 'https://%')
);

CREATE TABLE user_progress (
  user_id TEXT NOT NULL,
  media_id TEXT NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
  position_ms BIGINT NOT NULL DEFAULT 0 CHECK (position_ms >= 0),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY(user_id, media_id)
);

CREATE TABLE user_favorites (
  user_id TEXT NOT NULL,
  media_id TEXT NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY(user_id, media_id)
);
