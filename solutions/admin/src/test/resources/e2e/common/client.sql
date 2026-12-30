INSERT INTO now_ct_client
    (oid, comp_oid, group_oid, client_id, client_name, client_app, client_secret, grant_types,
     check_uri_yn, check_user_yn, check_ip_yn, two_factor_yn, item_status, start_time, end_time,
     client_valid_time, insert_user, insert_time, update_user, update_time)
SELECT id, company, 'ROOT', app, title, 'SSO', RANDOM_UUID(), 'authorization_code',
       'N', 'N', 'N', 'N', state, 0, 0, 0, 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000
FROM (VALUES ('client0001', 'corpcompany0001', 'sso_client', '기본 앱', 'ENABLED'),
             ('client0002', 'corpcompany0002', 'e2e_work', '업무 앱', 'ENABLED'),
             ('e2eDisabled', 'corpcompany0001', 'e2e_disabled', '비활성 앱', 'DISABLED'))
    AS clients(id, company, app, title, state);
