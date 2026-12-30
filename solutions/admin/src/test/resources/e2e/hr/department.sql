INSERT INTO now_hr_group
    (oid, group_type, parent_oid, group_id, group_name, full_path, item_status, sort_order, node_depth,
     insert_user, insert_time, update_user, update_time)
SELECT id, kind, parent, code, title, path_name, 'ENABLED', idx, depth, 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000
FROM (VALUES ('DEPT', 'DEPT', NULL, 'dept', '부서', '/DEPT', 0, 0),
             ('SYSTEM_DEPT', 'DEPT', 'DEPT', 'system_dept', '시스템 부서', '/DEPT/SYSTEM_DEPT', 4, 1),
             ('deptoid0002', 'DEPT', 'DEPT', 'rnd', '연구소', '/DEPT/deptoid0002', 0, 1),
             ('deptoid0003', 'DEPT', 'deptoid0002', 'product', '제품개발팀', '/DEPT/deptoid0002/deptoid0003', 0, 2),
             ('deptoid0004', 'DEPT', 'deptoid0002', 'service', '서비스개발팀', '/DEPT/deptoid0002/deptoid0004', 1, 2),
             ('VG', 'VG', NULL, 'vg', '가상그룹', '/VG', 0, 0),
             ('e2eTeam', 'VG', 'VG', 'team', '검토 그룹', '/VG/e2eTeam', 0, 1))
    AS groups_data(id, kind, parent, code, title, path_name, idx, depth);

INSERT INTO now_hr_user
    (oid, user_id, user_status, user_division, dept_oid, user_email, email_vf_yn, user_name, phone_vf_yn,
     user_locale, item_status, insert_user, insert_time, update_user, update_time)
SELECT id, login_id, 'ACTIVE', 'STAFF', department, login_id || '@example.invalid', 'N', title, 'N',
       'ko', 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000
FROM (VALUES ('sysuseroid', 'bandisso', '관리자', 'deptoid0002'),
             ('testoid', 'test', 'Test(테스트)', NULL),
             ('e2eDenied', 'denied', '거부 사용자', NULL),
             ('e2eMember1', 'member1', '연구원 1', 'deptoid0002'),
             ('e2eMember2', 'member2', '연구원 2', 'deptoid0002'),
             ('e2eMember3', 'member3', '연구원 3', 'deptoid0002'),
             ('e2eMember4', 'member4', '연구원 4', 'deptoid0002'),
             ('e2eMember5', 'member5', '연구원 5', 'deptoid0002'),
             ('e2eLee1', 'leeone', '이서준', NULL),
             ('e2eLee2', 'leetwo', '이하늘', NULL),
             ('e2eKim', 'kimlee', '김이안', NULL))
    AS staff(id, login_id, title, department);

-- 브라우저가 검사하는 연구소 6명, 제품개발팀 1명, 서비스개발팀 2명. testoid는 새 소속 등록 대상이다.
INSERT INTO now_hr_group_user
    (oid, group_oid, user_oid, job_oid, org_yn, sort_order, join_time, start_time, end_time,
     item_status, insert_user, insert_time, update_user, update_time)
SELECT 'e2eLink' || idx, department, member_id, job, original, idx, 1700000000000, 1700000000000, 4102441199000,
       'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000
FROM (VALUES (1, 'deptoid0002', 'sysuseroid', 'joboid01', 'Y'),
             (2, 'deptoid0002', 'e2eMember1', 'joboid05', 'Y'),
             (3, 'deptoid0002', 'e2eMember2', 'joboid08', 'Y'),
             (4, 'deptoid0002', 'e2eMember3', 'joboid08', 'Y'),
             (5, 'deptoid0002', 'e2eMember4', 'joboid08', 'Y'),
             (6, 'deptoid0002', 'e2eMember5', 'joboid08', 'Y'),
             (7, 'deptoid0003', 'e2eMember1', 'joboid05', 'N'),
             (8, 'deptoid0004', 'e2eMember2', 'joboid08', 'N'),
             (9, 'deptoid0004', 'e2eMember3', 'joboid05', 'N'),
             (10, 'e2eTeam', 'e2eMember4', 'joboid08', 'N'))
    AS membership(idx, department, member_id, job, original);
