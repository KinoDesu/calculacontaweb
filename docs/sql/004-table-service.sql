-- Percentual de serviço salvo na mesa. Rodar manualmente no Supabase ANTES de publicar.
ALTER TABLE tb_table ADD COLUMN IF NOT EXISTS table_service_percent INTEGER NOT NULL DEFAULT 0;
