-- #14 격리 DB에서만 사용한다. 발행 트랜잭션과 편집 트랜잭션의 최종 저장값을 한 번에 반영한다.
-- 공개 1번은 기존 두 버전 사이를 교대하고, 비공개 1001번은 두 기존 초안 사이에서 수정한다.
-- 노출 순서와 표본 규모를 유지한다. 운영자 화면이나 발행 워커의 소요 시간은 측정하지 않는다.
BEGIN;
SET LOCAL search_path = public;
DO $$
DECLARE
  ver text;
  ts bigint := (extract(epoch FROM clock_timestamp())*1000)::bigint;
BEGIN
  SELECT CASE live_rev_oid WHEN 'r000001v4' THEN '5' WHEN 'r000001v5' THEN '4' END
  INTO STRICT ver FROM now_cms_cnt
  WHERE oid='c000001' AND owner_user_oid='owner-public' FOR UPDATE;
  IF ver IS NULL THEN RAISE EXCEPTION 'Unexpected CMS 14 fixture'; END IF;
  UPDATE now_cms_cnt SET live_rev_oid='r000001v'||ver,draft_rev_oid='r000001v'||ver,
      cnt_title=CASE WHEN ver='5' THEN 'bench14-000001-B' ELSE 'bench14-000001-A' END,
      cnt_status='PUBLISHED',update_time=ts WHERE oid='c000001';
  INSERT INTO now_cms_cnt_pub_evt(oid,cnt_oid,rev_oid,pub_status,published_time,sched_key)
  VALUES ('change-'||txid_current(),'c000001','r000001v'||ver,'PUBLISHED',ts,'write-'||txid_current());
  UPDATE now_cms_cnt SET draft_rev_oid=CASE draft_rev_oid WHEN 'r001001v5' THEN 'r001001v4' ELSE 'r001001v5' END,
      cnt_title='LEAK14-bench14-'||ts,update_time=ts
  WHERE oid='c001001' AND live_rev_oid IS NULL;
  IF NOT FOUND THEN RAISE EXCEPTION 'Missing CMS 14 draft'; END IF;
END $$;
COMMIT;
