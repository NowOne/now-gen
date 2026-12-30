INSERT INTO now_am_role_subject
    (oid, role_oid, subject_type, subject_oid, subject_name, start_time, end_time, insert_user, insert_time, update_user, update_time)
VALUES ('e2eAdmin', 'roleoid0001', 'USER', 'sysuseroid', '관리자', 0, 4102441199000, 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);

INSERT INTO now_am_perm_subject
    (oid, perm_oid, subject_type, effect_type, subject_oid, subject_name, cascade_yn, cond_count,
     start_time, end_time, insert_user, insert_time, update_user, update_time)
VALUES ('e2eRead', 'permoid0001', 'USER', 'ALLOW', 'testoid', '조회 사용자', 'N', 0,
        0, 4102441199000, 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
       ('e2eDeny', 'permoid0001', 'USER', 'DENY', 'e2eDenied', '거부 사용자', 'N', 0,
        0, 4102441199000, 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);
