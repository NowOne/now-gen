INSERT INTO now_corp_group (oid,  parent_oid,  full_path,  node_depth,  group_type,  group_name,  group_id,  group_note,  sort_order,  item_status,  insert_user,  insert_time,  update_user,  update_time) VALUES
('corpgroup0001',  null, '/corpgroup0001', 0, 'COMPANY', '회사 그룹',  'company_root',  '회사 그룹',  0,  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpgroup0002',   'corpgroup0001', '/corpgroup0001/corpgroup0002', 1, 'COMPANY', '나우원 그룹',  'nowone',  '나우원 소속 그룹',  0,  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);

INSERT INTO now_corp_company (oid,  comp_name,  comp_id,  group_oid,  user_count,  comp_note,  subscribe_time,  unsubscribe_time,  subscribe_yn,  item_status,  insert_user,  insert_time,  update_user,  update_time) VALUES
('corpcompany0001',  '나우원',  'nowone',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0002',  'NowOne',  'bds',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0003',  '삼성전자',          'samsung',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0004',  'LG',                'lg',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0005',  '네이버',            'naver',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0006',  '반디에스앤씨5',  'bds5',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0007',  '반디에스앤씨6',  'bds6',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0008',  '반디에스앤씨7',  'bds7',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0009',  '반디에스앤씨8',  'bds8',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0010',  '반디에스앤씨9',  'bds9',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0011',  '반디에스앤씨10',  'bds10',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0012',  '반디에스앤씨11',  'bds11',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0013',  '반디에스앤씨12',  'bds12',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0014',  '반디에스앤씨13',  'bds13',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0015',  '반디에스앤씨14',  'bds14',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0016',  '반디에스앤씨15',  'bds15',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0017',  '반디에스앤씨16',  'bds16',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0018',  '반디에스앤씨17',  'bds17',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0019',  '반디에스앤씨18',  'bds18',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0020',  '반디에스앤씨19',  'bds19',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0021',  '반디에스앤씨20',  'bds20',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpcompany0022',  '반디에스앤씨21',  'bds21',  'corpgroup0002',  2,  'NowOne',  1566277486595,  0,  'Y',  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);
    