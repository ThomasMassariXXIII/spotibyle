DROP TABLE IF EXISTS track_audio CASCADE;
DROP TABLE IF EXISTS track CASCADE;
DROP TABLE IF EXISTS app_user CASCADE;

CREATE TABLE app_user (
    id SERIAL,
    email TEXT NOT NULL UNIQUE,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    role TEXT NOT NULL DEFAULT 'USER',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_app_user PRIMARY KEY (id),
    CONSTRAINT chk_app_user_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE track (
    id SERIAL,
    uploaded_by INTEGER NOT NULL,
    title TEXT NOT NULL,
    artist TEXT NOT NULL,
    album TEXT,
    duration_seconds INTEGER,
    mime_type TEXT NOT NULL DEFAULT 'audio/mpeg',
    size_bytes BIGINT NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT pk_track PRIMARY KEY (id),
    CONSTRAINT fk_track_app_user
        FOREIGN KEY (uploaded_by) REFERENCES app_user(id),
    CONSTRAINT chk_track_size_bytes CHECK (size_bytes > 0)
);

CREATE TABLE track_audio (
    track_id INTEGER NOT NULL,
    audio_data BYTEA NOT NULL,

    CONSTRAINT pk_track_audio PRIMARY KEY (track_id),
    CONSTRAINT fk_track_audio_track
        FOREIGN KEY (track_id) REFERENCES track(id) ON DELETE CASCADE
);
