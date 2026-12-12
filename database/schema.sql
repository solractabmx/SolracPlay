CREATE TABLE media_items (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  media_type TEXT NOT NULL CHECK (media_type IN ('movie','series','episode','live')),
  description TEXT NOT NULL DEFAULT '',
  release_year INTEGER,
  poster_url TEXT,
  backdrop_url TEXT,
  genres JSONB NOT NULL DEFAULT '[]'::jsonb,
  countries JSONB NOT NULL DEFAULT '[]'::jsonb,
  languages JSONB NOT NULL DEFAULT '[]'::jsonb,
  duration_minutes INTEGER,
  season_count INTEGER,
  license_name TEXT NOT NULL,
  rights_verified BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE media_sources (
  id BIGSERIAL PRIMARY KEY,
  media_id TEXT NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
  source_url TEXT NOT NULL,
  mime_type TEXT,
  source_type TEXT NOT NULL CHECK (source_type IN ('mp4','hls','dash','other')),
  verified_at TIMESTAMPTZ,
  is_active BOOLEAN NOT NULL DEFAULT FALSE,
  CHECK (source_url LIKE 'https://%')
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
