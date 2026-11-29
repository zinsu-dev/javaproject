-- Phase 7: login accounts. Email is the unique login identifier;
-- password_hash stores ONLY BCrypt hashes (never plaintext).

CREATE TABLE users (
    id            UUID          PRIMARY KEY,
    full_name     VARCHAR(100)  NOT NULL,
    email         VARCHAR(255)  NOT NULL UNIQUE,
    password_hash VARCHAR(255)  NOT NULL,
    role          VARCHAR(20)   NOT NULL,
    created_at    TIMESTAMP     NOT NULL
);

-- Login + per-request user lookups are by email.
CREATE INDEX idx_users_email ON users (email);
