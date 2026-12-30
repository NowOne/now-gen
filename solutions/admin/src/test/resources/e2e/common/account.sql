-- 로그인할 계정은 실행 중 PasswordInterService로 비밀번호를 설정한다.
INSERT INTO now_login_user_info
    (oid, comp_oid, user_id, login_start_time, login_end_time, pass_word, password_salt, login_status,
     locked_yn, logged_count, pass_changed_time, two_factor_yn, item_status, insert_user, insert_time, update_user, update_time)
SELECT id, company, login_id, 0, 0, RANDOM_UUID(), RANDOM_UUID(), 'ACTIVE',
       'N', 0, 1700000000000, 'N', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000
FROM (VALUES ('sysuseroid', 'corpcompany0001', 'bandisso'),
             ('testoid', 'corpcompany0001', 'test'),
             ('e2eDenied', 'corpcompany0001', 'denied'),
             ('e2eCompanyB', 'corpcompany0002', 'companyb'))
    AS users(id, company, login_id);
