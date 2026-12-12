CREATE TABLE media_items (
  id TEXT PRIMARY KEY,
  title TEXT NOT NULL,
  media_type TEXT NOT NULL CHECK (media_type IN ('movie','series','episode','live')),
  description TEXT NOT NULL DEFAULT '',
  release_year INTEGER,
  poster_url TEXT,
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

CREATE TABLE user_progress (
  user_id TEXT NOT NULL,
  media_id TEXT NOT NULL REFERENCES media_items(id) ON DELETE CASCADE,
  position_ms BIGINT NOT NULL DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY(user_id, media_id)
);
