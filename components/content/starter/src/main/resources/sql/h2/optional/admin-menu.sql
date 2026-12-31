INSERT INTO now_am_resource (oid, parent_oid, client_oid, res_type, res_id, res_name, res_url, res_icon, res_i18n, perm_hash_oid, owner_user_oid, owner_group_oid, sort_order, node_depth, full_path, item_status, insert_user, insert_time, update_user, update_time) VALUES
('res_menu_0060', NULL,            'client0001', 'MENU', 'cms',                 'CMS 관리',             NULL,                            'fa-solid fa-newspaper',         'menu.cms',                         'perm_hash_0001', NULL, NULL, 1, 0, '/res_menu_0060',               'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0061', 'res_menu_0060', 'client0001', 'MENU', 'cmscontent',          '콘텐츠 관리',          '/adm/cms-content',              'fa-solid fa-file-lines',        'domain.cmsContent.entity',         'perm_hash_0001', NULL, NULL, 1, 1, '/res_menu_0060/res_menu_0061', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0062', 'res_menu_0060', 'client0001', 'MENU', 'cmsboard',            '게시판',               '/adm/cms-board',                'fa-solid fa-table-list',        'domain.cmsBoard.entity',           'perm_hash_0001', NULL, NULL, 2, 1, '/res_menu_0060/res_menu_0062', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0063', 'res_menu_0060', 'client0001', 'MENU', 'cmscontentboard',     '콘텐츠 게시판 연결',   '/adm/cms-content-board',        'fa-solid fa-link',              'domain.cmsContentBoard.entity',    'perm_hash_0001', NULL, NULL, 3, 1, '/res_menu_0060/res_menu_0063', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0064', 'res_menu_0060', 'client0001', 'MENU', 'cmscontentmediaref',  '콘텐츠 미디어 참조',   '/adm/cms-content-media-ref',    'fa-solid fa-photo-film',        'domain.cmsContentMediaRef.entity', 'perm_hash_0001', NULL, NULL, 4, 1, '/res_menu_0060/res_menu_0064', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0065', 'res_menu_0060', 'client0001', 'MENU', 'cmscontentpubevent', '콘텐츠 발행 이벤트',  '/adm/cms-content-pub-event',    'fa-solid fa-calendar-check',    'domain.cmsContentPubEvent.entity', 'perm_hash_0001', NULL, NULL, 5, 1, '/res_menu_0060/res_menu_0065', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0066', 'res_menu_0060', 'client0001', 'MENU', 'cmscontentreview',   '콘텐츠 검토',          '/adm/cms-content-review',       'fa-solid fa-clipboard-check',   'domain.cmsContentReview.entity',   'perm_hash_0001', NULL, NULL, 6, 1, '/res_menu_0060/res_menu_0066', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0067', 'res_menu_0060', 'client0001', 'MENU', 'cmscontentrevision', '콘텐츠 개정본',        '/adm/cms-content-revision',     'fa-solid fa-code-branch',       'domain.cmsContentRevision.entity', 'perm_hash_0001', NULL, NULL, 7, 1, '/res_menu_0060/res_menu_0067', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0068', 'res_menu_0060', 'client0001', 'MENU', 'cmscontenttaxon',    '콘텐츠 분류 연결',     '/adm/cms-content-taxon',        'fa-solid fa-tags',              'domain.cmsContentTaxon.entity',    'perm_hash_0001', NULL, NULL, 8, 1, '/res_menu_0060/res_menu_0068', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0069', 'res_menu_0060', 'client0001', 'MENU', 'cmspreviewtoken',    '미리보기 토큰',        '/adm/cms-preview-token',        'fa-solid fa-eye',               'domain.cmsPreviewToken.entity',    'perm_hash_0001', NULL, NULL, 9, 1, '/res_menu_0060/res_menu_0069', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0070', 'res_menu_0060', 'client0001', 'MENU', 'cmsroute',           '콘텐츠 경로',          '/adm/cms-route',                'fa-solid fa-route',             'domain.cmsRoute.entity',           'perm_hash_0001', NULL, NULL, 10, 1, '/res_menu_0060/res_menu_0070', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0071', 'res_menu_0060', 'client0001', 'MENU', 'cmstaxon',           '콘텐츠 분류',          '/adm/cms-taxon',                'fa-solid fa-sitemap',           'domain.cmsTaxon.entity',           'perm_hash_0001', NULL, NULL, 11, 1, '/res_menu_0060/res_menu_0071', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0072', 'res_menu_0060', 'client0001', 'MENU', 'cmswebhook',         '웹훅',                 '/adm/cms-webhook',              'fa-solid fa-webhook',           'domain.cmsWebhook.entity',         'perm_hash_0001', NULL, NULL, 12, 1, '/res_menu_0060/res_menu_0072', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0073', 'res_menu_0060', 'client0001', 'MENU', 'cmswebhookevent',    '웹훅 이벤트',          '/adm/cms-webhook-event',        'fa-solid fa-bolt',              'domain.cmsWebhookEvent.entity',    'perm_hash_0001', NULL, NULL, 13, 1, '/res_menu_0060/res_menu_0073', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0080', NULL,            'client0001', 'MENU',        'flm',              '파일관리',            NULL,                 'fa-solid fa-floppy-disk',         'menu.flm',                   'perm_hash_0001', NULL, NULL, 1, 0, '/res_menu_0080',                 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0081', 'res_menu_0080', 'client0001', 'MENU',        'flmfilefolder',   '폴더관리',            '/adm/flm-file-folder',   'fa-solid fa-folder',               'domain.flmFileFolder.entity',         'perm_hash_0001', NULL, NULL, 1, 1, '/res_menu_0080/res_menu_0081',   'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0082', 'res_menu_0080', 'client0001', 'MENU',        'flmfilemanager',   '파일',            '/adm/flm-file-manager',   'fa-solid fa-floppy-disk',               'domain.flmFile.entity',         'perm_hash_0001', NULL, NULL, 1, 1, '/res_menu_0080/res_menu_0082',   'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0083', 'res_menu_0080', 'client0001', 'MENU',        'flmattach',       '첨부파일',        '/adm/flm-attach',      'fa-solid fa-file-arrow-up',       'domain.flmAttach.entity',         'perm_hash_0001', NULL, NULL, 1, 1, '/res_menu_0080/res_menu_0083',   'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0201', 'res_menu_0001', 'client0001', 'MENU',        'a2uitest', 'A2UI Studio',      '/adm/a2ui-test',      'fa-solid fa-file-lines',       'a2ui',         'perm_hash_0001', NULL, NULL, 1, 1, '/res_menu_0001/res_menu_0201',   'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);

-- CMS 화면 접근 권한. 버튼/API별 권한을 새로 정의하지 않는다.
-- DefaultAmAccessChecker의 기본 client_oid와 메뉴 리소스를 일치시킨다.
INSERT INTO now_am_perm
(oid, group_oid, client_oid, res_type, perm_action, perm_scope, perm_code, perm_name, perm_note, item_status, insert_user, insert_time, update_user, update_time) VALUES
('permoid_cms_screen', 'sharegroup0006', 'client0001', 'CMS', 'MANAGE', 'ANY', 'CMS:MANAGE:ANY', 'CMS 화면 관리', 'CMS 관리자 화면 13종 접근', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);

INSERT INTO now_am_role_perm
(oid, role_oid, perm_oid, insert_user, insert_time, update_user, update_time) VALUES
('roleperm_cms_screen', 'roleoid0001', 'permoid_cms_screen', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);

INSERT INTO now_am_perm_hash (oid, hash_code, hash_name, insert_user, insert_time) VALUES
('perm_hash_cms_screen', 'ahAgBHrdVd_hrZlSaXIdefo3hV0-0tQytwG-cM-pD-w', 'CMS 화면 접근', 'sysuseroid', 1734835200000);

INSERT INTO now_am_perm_hash_list (oid, hash_oid, perm_oid, insert_user, insert_time) VALUES
('hash_list_cms_screen', 'perm_hash_cms_screen', 'permoid_cms_screen', 'sysuseroid', 1734835200000);

UPDATE now_am_resource SET client_oid = 'client0001', perm_hash_oid = 'perm_hash_cms_screen' WHERE oid BETWEEN 'res_menu_0060' AND 'res_menu_0073'AND res_id LIKE 'cms%';

-- 직원용 자원은 관리자 화면 권한을 부여하지 않는다.
INSERT INTO now_am_perm
(oid, group_oid, client_oid, res_type, perm_action, perm_scope, perm_code, perm_name, perm_note, item_status, insert_user, insert_time, update_user, update_time) VALUES
('permoid_cms_staff', 'sharegroup0006', 'client0001', 'CMS', 'READ', 'SELF', 'CMS:READ:SELF', '사내 게시판 이용', '게시판별 독자와 작성 권한은 요청마다 확인', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);

INSERT INTO now_am_role_perm
(oid, role_oid, perm_oid, insert_user, insert_time, update_user, update_time) VALUES
('roleperm_cms_staff', 'roleoid0002', 'permoid_cms_staff', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);

INSERT INTO now_am_perm_hash (oid, hash_code, hash_name, insert_user, insert_time) VALUES
('perm_hash_cms_staff', 'SYrC7JtP1I4X2fgtqk7Mh4yioGKFUe98P1w2p8AbKRY', '사내 게시판 이용', 'sysuseroid', 1734835200000);

INSERT INTO now_am_perm_hash_list (oid, hash_oid, perm_oid, insert_user, insert_time) VALUES
('hash_list_cms_staff', 'perm_hash_cms_staff', 'permoid_cms_staff', 'sysuseroid', 1734835200000);

INSERT INTO now_am_resource (oid, parent_oid, client_oid, res_type, res_id, res_name, res_url, perm_hash_oid, sort_order, node_depth, full_path, item_status, insert_user, insert_time, update_user, update_time) VALUES
('res_cms_staff', NULL, 'client0001', 'API', 'cmsstaff', '사내 게시판', '/staff/boards', 'perm_hash_cms_staff', 1, 0, '/res_cms_staff', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);
