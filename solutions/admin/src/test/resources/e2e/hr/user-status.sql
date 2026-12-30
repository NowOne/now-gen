INSERT INTO now_hr_user
    (oid, user_id, user_status, user_division, email_vf_yn, user_name, phone_vf_yn,
     user_locale, item_status, insert_user, insert_time, update_user, update_time)
VALUES ('e2eLeave', 'onleave', 'LEAVE', 'STAFF', 'N', '휴직자', 'N', 'ko', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
       ('e2eOut', 'former', 'OUT', 'STAFF', 'N', '퇴직자', 'N', 'ko', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);

INSERT INTO now_login_user_info
    (oid, comp_oid, user_id, login_start_time, login_end_time, pass_word, password_salt, login_status,
     locked_yn, logged_count, pass_changed_time, two_factor_yn, item_status, insert_user, insert_time, update_user, update_time)
SELECT oid, 'corpcompany0001', user_id, 0, 0, RANDOM_UUID(), RANDOM_UUID(), login_state,
       'N', 0, 1700000000000, 'N', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000
FROM (VALUES ('e2eLeave', 'onleave', 'SLEEPER'), ('e2eOut', 'former', 'OUT')) AS accounts(oid, user_id, login_state);
