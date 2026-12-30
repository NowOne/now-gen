-- 테스트 사용자에게 CMS 화면 접근 권한을 직접 부여한다.
-- 롤로 주지 않고 사용자 직접 권한(perm_subject USER ALLOW)으로 준다.
-- 롤(SSO_USER 등)에 묶으면 같은 롤의 다른 사용자까지 CMS 화면이 열리므로 테스트 계정에만 준다.
INSERT INTO now_am_perm_subject
(oid, perm_oid, subject_type, effect_type, subject_oid, subject_name, cascade_yn, cond_count, start_time, end_time, insert_user, insert_time, update_user, update_time) VALUES
('permsubj_cms_test', 'permoid_cms_screen', 'USER', 'ALLOW', 'testoid', 'Test(테스트)', 'N', 0, 0, 4102441199000, 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);
