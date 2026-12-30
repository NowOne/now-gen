-- 스키마 분리 검사용 H2 표본. 사용자 전환이나 캐시 검증과 구분한다.
CREATE SCHEMA E2E_A;
CREATE SCHEMA E2E_B;
INSERT INTO now_corp_schema
    (oid, comp_oid, schema_id, schema_title, sort_order, item_status, insert_user, insert_time, update_user, update_time)
VALUES ('e2eSchemaA', 'corpcompany0001', 'E2E_A', '회사 A', 1, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
       ('e2eSchemaB', 'corpcompany0002', 'E2E_B', '회사 B', 2, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);

CREATE TABLE E2E_A.now_cms_cnt AS SELECT * FROM PUBLIC.now_cms_cnt WHERE 1=0;
CREATE TABLE E2E_B.now_cms_cnt AS SELECT * FROM PUBLIC.now_cms_cnt WHERE 1=0;
INSERT INTO E2E_A.now_cms_cnt (oid, cnt_title, cnt_status, cnt_type, owner_user_oid, item_status)
VALUES ('sameNotice', '회사 A 공지', 'PUBLISHED', 'POST', 'sysuseroid', 'ENABLED');
INSERT INTO E2E_B.now_cms_cnt (oid, cnt_title, cnt_status, cnt_type, owner_user_oid, item_status)
VALUES ('sameNotice', '회사 B 공지', 'PUBLISHED', 'POST', 'e2eCompanyB', 'ENABLED');
