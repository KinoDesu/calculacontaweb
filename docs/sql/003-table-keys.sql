-- Chaves de acesso por aparelho e mesa (só o hash é guardado). Rodar manualmente no Supabase
-- ANTES de publicar esta versão da API.
CREATE TABLE IF NOT EXISTS tb_table_key (
    key_hash     VARCHAR(64) PRIMARY KEY,
    table_id     VARCHAR(36) NOT NULL,
    created_date TIMESTAMP   NOT NULL
);

CREATE INDEX IF NOT EXISTS ix_table_key_table ON tb_table_key (table_id);
