INSERT INTO now_corp_group
    (oid, full_path, node_depth, group_type, group_name, group_id, sort_order, item_status, insert_user, insert_time, update_user, update_time)
VALUES ('e2eGroup', '/e2eGroup', 0, 'COMPANY', '테스트 회사', 'e2egroup', 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);

INSERT INTO now_corp_company
    (oid, comp_name, comp_id, group_oid, user_count, subscribe_time, unsubscribe_time, subscribe_yn,
     item_status, insert_user, insert_time, update_user, update_time)
VALUES ('corpcompany0001', '회사 A', 'nowone', 'e2eGroup', 0, 0, 0, 'Y', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
       ('corpcompany0002', '회사 B', 'e2eb', 'e2eGroup', 0, 0, 0, 'Y', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);
