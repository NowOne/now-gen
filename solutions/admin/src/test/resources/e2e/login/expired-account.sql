INSERT INTO now_login_user_info
    (oid, comp_oid, user_id, login_start_time, login_end_time, pass_word, password_salt, login_status,
     locked_yn, logged_count, pass_changed_time, two_factor_yn, item_status, insert_user, insert_time, update_user, update_time)
VALUES ('e2eExpired', 'corpcompany0001', 'expired', 0, 1600000000000, RANDOM_UUID(), RANDOM_UUID(), 'ACTIVE',
        'N', 0, 1700000000000, 'N', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);
