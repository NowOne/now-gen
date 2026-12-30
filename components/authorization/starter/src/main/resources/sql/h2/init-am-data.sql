INSERT INTO now_am_role_subject(oid, role_oid, subject_type, subject_oid, subject_name, start_time, end_time, insert_user, insert_time, update_user, update_time) VALUES
('rolesubj0001', 'roleoid0001', 'USER',  'sysuseroid', 'Bandisnc', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubj0002', 'roleoid0002', 'USER',  'useroid0001', '김X석', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubj0003', 'roleoid0003', 'USER',  'useroid0001', '김X석', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0001', 'roleoid0002', 'GROUP', 'deptoid0002', '연구소', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0002', 'roleoid0003', 'GROUP', 'deptoid0005', '개발본부', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0003', 'roleoid0002', 'GROUP', 'deptoid0007', '사업본부', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0004', 'roleoid0001', 'USER', 'testoid', '테스트', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_perm_subject(oid, perm_oid, subject_type, effect_type, subject_oid, subject_name, cascade_yn, cond_count, start_time, end_time, insert_user, insert_time, update_user, update_time) VALUES
('permsubj0001', 'permoid0001', 'GROUP', 'ALLOW',  'deptoid0002',  '연구소', 'Y', 2, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0002', 'permoid0002', 'USER', 'ALLOW', 'useroid0001',  '김봉X', 'N', 0, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0003', 'permoid0003', 'ATTR',  'ALLOW',   'ATTR',  'ATTR', 'N', 2, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0004', 'permoid0004', 'GROUP', 'ALLOW',  'deptoid0007', '사업본부', 'Y', 0, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0005', 'permoid0004', 'USER', 'DENY',  'useroid0013', '김도X', 'N', 0, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0006', 'permoid0001', 'USER', 'ALLOW', 'testoid',  '테스트', 'N', 0, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0007', 'permoid0002', 'USER', 'ALLOW', 'testoid',  '테스트', 'N', 0, 0, 4102441199000,'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_perm_subject_cond(oid, perm_subject_oid, cond_type, cond_oid, cond_name, insert_user, insert_time) VALUES
('permcond0001', 'permsubj0001', 'POSITION', 'positionoid06', '부장', 'sysuseroid', 1566277486595),
('permcond0002', 'permsubj0001', 'JOB', 'joboid05', '품질관리', 'sysuseroid', 1566277486595),
('permcond0003', 'permsubj0003', 'POSITION', 'positionoid03', '부사장', 'sysuseroid', 1566277486595),
('permcond0004', 'permsubj0003', 'GRADE', 'gradeoid09', '9호봉', 'sysuseroid', 1566277486595);
