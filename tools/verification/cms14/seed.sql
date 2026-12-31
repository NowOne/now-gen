-- 빈 PostgreSQL 17 시험 DB의 public에 database/postgres/schema.sql을 설치한 뒤 사용한다.
-- A사 99,000건과 B사 1,000건은 같은 글 ID·주소를 사용한다. B사 및 미공개본은 LEAK14로 구별한다.
BEGIN;
SET LOCAL search_path = public;
DO $$
BEGIN
  IF EXISTS (SELECT FROM now_corp_company) OR EXISTS (SELECT FROM now_cms_cnt) THEN
    RAISE EXCEPTION 'CMS #14 requires an empty test database';
  END IF;
END $$;

INSERT INTO now_corp_group(oid, group_type, group_id, group_name, full_path)
VALUES ('cms14group', 'COMMON', 'cms14', 'CMS 14', '/cms14group');
INSERT INTO now_corp_company(oid, comp_name, comp_id, group_oid)
VALUES ('corpcompany0001', 'CMS 14 A', 'cms14a', 'cms14group'),
       ('corpcompany0002', 'CMS 14 B', 'cms14b', 'cms14group');
INSERT INTO now_corp_schema(oid, comp_oid, schema_id, schema_title)
VALUES ('cms14a', 'corpcompany0001', 'public', 'CMS 14 A'),
       ('cms14b', 'corpcompany0002', 'cms14b', 'CMS 14 B');

CREATE SCHEMA cms14b;
DO $$
DECLARE
  tab text;
BEGIN
  FOREACH tab IN ARRAY ARRAY['now_cms_board','now_cms_taxon','now_cms_cnt','now_cms_cnt_rev',
      'now_cms_route','now_cms_cnt_board','now_cms_cnt_taxon','now_cms_cnt_pub_evt']
  LOOP
    EXECUTE format('CREATE TABLE cms14b.%I (LIKE public.%I INCLUDING ALL)', tab, tab);
  END LOOP;
END $$;

-- A사의 첫 1,000건은 게시판 notice에 노출한다. 1,001~1,200은 같은 게시판의 비공개 글이다.
-- 나머지는 98개 게시판에 분배한다. 각 회사에서 비공개와 수정 중인 글 모두 최신본보다 이전의 공개 상태를 따른다.
DO $$
DECLARE
  tenant text;
  boards integer;
BEGIN
  FOREACH tenant IN ARRAY ARRAY['public','cms14b'] LOOP
    PERFORM set_config('search_path', tenant, true);
    boards := CASE WHEN tenant='public' THEN 99 ELSE 1 END;
    INSERT INTO now_cms_board(oid,board_type,board_name,board_slug,full_path,sort_order,default_yn)
    SELECT id,'NOTICE',id,id,'/'||id,i,CASE WHEN i=1 THEN 'Y' ELSE 'N' END
    FROM (SELECT i, CASE WHEN i=1 THEN 'notice' ELSE 'board14-'||i END AS id
          FROM generate_series(1,boards) i) b;
    INSERT INTO now_cms_taxon(oid,taxon_type,taxon_name,taxon_code,taxon_slug,full_path,sort_order)
    SELECT 't'||i,'CATEGORY','분류 '||i,'t'||i,'t'||i,'/t'||i,i
    FROM generate_series(1,boards*10) i;

    CREATE TEMP TABLE rows14 ON COMMIT DROP AS
    SELECT i, lpad(i::text,6,'0') AS id,
           CASE WHEN i<=1200 THEN 'notice' ELSE 'board14-'||(2+(i-1201)%98) END AS board,
           CASE WHEN i=1 THEN 4 WHEN i<=1000 THEN 5
                WHEN i<=1200 OR i%5=0 THEN NULL WHEN i%5=1 THEN 4 ELSE 5 END AS live
    FROM generate_series(1,boards*1000) i;
    INSERT INTO now_cms_cnt(oid,draft_rev_oid,live_rev_oid,cnt_type,cnt_status,cnt_title,owner_user_oid,insert_time,update_time)
    SELECT 'c'||id,'r'||id||'v5','r'||id||'v'||live,'POST',
           CASE WHEN live=5 THEN 'PUBLISHED' ELSE 'DRAFT' END,
           CASE WHEN i=1 THEN 'bench14-'||id||'-B'
                WHEN tenant='cms14b' OR live IS DISTINCT FROM 5 THEN 'LEAK14-bench14-'||id
                ELSE 'bench14-'||id||'-A' END,
           'owner-'||tenant,1700000000000+i,1700000000000+i
    FROM rows14;
    INSERT INTO now_cms_cnt_rev(oid,cnt_oid,version_no,cnt_title,cnt_summary,cnt_body,insert_time,update_time)
    SELECT 'r'||id||'v'||v,'c'||id,v,
           CASE WHEN tenant='cms14b' OR (v IS DISTINCT FROM live AND NOT (i=1 AND v=5))
                THEN 'LEAK14-bench14-'||id||'-v'||v
                ELSE 'bench14-'||id||CASE WHEN i=1 AND v=5 THEN '-B' ELSE '-A' END END,
           '문화관 행사 일정 '||id,
           '<p>body14-'||id||CASE WHEN i=1 AND v=5 THEN '-B' ELSE '-A' END||'</p>',
           1700000000000+i+v,1700000000000+i+v
    FROM rows14 CROSS JOIN generate_series(1,5) v;
    INSERT INTO now_cms_route(oid,cnt_oid,cnt_path)
    SELECT 'p'||id,'c'||id,'/load14/'||id FROM rows14;
    INSERT INTO now_cms_cnt_board(oid,cnt_oid,board_oid,primary_yn)
    SELECT 'b'||id,'c'||id,board,'Y' FROM rows14;
    INSERT INTO now_cms_cnt_taxon(oid,cnt_oid,rev_oid,taxon_oid)
    SELECT 'm'||id,'c'||id,'r'||id||'v'||coalesce(live,5),'t'||(1+(i-1)%(boards*10)) FROM rows14;
    INSERT INTO now_cms_cnt_pub_evt(oid,cnt_oid,rev_oid,pub_status,published_time,sched_key)
    SELECT 'e'||id,'c'||id,'r'||id||'v'||live,'PUBLISHED',1735689600000-i,'first'
    FROM rows14 WHERE live IS NOT NULL;
    DROP TABLE pg_temp.rows14;
  END LOOP;
END $$;
COMMIT;

-- 통계 수집은 부하 시간에서 제외한다.
ANALYZE public.now_cms_cnt;
ANALYZE public.now_cms_cnt_rev;
ANALYZE public.now_cms_cnt_board;
ANALYZE public.now_cms_cnt_pub_evt;
ANALYZE public.now_cms_board;
ANALYZE public.now_cms_route;
SELECT s AS company, count(*) AS posts, count(live_rev_oid) AS visible,
       count(*) FILTER (WHERE live_rev_oid IS NOT NULL AND live_rev_oid<>draft_rev_oid) AS editing
FROM (SELECT 'A' AS s, live_rev_oid,draft_rev_oid FROM public.now_cms_cnt UNION ALL
      SELECT 'B', live_rev_oid,draft_rev_oid FROM cms14b.now_cms_cnt) x GROUP BY s ORDER BY s;
