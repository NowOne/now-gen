-- schema.sql을 설치한 빈 로컬 시험 DB에서 단일 트랜잭션으로 실행한다.
-- 회사·인물·이력은 모두 합성 데이터다. 이메일은 예약 도메인 .test를 사용한다.
-- 로그인과 SSO용 비밀값은 발급하지 않는다. 날짜는 적재일을 기준으로 계산한다.
SET LOCAL TIME ZONE 'UTC';

INSERT INTO now_corp_group (oid, group_type, group_id, group_name, full_path)
VALUES ('demo-companies', 'COMMON', 'DEMO', '로컬 시험 회사', '/demo-companies');

INSERT INTO now_corp_company (oid, comp_name, comp_id, group_oid, user_count, comp_note)
VALUES ('demo-company', '해온물류 주식회사', 'HAEON', 'demo-companies', 72,
        '수도권 풀필먼트와 지역 배송을 운영하는 가상 물류회사');

INSERT INTO now_hr_group
    (oid, parent_oid, group_type, group_id, group_name, full_path, node_depth, sort_order)
VALUES
    ('DEPT', NULL, 'DEPT', 'dept', '부서', '/DEPT', 0, 0),
    ('VG', NULL, 'VG', 'vg', '가상그룹', '/VG', 0, 0),
    ('demo-ops', 'DEPT', 'DEPT', 'OPS', '물류운영본부', '/DEPT/demo-ops', 1, 1),
    ('demo-sales', 'DEPT', 'DEPT', 'SALES', '고객사업본부', '/DEPT/demo-sales', 1, 2),
    ('demo-support', 'DEPT', 'DEPT', 'SUPPORT', '경영지원본부', '/DEPT/demo-support', 1, 3),
    ('demo-inbound', 'demo-ops', 'DEPT', 'INBOUND', '입고·검수팀', '/DEPT/demo-ops/demo-inbound', 2, 1),
    ('demo-outbound', 'demo-ops', 'DEPT', 'OUTBOUND', '출고·배송팀', '/DEPT/demo-ops/demo-outbound', 2, 2),
    ('demo-inventory', 'demo-ops', 'DEPT', 'INVENTORY', '재고관리팀', '/DEPT/demo-ops/demo-inventory', 2, 3),
    ('demo-accounts', 'demo-sales', 'DEPT', 'ACCOUNTS', '고객운영팀', '/DEPT/demo-sales/demo-accounts', 2, 1),
    ('demo-helpdesk', 'demo-sales', 'DEPT', 'HELPDESK', '고객지원팀', '/DEPT/demo-sales/demo-helpdesk', 2, 2),
    ('demo-systems', 'demo-support', 'DEPT', 'SYSTEMS', '물류시스템팀', '/DEPT/demo-support/demo-systems', 2, 1),
    ('demo-people', 'demo-support', 'DEPT', 'PEOPLE', '인사총무팀', '/DEPT/demo-support/demo-people', 2, 2),
    ('demo-finance', 'demo-support', 'DEPT', 'FINANCE', '재무정산팀', '/DEPT/demo-support/demo-finance', 2, 3),
    ('demo-peak-taskforce', 'VG', 'VG', 'PEAK', '성수기 대응 TF', '/VG/demo-peak-taskforce', 1, 1);

INSERT INTO now_share_code (oid, code_type, code, code_name, sort_order)
VALUES
    ('demo-job-lead', 'JOB', 'TEAM_LEAD', '팀장', 1),
    ('demo-job-ops', 'JOB', 'OPERATIONS', '물류 운영', 2),
    ('demo-job-sales', 'JOB', 'CUSTOMER', '고객 운영', 3),
    ('demo-job-support', 'JOB', 'OFFICE', '경영 지원', 4),
    ('demo-job-project', 'JOB', 'COORDINATOR', 'TF 운영', 5),
    ('demo-pos-lead', 'POSITION', 'TEAM_LEAD', '팀장', 1),
    ('demo-pos-staff', 'POSITION', 'MEMBER', '팀원', 2),
    ('demo-grade-senior', 'GRADE', 'SENIOR', '선임', 1),
    ('demo-grade-associate', 'GRADE', 'ASSOCIATE', '사원', 2);

WITH roster AS (
    SELECT i,
           (ARRAY['demo-inbound', 'demo-outbound', 'demo-inventory', 'demo-accounts',
                  'demo-helpdesk', 'demo-systems', 'demo-people', 'demo-finance'])[1 + (i - 1) / 9] AS dept_oid,
           (ARRAY['김', '이', '박', '최', '정', '강', '윤', '장', '임', '한', '서', '권'])[1 + (i - 1) % 12] AS surname,
           (ARRAY['서진', '하준', '유나', '민재', '수빈', '지호'])[1 + (i - 1) / 12] AS given,
           (extract(epoch FROM (current_date - (70 + (72 - i) * 12))) * 1000)::bigint AS joined_at
    FROM generate_series(1, 72) AS staff(i)
)
INSERT INTO now_hr_user
    (oid, user_id, user_status, user_division, dept_oid, user_name, family_name, given_name,
     user_email, email_vf_yn, phone_vf_yn, user_locale, position_oid, grade_oid, user_note, insert_time)
SELECT 'demo-hr-' || lpad(i::text, 3, '0'), 'haeon' || lpad(i::text, 3, '0'),
       CASE WHEN i IN (18, 45, 63) THEN 'INACTIVE' ELSE 'ACTIVE' END,
       'STAFF', dept_oid, surname || given, surname, given,
       'haeon' || lpad(i::text, 3, '0') || '@haeon.example.test', 'N', 'N', 'ko',
       CASE WHEN (i - 1) % 9 = 0 THEN 'demo-pos-lead' ELSE 'demo-pos-staff' END,
       CASE WHEN (i - 1) % 9 < 3 THEN 'demo-grade-senior' ELSE 'demo-grade-associate' END,
       CASE WHEN i IN (18, 45, 63) THEN '퇴직 처리 완료' END, joined_at
FROM roster;

INSERT INTO now_hr_group_user
    (oid, group_oid, user_oid, job_oid, org_yn, sort_order, join_time, start_time, end_time,
     other_note, insert_time)
SELECT 'demo-primary-' || u.user_id, u.dept_oid, u.oid,
       CASE
           WHEN u.position_oid = 'demo-pos-lead' THEN 'demo-job-lead'
           WHEN g.parent_oid = 'demo-ops' THEN 'demo-job-ops'
           WHEN g.parent_oid = 'demo-sales' THEN 'demo-job-sales'
           ELSE 'demo-job-support'
       END,
       'Y', row_number() OVER (PARTITION BY u.dept_oid ORDER BY u.user_id), u.insert_time, u.insert_time,
       CASE WHEN u.user_status = 'INACTIVE'
           THEN (extract(epoch FROM current_date - 30) * 1000)::bigint
           ELSE 4102441199000
       END,
       '원소속', u.insert_time
FROM now_hr_user u
JOIN now_hr_group g ON g.oid = u.dept_oid
WHERE u.oid LIKE 'demo-hr-%';

INSERT INTO now_hr_group_user
    (oid, group_oid, user_oid, job_oid, org_yn, sort_order, join_time, start_time, end_time, other_note)
SELECT 'demo-tf-' || roster.seq, 'demo-peak-taskforce', roster.user_oid, 'demo-job-project', 'N', roster.seq,
       (extract(epoch FROM current_date - 60) * 1000)::bigint,
       (extract(epoch FROM current_date - 60) * 1000)::bigint,
       (extract(epoch FROM current_date + roster.end_offset) * 1000)::bigint,
       CASE WHEN roster.end_offset < 0 THEN '1차 파견 종료' ELSE '성수기 대응 겸직' END
FROM (VALUES (1, 'demo-hr-002', 60), (2, 'demo-hr-012', 60), (3, 'demo-hr-023', 60),
             (4, 'demo-hr-034', 60), (5, 'demo-hr-047', 60), (6, 'demo-hr-056', 60),
             (7, 'demo-hr-011', -10), (8, 'demo-hr-029', -10)) AS roster(seq, user_oid, end_offset);

INSERT INTO now_share_group (oid, group_type, group_id, group_name, full_path)
VALUES
    ('demo-role-group', 'ROLE', 'HAEON_ROLES', '해온물류 운영 역할', '/demo-role-group'),
    ('demo-client-group', 'CLIENT_GROUP', 'HAEON_APPS', '해온물류 업무 앱', '/demo-client-group');

INSERT INTO now_am_role (oid, group_oid, role_id, role_name, role_cate, role_note)
VALUES
    ('demo-role-ops', 'demo-role-group', 'HAEON_OPS_LEAD', '물류 현장 책임자', 'APPLICATION', '출고와 재고 운영 담당'),
    ('demo-role-editor', 'demo-role-group', 'HAEON_EDITOR', '사내 공지 편집자', 'APPLICATION', '게시판 운영 담당'),
    ('demo-role-audit', 'demo-role-group', 'HAEON_AUDIT', '업무 이력 검토자', 'APPLICATION', '정산과 운영 이력 검토 담당');

INSERT INTO now_am_role_subject (oid, role_oid, subject_type, subject_oid, subject_name, start_time, end_time)
SELECT 'demo-role-member-' || assignments.role_oid, assignments.role_oid, 'USER', u.oid, u.user_name,
       u.insert_time, 4102441199000
FROM (VALUES ('demo-role-ops', 'demo-hr-010'), ('demo-role-editor', 'demo-hr-055'),
             ('demo-role-audit', 'demo-hr-064')) AS assignments(role_oid, user_oid)
JOIN now_hr_user u ON u.oid = assignments.user_oid;

INSERT INTO now_ct_client (oid, comp_oid, group_oid, client_id, client_name, client_secret, item_status)
VALUES ('demo-intranet', 'demo-company', 'demo-client-group', 'haeon-intranet', '해온물류 업무 포털',
        'not-a-credential', 'DISABLED');

INSERT INTO now_am_perm (oid, client_oid, res_type, perm_action, perm_scope, perm_code, perm_name)
VALUES
    ('demo-perm-menu-read', 'demo-intranet', 'MENU', 'READ', 'ANY', 'MENU:READ:ANY', '포털 메뉴 조회'),
    ('demo-perm-menu-write', 'demo-intranet', 'MENU', 'WRITE', 'ANY', 'MENU:WRITE:ANY', '포털 메뉴 편집'),
    ('demo-perm-user-read', 'demo-intranet', 'USER', 'READ', 'ANY', 'USER:READ:ANY', '임직원 조회');

INSERT INTO now_am_role_perm (oid, role_oid, perm_oid)
VALUES
    ('demo-ops-menu', 'demo-role-ops', 'demo-perm-menu-read'),
    ('demo-editor-menu', 'demo-role-editor', 'demo-perm-menu-read'),
    ('demo-editor-write', 'demo-role-editor', 'demo-perm-menu-write'),
    ('demo-audit-users', 'demo-role-audit', 'demo-perm-user-read');

INSERT INTO now_login_user_info
    (oid, comp_oid, user_id, pass_word, login_status, locked_yn, two_factor_yn, pass_fail_count, logged_count)
SELECT u.oid, 'demo-company', u.user_id, 'not-a-credential',
       u.user_status, CASE WHEN u.oid IN ('demo-hr-011', 'demo-hr-041') THEN 'Y' ELSE 'N' END,
       'N', CASE WHEN u.oid IN ('demo-hr-011', 'demo-hr-041') THEN 5 ELSE 0 END, 0
FROM now_hr_user u
WHERE u.oid LIKE 'demo-hr-%';

WITH attempts AS (
    SELECT i, 'demo-hr-' || lpad((1 + (i * 19) % 72)::text, 3, '0') AS user_oid,
           i % 13 <> 0 AND i % 17 <> 0 AS accepted,
           (extract(epoch FROM current_date - (1 + (i * 7) % 31)
                    + time '08:00' + (i * 29 % 570) * interval '1 minute') * 1000)::bigint AS attempted_at
    FROM generate_series(1, 240) AS history(i)
)
INSERT INTO now_login_history
    (oid, comp_oid, user_oid, user_id, user_name, client_oid, client_id, login_ip,
     success_yn, user_type, auth_type, message, insert_time)
SELECT 'demo-login-' || a.i, 'demo-company', u.oid, u.user_id, u.user_name, 'demo-intranet',
       'haeon-intranet', '192.0.2.' || (1 + a.i % 40),
       CASE WHEN a.accepted AND u.user_status = 'ACTIVE' AND l.locked_yn = 'N' THEN 'Y' ELSE 'N' END,
       'EMPLOYEE', 'PASSWORD',
       CASE
           WHEN u.user_status = 'INACTIVE' THEN '비활성 사용자'
           WHEN l.locked_yn = 'Y' THEN '계정 잠금'
           WHEN NOT a.accepted THEN '인증 실패'
       END,
       a.attempted_at
FROM attempts a
JOIN now_hr_user u ON u.oid = a.user_oid
JOIN now_login_user_info l ON l.oid = u.oid;

UPDATE now_login_user_info l
SET logged_count = summary.total,
    last_login_time = summary.last_login
FROM (
    SELECT user_oid, count(*)::int AS total, max(insert_time) AS last_login
    FROM now_login_history
    WHERE comp_oid = 'demo-company' AND oid LIKE 'demo-login-%' AND success_yn = 'Y'
    GROUP BY user_oid
) summary
WHERE l.oid = summary.user_oid AND l.comp_oid = 'demo-company';

INSERT INTO now_cms_board (oid, board_type, board_code, board_name, board_slug, full_path, default_yn)
VALUES
    ('demo-cms-notices', 'NOTICE', 'OPS_NOTICE', '운영 공지', 'ops-notices', '/demo-cms-notices', 'Y'),
    ('demo-cms-guides', 'GENERAL', 'PLAYBOOK', '업무 매뉴얼', 'playbook', '/demo-cms-guides', 'N');

INSERT INTO now_cms_taxon (oid, taxon_type, taxon_code, taxon_name, taxon_slug, full_path)
VALUES
    ('demo-cms-warehouse', 'CATEGORY', 'WAREHOUSE', '물류센터', 'warehouse', '/demo-cms-warehouse'),
    ('demo-cms-delivery', 'CATEGORY', 'DELIVERY', '배송·고객지원', 'delivery', '/demo-cms-delivery'),
    ('demo-cms-backoffice', 'CATEGORY', 'BACKOFFICE', '경영지원', 'backoffice', '/demo-cms-backoffice');

-- 콘텐츠, 리비전, 게시판 연결과 공개 경로를 같은 원본 행으로 구성한다.
WITH editorial (seq, slug, title, summary, status, board, category, owner_oid, age_days) AS (
    VALUES
        (1, 'winter-cutoff', '동절기 수도권 출고 마감 안내', '저녁 6시 이후 접수분은 다음 영업일에 배차합니다.', 'PUBLISHED', 'notices', 'delivery', 'demo-hr-010', 9),
        (2, 'cycle-count', '월말 재고 실사 작업표', 'A동부터 순서대로 검수하고 실사차이는 재고관리팀에 전달합니다.', 'PUBLISHED', 'notices', 'warehouse', 'demo-hr-019', 17),
        (3, 'cold-chain', '냉장 화물 입고 검수 절차', '입고 시 차량 온도와 물품 표면 온도를 각각 확인합니다.', 'PUBLISHED', 'guides', 'warehouse', 'demo-hr-001', 38),
        (4, 'return-intake', '반품 접수 전 확인 항목', '접수 번호, 최초 운송장, 제품 상태를 확인합니다.', 'PUBLISHED', 'guides', 'delivery', 'demo-hr-037', 54),
        (5, 'settlement', '월말 운송비 정산 일정', '미확정 운송 건의 대사표를 작성하고 재무정산팀에 공유합니다.', 'DRAFT', 'notices', 'backoffice', 'demo-hr-064', 2),
        (6, 'holiday-roster', '연휴 비상근무 편성 초안', '센터별 1차 연락 담당과 교대 시간을 정리합니다.', 'DRAFT', 'notices', 'backoffice', 'demo-hr-055', 1),
        (7, 'summer-cutoff', '하절기 배송 마감 공지', '지난 하절기 특별 배차 기간에 적용했던 공지입니다.', 'ARCHIVED', 'notices', 'delivery', 'demo-hr-010', 140),
        (8, 'label-reprint', '운송장 재출력 운영 매뉴얼', '기존 운송장 취소 여부를 확인한 뒤 재출력합니다.', 'PUBLISHED', 'guides', 'warehouse', 'demo-hr-046', 25)
), content AS (
    INSERT INTO now_cms_cnt
        (oid, draft_rev_oid, live_rev_oid, cnt_type, cnt_status, cnt_title, cnt_summary,
         owner_user_oid, insert_user, insert_time)
    SELECT 'demo-cnt-' || e.slug, 'demo-rev-' || e.slug || '-1',
           CASE WHEN e.status = 'PUBLISHED' THEN 'demo-rev-' || e.slug || '-1' END,
           'POST', e.status, e.title, e.summary, e.owner_oid, e.owner_oid,
           (extract(epoch FROM current_date - e.age_days) * 1000)::bigint
    FROM editorial e
    RETURNING *
), revisions AS (
    INSERT INTO now_cms_cnt_rev
        (oid, cnt_oid, version_no, cnt_title, cnt_summary, body_format, cnt_body, change_note, insert_user, insert_time)
    SELECT draft_rev_oid, oid, 1, cnt_title, cnt_summary, 'HTML',
           '<p>' || cnt_summary || '</p><p>문의는 포털의 담당 부서로 남겨 주세요.</p>',
           '최초 작성', owner_user_oid, insert_time
    FROM content
    RETURNING oid, cnt_oid
), board_links AS (
    INSERT INTO now_cms_cnt_board (oid, cnt_oid, board_oid, sort_order, primary_yn)
    SELECT 'demo-board-link-' || e.seq, r.cnt_oid, 'demo-cms-' || e.board, e.seq, 'Y'
    FROM editorial e JOIN revisions r ON r.cnt_oid = 'demo-cnt-' || e.slug
), category_links AS (
    INSERT INTO now_cms_cnt_taxon (oid, cnt_oid, rev_oid, taxon_oid)
    SELECT 'demo-category-link-' || e.seq, r.cnt_oid, r.oid, 'demo-cms-' || e.category
    FROM editorial e JOIN revisions r ON r.cnt_oid = 'demo-cnt-' || e.slug
), routes AS (
    INSERT INTO now_cms_route (oid, cnt_locale, cnt_path, cnt_oid)
    SELECT 'demo-route-' || e.seq, 'ko', '/haeon/' || e.board || '/' || e.slug, c.oid
    FROM editorial e JOIN content c ON c.oid = 'demo-cnt-' || e.slug
    WHERE c.cnt_status = 'PUBLISHED'
)
INSERT INTO now_cms_cnt_pub_evt
    (oid, cnt_oid, rev_oid, pub_status, published_time, published_user, sched_key, insert_time)
SELECT 'demo-pub-' || e.seq, r.cnt_oid, r.oid, 'PUBLISHED', c.insert_time, c.owner_user_oid,
       'demo-published-' || e.slug, c.insert_time
FROM editorial e
JOIN content c ON c.oid = 'demo-cnt-' || e.slug
JOIN revisions r ON r.cnt_oid = c.oid
WHERE c.cnt_status = 'PUBLISHED';

WITH draft AS (
    INSERT INTO now_cms_cnt_rev
        (oid, cnt_oid, version_no, cnt_title, cnt_summary, body_format, cnt_body, change_note, insert_user, insert_time)
    VALUES ('demo-rev-cold-chain-2', 'demo-cnt-cold-chain', 2, '냉장 화물 입고 검수 절차',
            '차량 온도와 물품 표면 온도 확인에 더해 이상 발견 시 보고 절차를 추가합니다.',
            'HTML', '<p>온도 이탈 품목은 정상 입고분과 분리하고 재고관리팀에 통보합니다.</p>',
            '온도 이탈 시 조치 절차 추가', 'demo-hr-001', (extract(epoch FROM current_date - 1) * 1000)::bigint)
    RETURNING oid, cnt_oid, insert_time
)
UPDATE now_cms_cnt c
SET draft_rev_oid = draft.oid, update_time = draft.insert_time, update_user = 'demo-hr-001'
FROM draft
WHERE c.oid = draft.cnt_oid;
