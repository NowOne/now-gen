-- 기존 로컬 DB의 DBML 초기 스키마를 JPA 매핑에 맞춘다.
-- psql -X -v ON_ERROR_STOP=1 --single-transaction -f align-local-db-schema.sql

ALTER TABLE public.now_share_auth_code
    ADD COLUMN IF NOT EXISTS update_user VARCHAR(50),
    ADD COLUMN IF NOT EXISTS update_time BIGINT DEFAULT 0;

ALTER TABLE public.now_corp_group ALTER COLUMN node_depth TYPE INTEGER;
