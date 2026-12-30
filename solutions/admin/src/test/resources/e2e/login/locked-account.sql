INSERT INTO now_login_user_info
    (oid, comp_oid, user_id, login_start_time, login_end_time, pass_word, password_salt, login_status,
     locked_yn, locked_time, logged_count, pass_changed_time, two_factor_yn, item_status, insert_user, insert_time, update_user, update_time)
VALUES ('e2eLocked', 'corpcompany0001', 'locked', 0, 0, RANDOM_UUID(), RANDOM_UUID(), 'ACTIVE',
        'Y', CAST(EXTRACT(EPOCH FROM CURRENT_TIMESTAMP) * 1000 AS BIGINT), 0, 1700000000000, 'N', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);
