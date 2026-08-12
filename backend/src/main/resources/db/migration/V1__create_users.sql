CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    business_name   VARCHAR(120),
    name            VARCHAR(120) NOT NULL,
    email           VARCHAR(190) NOT NULL,
    mobile          VARCHAR(20)  NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL
);

ALTER TABLE users ADD CONSTRAINT uk_users_email UNIQUE (email);
