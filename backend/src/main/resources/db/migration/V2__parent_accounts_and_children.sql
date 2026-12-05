CREATE TABLE parent_account (
    id            bigserial    PRIMARY KEY,
    email         varchar(254) NOT NULL UNIQUE,
    password_hash varchar(100) NOT NULL,
    display_name  varchar(60)  NOT NULL,
    created_at    timestamptz  NOT NULL DEFAULT now()
);

CREATE TABLE child (
    id         bigserial   PRIMARY KEY,
    parent_id  bigint      NOT NULL REFERENCES parent_account (id) ON DELETE CASCADE,
    nickname   varchar(20) NOT NULL,
    year_group smallint    NOT NULL CHECK (year_group BETWEEN 4 AND 7)
);

CREATE INDEX child_parent_id_idx ON child (parent_id);

CREATE TABLE parent_sign_in_failure (
    id        bigserial    PRIMARY KEY,
    email     varchar(254) NOT NULL,
    failed_at timestamptz  NOT NULL
);

CREATE INDEX parent_sign_in_failure_email_failed_at_idx ON parent_sign_in_failure (email, failed_at);
