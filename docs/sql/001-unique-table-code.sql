-- Garante no banco que o código da mesa é único (Postgres / Supabase).
-- O schema é gerenciado à mão (DATABASE_DDL_AUTO=none), então rode este script manualmente.
--
-- Antes, confira se existem códigos repetidos (o comando abaixo deve retornar 0 linhas):
--   SELECT table_code, COUNT(*) FROM tb_table GROUP BY table_code HAVING COUNT(*) > 1;

CREATE UNIQUE INDEX IF NOT EXISTS ux_tb_table_code ON tb_table (table_code);
