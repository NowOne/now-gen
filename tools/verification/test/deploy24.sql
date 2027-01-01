BEGIN;
-- 전용 시험 DB의 빈 스키마에 적용한다. 일반 파일과 업무 첨부 그룹을 각각 외래 키로 검사한다.
DO $$
BEGIN
    IF current_database() <> 'now_deploy_24' OR EXISTS (SELECT FROM now_flm_file_item) THEN
        RAISE EXCEPTION 'now_deploy_24 빈 파일 테이블 필요';
    END IF;
END $$;

ALTER TABLE now_flm_file_item
    ADD COLUMN logical_owner varchar(50) REFERENCES now_flm_file(oid) DEFERRABLE INITIALLY DEFERRED,
    ADD COLUMN attachment_owner varchar(50) REFERENCES now_flm_attach(oid) DEFERRABLE INITIALLY DEFERRED,
    ADD CHECK (num_nonnulls(logical_owner, attachment_owner) = 1
               AND coalesce(logical_owner, attachment_owner) = file_oid);

CREATE FUNCTION public.resolve_file_owner24() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    IF EXISTS (SELECT FROM public.now_flm_attach WHERE oid = NEW.file_oid) THEN
        NEW.attachment_owner := NEW.file_oid;
        NEW.logical_owner := NULL;
    ELSE
        NEW.logical_owner := NEW.file_oid;
        NEW.attachment_owner := NULL;
    END IF;
    RETURN NEW;
END $$;

CREATE TRIGGER resolve_owner24 BEFORE INSERT OR UPDATE OF file_oid ON now_flm_file_item
    FOR EACH ROW EXECUTE FUNCTION public.resolve_file_owner24();

ALTER TABLE now_flm_file_item DROP CONSTRAINT now_flm_file_item_file_oid_fkey;
ALTER TABLE now_flm_file ALTER CONSTRAINT now_flm_file_current_item_oid_fkey DEFERRABLE INITIALLY DEFERRED;

-- 같은 트랜잭션의 리비전과 본문은 Hibernate의 INSERT 순서와 무관하게 커밋 때 검사한다.
DO $$
DECLARE
    fk record;
BEGIN
    FOR fk IN
        SELECT conrelid::regclass AS tab, conname FROM pg_constraint
        WHERE contype = 'f' AND condeferrable AND connamespace = 'public'::regnamespace
          AND confrelid IN ('public.now_cms_cnt'::regclass, 'public.now_cms_cnt_rev'::regclass)
    LOOP
        EXECUTE format('ALTER TABLE %s ALTER CONSTRAINT %I DEFERRABLE INITIALLY DEFERRED', fk.tab, fk.conname);
    END LOOP;
END $$;

-- CMS는 본문 이미지, 대표 이미지와 첨부를 각기 다른 그룹으로 같은 글에 연결한다.
CREATE UNIQUE INDEX uk_now_flm_attach_other ON now_flm_attach (biz_type, biz_oid) WHERE biz_type <> 'CMS';
CREATE INDEX idx_now_flm_attach_cms ON now_flm_attach (biz_oid) WHERE biz_type = 'CMS';
DROP INDEX public.uk_now_flm_attach;
COMMIT;
