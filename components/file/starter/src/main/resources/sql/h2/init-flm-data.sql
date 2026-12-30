
INSERT INTO now_flm_file_folder (oid, parent_oid, folder_name, folder_type, owner_oid, folder_note, full_path, node_depth, sort_order, item_status, insert_user, insert_time, update_user, update_time) VALUES
-- 1. 최상위 루트 폴더 (System, Shared, Personal)
('f_root_shared',  NULL,             '공유 디렉터리',  'SHARED',   'testoid',          '전사 공유 문서 보관소',      '/f_root_shared',                  0, 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_root_system',  NULL,             '시스템 폴더',   'SYSTEM',   'testoid',       '시스템 자동 생성 및 관리 폴더', '/f_root_system',                  0, 1, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_root_attach',  NULL,             '첨부파일',  	'ATTACH',   'testoid',      		  '첨부파일 목록',      '/f_root_attach',                  0, 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_root_personal', NULL,             '개인 디렉터리',  'PERSONAL', 'testoid',          '사용자 개인 드라이브 루트',     '/f_root_personal',                0, 2, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000), 
('f_user_test','f_root_personal',        '테스트',  'PERSONAL', 'testoid',          '테스트 사용자',     '/f_root_personal/f_user_test',                0, 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);    
   