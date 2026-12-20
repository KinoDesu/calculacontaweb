-- Tokens de notificação push (um por cliente). Rodar manualmente no Supabase.
CREATE TABLE IF NOT EXISTS tb_client_push_token (
    client_id  VARCHAR(36)  PRIMARY KEY,
    table_id   VARCHAR(36)  NOT NULL,
    push_token VARCHAR(200) NOT NULL
);

CREATE INDEX IF NOT EXISTS ix_client_push_token_table ON tb_client_push_token (table_id);
CREATE INDEX IF NOT EXISTS ix_client_push_token_token ON tb_client_push_token (push_token);
