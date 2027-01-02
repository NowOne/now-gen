-- sql/h2/init-data.sql을 PostgreSQL로 옮긴 초기 데이터다.
-- database/postgres/schema.sql로 만든 스키마에 적재한다.
--   psql -X -v ON_ERROR_STOP=1 --single-transaction -f init-data.sql
-- 원본과의 차이(현행 DBML 스키마의 제약 반영):
-- 1. now_share_group, now_am_resource 자식 노드의 sort_order를 부모별 1..n으로 재부여했다(uk_*_sort_order).
-- 2. now_ct_client, now_ct_client_uri, now_ct_client_user에 comp_oid='corpcompany0001'을 추가했다(NOT NULL).
-- 3. now_am_resource res_menu_0016의 res_id를 corpcompany_view로 변경했다(uk_now_am_resource_res, res_url과 일치).

INSERT INTO now_corp_group (oid,  parent_oid, group_type,  group_name,  group_id,  group_note,  sort_order,  item_status,  insert_user,  insert_time,  update_user,  update_time) VALUES
('corpgroup0001',  null,         'COMPANY', '회사 그룹',  'company_root',  '회사 그룹',  0,  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('corpgroup0002',   'corpgroup0001', 'COMPANY', '나우원 그룹',  'nowone',  '나우원 소속 그룹',  0,  'ENABLED',  'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);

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

INSERT INTO now_share_group (oid, group_type, parent_oid, group_id, group_name, full_path, item_status, sort_order, node_depth, insert_user, insert_time, update_user, update_time) VALUES
('sharegroup0001', 'ROLE', null, 'role', '역할', '/sharegroup0001', 'ENABLED', 0, 0, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0002', 'PERM', null, 'perm', '권한', '/sharegroup0002', 'ENABLED', 0, 0, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0003', 'ROLE', 'sharegroup0001', 'system_role', '시스템 역할', '/sharegroup0001/sharegroup0003', 'ENABLED', 1, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0004', 'ROLE', 'sharegroup0001', 'application_role', '어플리케이션 역할', '/sharegroup0001/sharegroup0004', 'ENABLED', 2, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0005', 'ROLE', 'sharegroup0001', 'business_role', '비지니스 역할', '/sharegroup0001/sharegroup0005', 'ENABLED', 3, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0006', 'PERM', 'sharegroup0002', 'system_perm', '시스템 권한', '/sharegroup0002/sharegroup0006', 'ENABLED', 1, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0007', 'PERM', 'sharegroup0002', 'application_perm', '어플리케이션 권한', '/sharegroup0002/sharegroup0007', 'ENABLED', 2, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sharegroup0008', 'PERM', 'sharegroup0002', 'business_perm', '비지니스 권한', '/sharegroup0002/sharegroup0008', 'ENABLED', 3, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);

INSERT INTO now_share_server_key (oid, insert_time, insert_user, update_time, update_user, item_status, expired, expired_time, key_type, private_key, public_key, key_version) VALUES
('serverkey0001', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid', 'ENABLED', 'N', 0, 'ENCRYPT', '58uaD3EwME3QMaSMyYwPyfvDG_HYP-RfYPRtsx4K2g-xBWuiyfR18-DCmwh_b_ZoMMrKwtGpVGpmNt7BUpKztnXpVtJ62Xkyle3NyV67yi-_7wsDHzuMxMfel-SkRRqAvr4KgnUY0ChUCpAXVYPB36UdAR8jFjTzaow8v0RhxhP95dMtZANR3EEI1ELkTxifiSyl_5wQDHy1UsRa39ogzcuJ48lzskMtOJOdD9jZsQXcqH-NeFcAXdFJOXVdxRxldJ5dFSnAJ31MWP4O8UgaANYPReW1xypb1lU6V01D84cHqXo1DAsKuX9UHBDQ-I9DfZxbTD9Lc_Fzx3ejts6TZjpfUC2uws01RtpNvVFleVZqooguwSOKaFH7fPQilQ5j7ONZiTUd3-LW0Xv7O4o1RTl5K6gnJuHzibganxy6RXW5o-hRwpG6-YHK_9-p65j-MjaId6QRSOYKOK6BrBYRdZuBFauvmBFZF0N8N-02520Hm89V9FHfj-mzJRtBzeDL4BdkE3bFn9Tk1Vj-Ya_BBHxTF_Dwn5tdMMQ8ItwofG_IyCYrImMIYhnjnQA_O9QoWdPnuAq7iVzIizhSKwc4lAz53CiuUX078C6MemQhuHeH-A4iC8zyNFwoLlP81eTb1inUIFKLF4wQd03wzidDmdHfFn9rNIzmyGE2WtSilxPhC0L6GhZ_rvgxUYlRwwhbE6ssNGzYD2lXFK0NIqsd0yk97gG9WMpg0n4Thk54cn2hPej-JxHHo9H7ruAl98b0pzw532vp3ohyPre7OOXDn8OzGf3Z1xNrnFON70DR2kDKO05uL8LtTMRP3tSK4YP0nMklbfbZSOkqs4X55HGNM3bpxaLkQCXJZsd8bEnLLvN-9-cnaKJBWX07ZmMAcq-6Nc-1nEJagSXvzE9PfZ_V7_d-TDqHZx1Bd8lIOAj8UBFUULh4Y3OopCutPJw1xaGEZBXsNAiNA_fHcxKRJk6kKhUm6ycUl447hFUW8qFdiz9k1cGV3oMrYeyoP8KuLD8IYHEf4EGDR1RMSDSwu4TGZziihPHSH89RVO0Ilbg3ETBHjYcU9HI8f7UUNQha1KwT82QwDZnBkh9MEpN-CmQmw6LYUS_lHaVnVHzKs-43tRdlcoIfO9DnuaTLnf1GPNHIGFJxd3sEOMs0wYuWAjAfEYN675_9O_sk_LD8hImGW2hf9jE1Ohy39i6CCXlDKlBGwB1xyh9qBrR0yoGoFLQku0dsi1JfHfXGily3E333vDV0KGZ70P5qUVC7FKmKNc2zDnYqoonxwAf5ECPe5VpQV3lRJ0gpgcZA_fRhenbyZdcfA9lN-wC8MbBMBqFyxSI6-twd80SfmkjsJ5MVsdm_43P-xpAu_TmI7NsVxYvKFdPadvykm379Vli2HZ4boWLHOGDschPPFJLL3Lej7dMtT2ttP0NEdIkNA2OXxsx-DvmUg9sNuhhI0E3Q3CujT-U4HlO9If2YLGbKOB64dmd2FG7QSt4rt8g_59GS-0rHUACyIdfrc2x41_WJ_ahLXVvKTsuCWdMFqRdKikle1244EvsIIQiIoErO9x_2evDBVWVQiml6NrFI9SMIbMiXYTHLTrBBtUi88NIhZVNiSq33FwaUZFtzHEpz44M2LAuVwOTq:f7QYUFrQumJmLJlH1BKmrQ', 'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAld3iVV1qKjd_V2C9jDMFBTP-abxNeBLDLbYOMXdvSSkscZEgbMbQhQBhCaSpY6df0AuAzp098bAQqLEkbz7RxvrA8fMHMXkeMUfc-eTLrB-TwhlmBkHII6YsgedYZ6RmGUgth35mHU5VseKV-K8BIhtKBZUyKh4cSMEBkcyVfBScVbL9GcxD-4gA-NHRL2JKo46eWQ9_S_DLijbuusiVsXSiUM1zn432wKvRheZpRZe_n4JHKSFR0mA3HB0Fy8SzXReZ2cDz5kiSr62__mcYJSAq-SVTgo0aTVZtY0-iR9hloxXBDiJayWV8uAyv8RdjB1d4qbg4ANQLDG5-y6hnvwIDAQAB', 1),
('serverkey0002', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid', 'ENABLED', 'N', 0, 'SIGN', 'QFnWUJQIJ8JJmS_ftWonARyie77aGx9ZZ0m9HI_QuIE74IxzCmQ6AlmgCT-hzcTvym1xdhzH60w4HVwoitIQDcLG7PFjgylQnh8jhvUM5mSrEdnEAV2jNKhDx6nWXQZ2ZDtdwM54c2AZhmhDpR5GJ-v_lbos7qY3h8vfYfk08dL0SPtRNPNcqU7P7-Q3HZ9HNY3x-ejCV21zv-GPSiBsYW-66qyytUgCTumdpIrs4nilK3KBvTxmqGPIjQvvHdmIC8lgPsqOl-7nj2OskeUz6131wjoXvmYj1OSd_d3odkNdRrI_D2Xdi0dBWVZCy3V9JwnFSPgXAnbJNMnASeklXzzxLYoQEljCUbCpS3hpIL_Kq-sdf_DgX9toEmjelmKCJm-x005sC3KkivRRNNrO8tiGnfqfaexx5AMgBx-kbjbUwhWvpom8Oc6mhgUn834i9lJwPYWyiExN4Ux5_ok2qxIJAoldXnUHOVFfw6SVeJBKZ5SBhnpno8WHHqXcbG-OskbwidFapAdex3-Y1hVwAY3T8JOGJBNcE17fRYrqCoJA4RqaH1XpYB8Z6obz4lFl6CXRohV6b2iOunwdKjSMmZHdelJGWmVon8xez54amb_Khvr57mcbfHfKVj8jpXFNRtevvPep6bQjcmt5tL8_iNBc2xv54uvC-XJczUTPoomMzU6VXMWJOByC5Ns3JyMsAvyGLUGF2h4XFKlJ9xpAQ9xRsQmAGX6efGzja7urH7MFH-DjOAQL3aKBOaktSuwAc1Gb7xoRwkyxJJulQC6tS8xkC9b-johRgo7i6QDwlo2zqsD6CE1UYcEXkc_pKmxdTyfoxa4Lccxj7jw2cIwYjR_RDT0Wzq85okX3uBn3DTeEJ-hwv7-DKDHrHI2b45_Z6NQu7NzqjW36budXI8LR-0UNN6eXE-D5ImIFg8qa9aD5VPx7cjfCU2UScjRxaJrkjrFNa5DMApw9LG_R1fs8Fj72G9beNUJE1kMkp08Vbi1fHBPkuGrCepUhJpGwKXEQryYM-MeqvmIsD_iZkscevDa19Il17vFlTQpLhKIqB25QmEaVoNOUq-gYW0l0KOHA3xpLAJe9OVuytuH5ZSNWLiKCFs-2-ayMnWWKt034W-ZnqJ6wfAqnZS49KnHl6_eW4Tq2DgRTlQ69DecboAmQd_dDKZPJbcbF-yGJrplRtLyq17bAJTjm0YTmOqDzzzakz040RrjEqlk7ALH12XW34XI9eKN8I5NZEWLHLuDZ2oGrmkX2TX0PvyHJF8Sh2uZEb0EAM0OyVoDYB24ttNEUI5JwFkw7w-xNjC0gg1fYfog5td63_K9OAb_k2eXesrNrENHJdbP6KENWDLYu6LbJsWwakyPd6v0hZW3phgDurCPlTBmPKOKql4hjkgtRi5-QcfOrEOtHChaxM3pEs_Vp1nGapgns6-0fDzOwWzidpgpB3NwsQCXz5eakGe9_pQXSUZRCiLNH-DHh4CBXB_e171_B2yLeNNYwJnNOQ6WDH0ctf86sm4Xa3YW_v0iRcXFBU0pkg9HY8FqoYhfT655ygDBQTeDaNP_kywq60phHQMPNbmP8QCHWBm7XxFVCauTiKrb1f_SbxQ3nOKBDVdI4CBV709cFeHVk38XMOzD0TYUq:trQC2e_cJIfTzIO36fojvw', 'MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAqYf0MJSMayb6sRJyyqHpO0KS-yQDi4-05q1fN2c-CvTSfU6HDcJ69Q-Ta8MPA9UJ-TnaUbCml4Y6A6ZrkSwyI3U2IxkWTTFwN9AdnYEwV1cfD7kzbd9r-eoP6Plp2W-kW8ieQkNNuZ07-uxan98wWSnUSOaTXHIsPpcJKWC8IwS--XKSyd4J-jUHcqCYd0R8BoLeeHfZe2B3Cr8bW7j1_GgZa9QDBSFvCSGmrPXiclWz7IUynRQcWrw9zwyQBaLdGmaCFIL3lqdTHEM-1pmlW2_Q0z3-JpmUdYTyD9h_Zt6OS_k7Q2sH7BDL-aBE8rSHe1wKqNDwB9bz8f5vqOOLMwIDAQAB', 1);

INSERT INTO now_share_code (oid, code_type,  code,  code_name,  sort_order,  item_status,  insert_user,  insert_time,  update_user,  update_time) VALUES
('positionoid01', 'POSITION', 'CHAIRMAN', '회장',   1, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid02', 'POSITION', 'PRESIDENT', '사장',  2, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid03', 'POSITION', 'VICE_PREST', '부사장',   3, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid04', 'POSITION', 'MNG_DIRECTOR', '상무',   4, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid05', 'POSITION', 'DIRECTOR', '이사', 5, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid06', 'POSITION', 'DEPT_MNG', '부장',  6, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid07', 'POSITION', 'MANAGER', '과장',  7, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid08', 'POSITION', 'ASSI_MANAGER', '대리',  8, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid09', 'POSITION', 'SENIOR_STAFF', '주임',   9, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid10', 'POSITION', 'STAFF', '사원',  10, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('positionoid11', 'POSITION', 'INTERN', '인턴',  11, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('dutyoid01', 'DUTY',  'CEO', '대표이사',  1 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid02', 'DUTY',  'CTO', '최고기술책임자',  2 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid03', 'DUTY',  'CFO', '최고재무책임자',  3 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid04', 'DUTY',  'CMO', '최고마케팅책임자',  4 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid05', 'DUTY',  'COO', '최고운영책임자',  5 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid06', 'DUTY',  'CIO', '최고정보책임자',  6 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid07', 'DUTY',  'CHRO', '최고인사책임자',  7 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid08', 'DUTY',  'CSO', '최고보안책임자',  8 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid09', 'DUTY',  'CDO', '최고데이터책임자',  9 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid10', 'DUTY',  'ADVISOR', '고문',  10 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid11', 'DUTY',  'RESIDING_ADVISOR', '상근고문',  11 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid12', 'DUTY',  'AUDITING_ADVISOR', '감사',  12 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid13', 'DUTY',  'EXECUTIVE', '임원',  13 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid14', 'DUTY',  'CENTER_LEADER', '센터장',  14 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid15', 'DUTY',  'TEAM_LEADER', '팀장',  15 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid16', 'DUTY',  'DEPARTMENT_LEADER', '부서장',  16 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid17', 'DUTY',  'SECTION_CHIEF', '계장',  17 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('dutyoid18', 'DUTY',  'TEAM_MEMEBER', '팀원',  18 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('gradeoid01', 'GRADE',  'FIRST', '1호봉',  1 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid02', 'GRADE',  'SECOND', '2호봉',  2 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid03', 'GRADE',  'THIRD', '3호봉',  3 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid04', 'GRADE',  'FOURTH', '4호봉',  4 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid05', 'GRADE',  'FIFTH', '5호봉',  5 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid06', 'GRADE',  'SIXTH', '6호봉',  6 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid07', 'GRADE',  'SEVENTH', '7호봉',  7 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid08', 'GRADE',  'EIGHTH', '8호봉',  8 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid09', 'GRADE',  'NINTH', '9호봉',  9 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('gradeoid10', 'GRADE',  'TENTH', '10호봉',  10 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('joboid01', 'JOB',  'HR', '인사',  1 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid02', 'JOB',  'ACCOUNT', '회계',  2 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid03', 'JOB',  'FINANCE', '재무',  3 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid04', 'JOB',  'MANAGEMENT', '총무관리',  4 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid05', 'JOB',  'QA', '품질관리',  5 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid06', 'JOB',  'SALES', '영업',  6 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid07', 'JOB',  'OVERSEAS_SALES', '회외영업',  7 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid08', 'JOB',  'PURCHASING', '구매',  8 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid09', 'JOB',  'PRODUCTION', '생산',  9 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid10', 'JOB',  'RND', '연구개발',  10 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid11', 'JOB',  'SOL', '솔루션',  11 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid12', 'JOB',  'MARKETING', '마케팅',  12 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('joboid13', 'JOB',  'SI', 'SI', 13 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('usertypeoid01', 'EMPL_TYPE',  'FULLTIME', '임직원', 1 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('usertypeoid02', 'EMPL_TYPE',  'DISPATCH', '파견',  2 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('usertypeoid03', 'EMPL_TYPE',  'PARTTIME', '시간제',  3 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('usertypeoid04', 'EMPL_TYPE',  'CONTRACT', '계약직',  4 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('usertypeoid05', 'EMPL_TYPE',  'FREELANCE', '프리랜서',  5 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('usertypeoid06', 'EMPL_TYPE',  'TEMP', '임시직',  6 , 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);  

INSERT INTO now_hr_user (oid, user_id, user_status, user_division, dept_oid, user_email, email_vf_yn, user_name, hand_phone, phone_vf_yn, user_gender, user_locale, grade_oid, position_oid, duty_oid, item_status, insert_user, insert_time, update_user, update_time) VALUES
('testoid', 'test', 'ACTIVE', 'STAFF', 'dept00001', 'test@test.net', 'N', 'Test(테스트)', '010-1234-1234', 'N', 'M', 'ko', 'gradeoid01', 'positionoid01', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sysuseroid', 'bandisso', 'ACTIVE', 'STAFF', 'dept00001', 'bandisnc@bandisnc.com', 'N', 'Bandisnc', '010-1234-1234', 'N', 'M', 'ko', 'gradeoid02', 'positionoid02', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0001', 'bskim', 'ACTIVE', 'STAFF', 'dept00001', 'bskim@bandisnc.com', 'N', '김봉석', '010-1201-1234', 'N', 'M', 'ko', 'gradeoid09', 'positionoid03', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0002', 'nowone', 'ACTIVE', 'STAFF', 'dept00001', 'nowone@bandisnc.com', 'N', '이현균', '010-1202-1234', 'N', 'M', 'ko', 'gradeoid06', 'positionoid06', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0003', 'kimbs', 'ACTIVE', 'STAFF', 'dept00001', 'kimbs@bandisnc.com', 'N', '김병수', '010-1203-1234', 'N', 'M', 'ko', 'gradeoid04', 'positionoid11', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0004', 'ryusc', 'ACTIVE', 'STAFF', 'dept00001', 'ryusc@bandisnc.com', 'N', '류성찬', '010-1204-1234', 'N', 'M', 'ko', 'gradeoid03', 'positionoid10', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0005', 'msleegamin', 'ACTIVE', 'STAFF', 'dept00001', 'msleegamin@bandisnc.com', 'N', '이가민', '010-1205-1234', 'N', 'F', 'ko', 'gradeoid03', 'positionoid12', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0006', 'island0413', 'ACTIVE', 'STAFF', 'dept00001', 'island0413@bandisnc.com', 'N', '이창연', '010-1206-1234', 'N', 'M', 'ko', 'gradeoid09', 'positionoid10', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0007', 'adoni153', 'ACTIVE', 'STAFF', 'dept00001', 'adoni153@bandisnc.com', 'N', '김종국', '010-1207-1234', 'N', 'M', 'ko', 'gradeoid07', 'positionoid07', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0008', 'gkgus93', 'ACTIVE', 'STAFF', 'dept00001', 'gkgus93@bandisnc.com', 'N', '하현승', '010-1208-1234', 'N', 'M', 'ko', 'gradeoid07', 'positionoid07', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0009', 'silver2664', 'ACTIVE', 'STAFF', 'dept00001', 'silver2664@bandisnc.com', 'N', '이용제', '010-1209-1234', 'N', 'M', 'ko', 'gradeoid05', 'positionoid10', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0010', 'jhlee07', 'ACTIVE', 'STAFF', 'dept00001', 'jhlee07@bandisnc.com', 'N', '이주형', '010-1210-1234', 'N', 'M', 'ko', 'gradeoid02', 'positionoid12', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0011', 'cjh', 'ACTIVE', 'STAFF', 'dept00001', 'cjh@bandisnc.com', 'N', '최재홍', '010-1211-1234', 'N', 'M', 'ko', 'gradeoid01', 'positionoid13', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0012', 'oht', 'ACTIVE', 'STAFF', 'dept00001', 'oht@bandisnc.com', 'N', '오현택', '010-1212-1234', 'N', 'M', 'ko', 'gradeoid01', 'positionoid08', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0013', 'dowon', 'ACTIVE', 'STAFF', 'dept00001', 'dowon@bandisnc.com', 'N', '김도원', '010-1212-1234', 'N', 'M', 'ko', 'gradeoid02', 'positionoid12', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0014', 'ehddlr773', 'ACTIVE', 'STAFF', 'dept00001', 'ehddlr773@bandisnc.com', 'N', '장동익', '010-1214-1234', 'N', 'M', 'ko', 'gradeoid01', 'positionoid10', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0015', 'hyeonglae.jung', 'ACTIVE', 'STAFF', 'dept00001', 'hyeonglae.jung@bandisnc.com', 'N', '정형래', '010-1215-1234', 'N', 'M', 'ko', 'gradeoid02', 'positionoid08', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0016', 'kkk253', 'ACTIVE', 'STAFF', 'dept00001', 'kkk253@bandisnc.com', 'N', '김경민', '010-1216-1234', 'N', 'F', 'ko', 'gradeoid04', 'positionoid11', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0017', 'hsung8', 'ACTIVE', 'STAFF', 'dept00001', 'hsung8@bandisnc.com', 'N', '성현아', '010-1217-1234', 'N', 'F', 'ko', 'gradeoid01', 'positionoid13', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0018', 'hysun11', 'ACTIVE', 'STAFF', 'dept00001', 'hysun11@bandisnc.com', 'N', '홍용선', '010-1218-1234', 'N', 'M', 'ko', 'gradeoid02', 'positionoid07', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0019', 'hojoong200', 'ACTIVE', 'STAFF', 'dept00001', 'hojoong200@bandisnc.com', 'N', '이호중', '010-1219-1234', 'N', 'M', 'ko', 'gradeoid04', 'positionoid07', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0020', 'jsy', 'ACTIVE', 'STAFF', 'dept00001', 'jsy@bandisnc.com', 'N', '여주석', '010-1220-1234', 'N', 'M', 'ko', 'gradeoid01', 'positionoid06', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0021', 'ssj', 'ACTIVE', 'STAFF', 'dept00001', 'ssj@bandisnc.com', 'N', '신승진', '010-1221-1234', 'N', 'M', 'ko', 'gradeoid01', 'positionoid07', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0022', 'jmkim', 'ACTIVE', 'STAFF', 'dept00001', 'jmkim@bandisnc.com', 'N', '김정민', '010-1222-1234', 'N', 'M', 'ko', 'gradeoid02', 'positionoid07', null, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);
       
    
INSERT INTO now_hr_user_meta (oid, user_oid,  meta_type, meta_value, meta_name,  item_status,  insert_user,  insert_time,  update_user,  update_time) VALUES
('usermeta01', 'sysuseroid', 'COMMON', 'test', '테스트 키', 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('usermeta02', 'sysuseroid', 'COMMON', '30', '나이', 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);
 

INSERT INTO now_hr_group (oid, group_type, parent_oid, group_id, group_name, full_path, item_status, sort_order, node_depth, insert_user, insert_time, update_user, update_time) VALUES
('DEPT', 'DEPT', null, 'dept', '부서', '/DEPT', 'ENABLED', 0, 0, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('VG', 'VG', null, 'vg', '가상그룹', '/VG', 'ENABLED', 0, 0, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0002', 'DEPT', 'DEPT', 'rnd', '연구소', '/DEPT/deptoid0002', 'ENABLED', 0, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0003', 'DEPT', 'deptoid0002', 'rnd_item', '제품개발팀', '/DEPT/deptoid0002/deptoid0003', 'ENABLED', 0, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0004', 'DEPT', 'deptoid0002', 'rnd_svce', '서비스개발팀', '/DEPT/deptoid0002/deptoid0004', 'ENABLED', 1, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0005', 'DEPT', 'DEPT', 'dev', '개발본부', '/DEPT/deptoid0005', 'ENABLED', 2, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0006', 'DEPT', 'deptoid0005', 'dev_devl', '개발팀', '/DEPT/deptoid0005/deptoid0006', 'ENABLED', 0, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0007', 'DEPT', 'DEPT', 'bds_bsn', '사업본부', '/DEPT/deptoid0007', 'ENABLED', 3, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0008', 'DEPT', 'deptoid0007', 'bsn_sol', '솔루션영업팀', '/DEPT/deptoid0007/deptoid0008', 'ENABLED', 0, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0009', 'DEPT', 'deptoid0007', 'bsn_dst', '유통사업팀', '/DEPT/deptoid0007/deptoid0009', 'ENABLED', 1, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0010', 'DEPT', 'deptoid0007', 'bsn_mkt', '마케팅영업지원', '/DEPT/deptoid0007/deptoid0010', 'ENABLED', 2, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0011', 'DEPT', 'deptoid0007', 'bsn_si', 'SI사업팀', '/DEPT/deptoid0007/deptoid0011', 'ENABLED', 3, 2, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0012', 'DEPT', 'DEPT', 'mng_spt', '경영지원팀', '/DEPT/deptoid0012', 'ENABLED', 4, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptoid0013', 'DEPT', 'DEPT', 'ext', '외부조직', '/DEPT/deptoid0013', 'ENABLED', 5, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('vgoid0002', 'VG', 'VG', 'vgtest', '테스트', '/VG/vgoid0002', 'ENABLED', 0, 1, 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);



INSERT INTO now_hr_group_meta (oid, group_oid,  meta_type, meta_value, meta_name,  item_status,  insert_user,  insert_time,  update_user,  update_time) VALUES
('deptmeta01', 'deptoid0002', 'COMMON',  'TEST', '테스트 키', 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptmeta02', 'deptoid0002', 'COMMON',  '010-000-1000', '전화번호', 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);

INSERT INTO now_hr_group_user (oid, group_oid, user_oid, job_oid, org_yn, sort_order, other_note, join_time, start_time, end_time, item_status, insert_user, insert_time, update_user, update_time) VALUES
('deptuser0001', 'deptoid0002', 'sysuseroid', 'joboid01', 'Y', 0, '원래소속', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0002', 'deptoid0005', 'sysuseroid', 'joboid01', 'N', 0, '겸직', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0003', 'deptoid0002', 'useroid0002', 'joboid05', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0004', 'deptoid0002', 'useroid0003', 'joboid08', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0005', 'deptoid0002', 'useroid0004', 'joboid08', 'Y', 2, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0006', 'deptoid0002', 'useroid0001', 'joboid08', 'N', 3, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0007', 'deptoid0002', 'useroid0005', 'joboid08', 'N', 4, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0008', 'deptoid0003', 'useroid0004', 'joboid05', 'N', 0, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0009', 'deptoid0004', 'useroid0003', 'joboid08', 'N', 1, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser0010', 'deptoid0004', 'useroid0002', 'joboid05', 'N', 0, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('deptuser10', 'deptoid0005', 'useroid0006', 'joboid05', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser11', 'deptoid0005', 'useroid0005', 'joboid08', 'N', 1, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser12', 'deptoid0006', 'useroid0007', 'joboid08', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser13', 'deptoid0006', 'useroid0008', 'joboid08', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser14', 'deptoid0006', 'useroid0009', 'joboid08', 'Y', 2, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser15', 'deptoid0006', 'useroid0010', 'joboid08', 'Y', 3, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser16', 'deptoid0006', 'useroid0011', 'joboid08', 'Y', 4, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('deptuser17', 'deptoid0007', 'useroid0022', 'joboid04', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser18', 'deptoid0007', 'useroid0012', 'joboid06', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser19', 'deptoid0007', 'useroid0001', 'joboid08', 'N', 2, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser20', 'deptoid0007', 'useroid0005', 'joboid08', 'N', 3, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser21', 'deptoid0008', 'useroid0013', 'joboid08', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser22', 'deptoid0008', 'useroid0014', 'joboid08', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser23', 'deptoid0009', 'useroid0015', 'joboid06', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser24', 'deptoid0010', 'useroid0016', 'joboid05', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser25', 'deptoid0010', 'useroid0017', 'joboid08', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser26', 'deptoid0011', 'useroid0018', 'joboid05', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser27', 'deptoid0011', 'useroid0019', 'joboid08', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('deptuser28', 'deptoid0012', 'useroid0005', 'joboid08', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser29', 'deptoid0012', 'useroid0001', 'joboid05', 'N', 1, 'test', 1582273490607, 1582273490607, 1893456000000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),

('deptuser30', 'deptoid0013', 'useroid0020', 'joboid05', 'Y', 0, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('deptuser31', 'deptoid0013', 'useroid0021', 'joboid05', 'Y', 1, 'test', 1582273490607, 1582273490607, 4102441199000, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);



INSERT INTO now_login_user_info (oid, comp_oid, user_id, login_start_time, login_end_time,  pass_word, password_salt, login_status, locked_yn, logged_count, two_factor_yn, item_status, insert_user, insert_time, update_user, update_time) VALUES
('testoid', 'corpcompany0001', 'test', 0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N', 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('sysuseroid', 'corpcompany0001', 'bandisso',  0, 0, 'bb1bae392009f07512c7188b30624a012e34277225f25318f33d935ccddb75e7cab2e615969d52691862cd116881d45af2614a7bc03ab772195af9702d9fd6ed', 'o5KdSOKSVLYZiWemPpXDXnhLHJAtJAYFwymDh6G25ZQ','ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0001', 'corpcompany0001', 'bskim', 0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N', 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0003', 'corpcompany0001', 'kimbs',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0004', 'corpcompany0001', 'ryusc',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0005', 'corpcompany0001', 'msleegamin',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0006', 'corpcompany0001', 'island0413',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0007', 'corpcompany0001', 'adoni153',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0008', 'corpcompany0001', 'gkgus93',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0009', 'corpcompany0001', 'silver2664',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0010', 'corpcompany0001', 'jhlee07',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0011', 'corpcompany0001', 'cjh',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0012', 'corpcompany0001', 'oht',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0013', 'corpcompany0001', 'dowon',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0014', 'corpcompany0001', 'ehddlr773',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0015', 'corpcompany0001', 'hyeonglae.jung',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0016', 'corpcompany0001', 'kkk253',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0017', 'corpcompany0001', 'hsung8',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0018', 'corpcompany0001', 'hysun11',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0019', 'corpcompany0001', 'hojoong200',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0020', 'corpcompany0001', 'jsy',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0021', 'corpcompany0001', 'ssj',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607),
('useroid0022', 'corpcompany0001', 'jmkim',  0, 0, '4b925ba2806478fed5ff95476615936cf16263c0a48bb666f040893f608c1df982961ff7b293e58c25ce1f83a325e4c64bbe0e5849c4b7fff071eba41ac35bdf', 'lpY6TFJi3lZKsZx6c3zJb5c01gjOQGyX-lh1u_Y6jxE', 'ACTIVE', 'N', 0, 'N','ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1582273490607);


INSERT INTO now_login_alk (oid, comp_oid, alk_type, alk_site, alk_id, user_oid, user_id,  item_status, insert_time, insert_user, update_time, update_user) VALUES
    ('loginalk0001', 'corpcompany0001', 'GPKI', 'normal', 'test-gpkiid', 'sysuseroid', 'test', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid');
 
 
INSERT INTO now_ct_client (oid, comp_oid, group_oid, client_id, start_time, end_time, client_valid_time, insert_time, insert_user, update_time, update_user, check_uri_yn, check_user_yn, check_ip_yn, two_factor_yn, item_status, client_name, client_app, client_secret, grant_types) VALUES
    ('client0001', 'corpcompany0001', 'ROOT', 'sso_client',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'SSO 서버 클라이언트', 'SSO', 'i7O04iZmaoAPrQb7u7pb2jkdGflULqj2r3GipOVYfAUjR03pqDygw9faJyOtzSxk0jpqg5S-l2m87mhdVqNbpLd6QYS6jP3TS8LVqbycY7U:-8QJiXT3pSEzOG5Rzb9sJw', 'authorization_code'),
    ('client0002', 'corpcompany0001', 'ROOT', 'test_client_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED', '테스트 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'authorization_code, password, sso_sid, refresh_token'),
    ('client0003', 'corpcompany0001', 'ROOT', 'oauth_test_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'Oauth 테스트 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'authorization_code, password, implicit, client_credentials, refresh_token, sso_sid'),
    ('client0004', 'corpcompany0001', 'ROOT', 'oauth_client_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'Oauth Security 테스트 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'authorization_code, password, implicit, client_credentials, refresh_token, sso_sid'),
    ('client0005', 'corpcompany0001', 'ROOT', 'jsp_client_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'JSP테스트 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'authorization_code, password, sso_sid'),
    ('client0006', 'corpcompany0001', 'ROOT', 'servertoserver_client_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin',  'N', 'N', 'N', 'N', 'ENABLED', '서버 호출 테스트 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'client_credentials'),
    ('client0007', 'corpcompany0001', 'ROOT', 'test2_client_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  '테스트2 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'authorization_code, password, sso_sid'),
    ('client0008', 'corpcompany0001', 'ROOT', 'oidc_mobild_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'OIDC 모바일 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'sso_sid,authorization_code,refresh_token'),
    ('client0009', 'corpcompany0001', 'ROOT', 'worksmobile.com',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  '네이버 Saml entityId', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'sso_sid'),
    ('client0010', 'corpcompany0001', 'ROOT', 'http://sp1.nowone.com/saml/metadata',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'test saml sp1', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'sso_sid'),
    ('client0011', 'corpcompany0001', 'ROOT', 'http://sp2.nowone.com/saml/metadata',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED',  'test saml sp1', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'sso_sid'),
    ('client0012', 'corpcompany0001', 'ROOT', 'mobile_client_id',  0, 0, 0, 1566277486595, 'admin', 1566277486595, 'admin', 'N', 'N', 'N', 'N', 'ENABLED', 'Oauth Security 테스트 클라이언트', 'SSO', 'PPtGcOXjLa7KDagNetD9T6F5JiOk9v9kNhVK24vFixqDOIAWsdUaUXMam3BYHv-C-74Wt_taOziS6ne5F-uT5VOoRfnS2I3H1Q-rjRBi1X8:FInQ9rlYAVYDhgH4L1Brxg', 'authorization_code, password, implicit, client_credentials, refresh_token, sso_sid');
  
INSERT INTO now_ct_client_uri (oid, comp_oid, client_oid, uri_type, client_uri, item_status, insert_time, insert_user, update_time, update_user) VALUES
    ('clienturi0001', 'corpcompany0001', 'client0001', 'AUTH_RESULT', '/api/sso/token', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0002', 'corpcompany0001', 'client0002', 'AUTH_URL', 'http://sso.bds.com:9092/sso/auth/form/to/server', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0003', 'corpcompany0001', 'client0002', 'AUTH_RESULT', 'http://sso.bds.com:9092/sso/auth/result', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0004', 'corpcompany0001', 'client0002', 'AUTH_TWOFACT_URL', 'http://sso.bds.com:9092/sso/twofactor/form', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0005', 'corpcompany0001', 'client0003', 'AUTH_URL', 'http://sso.bds.com:9092/sso/auth/form/to/server', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0006', 'corpcompany0001', 'client0003', 'AUTH_RESULT', 'http://sso.bds.com:9092/oauth/authcode', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0007', 'corpcompany0001', 'client0003', 'AUTH_TWOFACT_URL', 'http://sso.bds.com:9092/sso/twofactor/form', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0008', 'corpcompany0001', 'client0004', 'AUTH_URL', 'http://sso.bds.com:9092/sso/auth/form/to/server', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0009', 'corpcompany0001', 'client0005', 'AUTH_RESULT', 'http://client1.bandisso.com:8080/loginResult.jsp', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0010', 'corpcompany0001', 'client0004', 'AUTH_RESULT', 'http://sso.bds.com:9443/login/oauth2/code/idsvr', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0011', 'corpcompany0001', 'client0007', 'AUTH_URL', 'http://client1.bandisso.com:9095/sso/auth/form/to/server', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0012', 'corpcompany0001', 'client0007', 'AUTH_RESULT', 'http://client1.bandisso.com:9095/sso/auth/result', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid'),
    ('clienturi0013', 'corpcompany0001', 'client0008', 'AUTH_RESULT', 'http://172.20.86.34/users/auth/openid_connect/callback', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid');

INSERT INTO now_ct_client_user (oid, comp_oid, client_oid, user_oid, item_status, insert_time, insert_user, update_time, update_user) VALUES
    ('clientuseroid0001', 'corpcompany0001', 'client0001', 'sysuseroid', 'ENABLED', 1566277486595, 'sysuseroid', 1566277486595, 'sysuseroid');    
   
INSERT INTO now_share_config (oid, group_oid, config_id, config_value, item_status, config_title, insert_time, insert_user, update_time, update_user) VALUES
    ('config0001', 'admin', 'admin.login.two.factor.check', 'true', 'ENABLED', '관리자 로그인 2차인증 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0002', 'admin', 'admin.password.change.period', '180', 'ENABLED', '관리자 비밀번호 변경기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0003', 'admin', 'admin.password.max.fail.count', '5', 'ENABLED', '관리자 비밀번호 최대 실패 회수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0004', 'admin', 'admin.unlock.auto.period', '1', 'ENABLED', '관리자 잠길경우 자동으로  unlock 되는 시간(분) 1보다 크면', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0067', 'admin', 'admin.login.user.status.check', 'false', 'ENABLED', '관리자 로그인 시 사용자 상태여부 체크', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0005', 'audit', 'audit.log.use', 'true', 'ENABLED', '감사 로그 기록 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0006', 'audit', 'audit.log.max.size', '1000', 'ENABLED', 'sso audit log 최대 용량 (MB)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0007', 'audit', 'audit.log.sendmail.percent', '80', 'ENABLED', 'sso audit log 경고 메일 발송 (%)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0008', 'audit', 'audit.log.remove.percent', '90', 'ENABLED', 'sso audit log 삭제 한계 (%)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0009', 'audit', 'audit.log.remove.period', '12', 'ENABLED', 'SSO Audit Log 유지 기간(달)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0010', 'user', 'user.unlock.auto.period', '0', 'ENABLED', '사용자 잠길경우 자동으로  unlock 되는 시간(분) 1보다 크면', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0011', 'user', 'userid.min.length', '5', 'ENABLED', '사용자 아이디 최소 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0012', 'user', 'userid.max.length', '30', 'ENABLED', '사용자 아이디 최대 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0013', 'user', 'userid.first.english.count', '1', 'ENABLED', '사용자 아이디 처음 영어 알파벳 사용 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0014', 'user', 'userid.check.pattern', '^[a-zA-Z0-9]*$', 'ENABLED', '사용자 아이디 검사 정규식 ', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0064', 'user', 'user.sleeper.check.period', '365', 'ENABLED', '휴번계정 검사 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0065', 'user', 'user.info.remove', 'true', 'ENABLED', '사용자 삭제시 사용자정보 삭제 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0066', 'user', 'user.add.init.status', 'INIT', 'ENABLED', '사용자 등록 시 초기상태', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0068', 'user', 'user.check.valid.after.password', 'false', 'ENABLED', '비밀번호 검사 전에 사용자 유효한지 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0015', 'password', 'password.lower.case.count', '1', 'ENABLED', '비밀번호 알파벳 소문자 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0016', 'password', 'password.min.length', '10', 'ENABLED', '비밀번호 최소 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0017', 'password', 'password.max.length', '30', 'ENABLED', '비밀번호 최대 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0018', 'password', 'password.inputable.special.characters', '`~!@#$%^&*()-_=+[]{};:''"\|,.<>/?', 'ENABLED', '입력할 수 툭수 문자열', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0019', 'password', 'password.special.characters.count', '1', 'ENABLED', '비밀번호 특수 문자  개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0020', 'password', 'password.non.repeatable.count', '3', 'ENABLED', '똑같은 문자 반복 회수 제한', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0021', 'password', 'password.number.count', '1', 'ENABLED', '비밀번호 숫자 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0022', 'password', 'password.recent.check.count', '3', 'ENABLED', '최근 사용한 비밀번호 입력불가 수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0023', 'password', 'password.upper.case.count', '0', 'ENABLED', '비밀번호 알파벳 대문자 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0024', 'password', 'password.init.method', 'random', 'ENABLED', '비밀번호 초기화 방법(input, random, fixed)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0025', 'password', 'password.init.method.fixed.value', '_', 'ENABLED', '비밀번호 초기화 고정값', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0026', 'password', 'password.change.period', '180', 'ENABLED', '비밀번호 변경기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0027', 'password', 'password.change.delay.day', '10', 'ENABLED', '비밀번호 변경하지 않고 다음에 연기하는 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0028', 'password', 'password.max.fail.count', '5', 'ENABLED', '비밀번호 최대 실패 회수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0029', 'password', 'password.use.salt', 'true', 'ENABLED', '비밀번호 암호화에 salt 사용 여부(true/false)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0030', 'password', 'password.salt.length', '32', 'ENABLED', '비밀번호 암호화에 salt 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0031', 'password', 'password.change.check.day', '10', 'ENABLED', '비밀번호 변경 검사 일(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0032', 'password', 'two.factor.expire.time', '600', 'ENABLED', 'Two Factor 인증 만료시간 (초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0033', 'cache', 'cache.use.cm.config', 'true', 'ENABLED', 'Config cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0034', 'cache', 'cache.use.cm.ipfilter', 'true', 'ENABLED', 'IpFilter cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0035', 'cache', 'cache.use.cm.user', 'true', 'ENABLED', 'User cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0036', 'cache', 'cache.use.cm.client', 'true', 'ENABLED', 'Client cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0037', 'cache', 'cache.use.cm.client.uri', 'true', 'ENABLED', 'Client URI cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0038', 'cache', 'cache.use.sso.token.info', 'true', 'ENABLED', 'SSO Token Info cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0039', 'cache', 'cache.use.sso.token.publish', 'true', 'ENABLED', 'SSO Token Publish cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0040', 'login', 'login.duplicate.count', '2', 'ENABLED', '중복로그인 허용개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0041', 'login', 'login.duplicate.exceed.method', 'logout', 'ENABLED', '중복 로그인 처리 방법(logout, exception)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0042', 'login', 'login.duplicate.token.type.check', 'true', 'ENABLED', '토튼 로그인 타입별 중복 로그인 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0043', 'login', 'login.form.use.pki', 'false', 'ENABLED', '로그인 폼 공개키 방식 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0044', 'mail', 'mail.default.sender', 'admin@sso.baindisnc.com:Admin', 'ENABLED', '기본 Notice 발송 주소', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0045', 'mail', 'mail.notice.receiver.list', 'test@sso.baindisnc.com:Test,test1@test.com:Test1', 'ENABLED', 'Notice 받을 주소 목록', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0046', 'client', 'client.invalid.check.period', '60', 'ENABLED', 'client api valid 검사 시간 (분)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0047', 'client', 'client.ip.check', 'true', 'ENABLED', 'client ip 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0048', 'client', 'client.user.check', 'true', 'ENABLED', 'client별 사용자 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0049', 'sso', 'sso.authcode.max.age', '300', 'ENABLED', 'SSO and Oauth authcode 최대 유효시간(초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0050', 'sso', 'sso.token.max.age', '3600', 'ENABLED', 'SSO 로그인 Token 최대  유효 시간(초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0051', 'sso', 'sso.token.step.age', '600', 'ENABLED', 'SSO 로그인 다음 유효 시간(초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0052', 'sso', 'sso.token.max.age.mobile', '31104000', 'ENABLED', 'mobile SSO 로그인 Token 최대 유효 시간(초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0053', 'sso', 'sso.token.step.age.mobile', '86400', 'ENABLED', 'mobile SSO 로그인 다음 유효 시간(초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0054', 'sso', 'sso.token.pub.max.age.mobile', '86400', 'ENABLED', 'mobile 발행한 token SSO  최대 유효 시간(초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0055', 'sso', 'sso.token.ip.check', 'true', 'ENABLED', 'SSO TOKEN ip 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0056', 'sso', 'sso.token.info.remove.period', '12', 'ENABLED', 'SSO Token Info 유지 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0057', 'sso', 'sso.token.publish.remove.period', '12', 'ENABLED', 'SSO Token publish 유지 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0058', 'sso', 'sso.auth.code.remove.period', '12', 'ENABLED', 'SSO Auth Code 유지 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0059', 'sso', 'sso.logout.redirect.url', 'http://localhost:9092', 'ENABLED', '로그아웃 요청시 redirect_url을 보내주지 않으면 사용하는 URL', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0060', 'oauth', 'oauth.access.token.expires.in', '24', 'ENABLED', 'access token 유효 시간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0061', 'oauth', 'oauth.refresh.token.expires.in', '30', 'ENABLED', 'refresh token 유효 시간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0062', 'oauth', 'oauth.token.info.remove.period', '12', 'ENABLED', 'OAUTH Token Info 유지 기간(월)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0063', 'oauth', 'cache.use.oauth.client.scope', 'false', 'ENABLED', 'client scope cache 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0069', 'agent', 'agent.start.exec', 'F', 'ENABLED', 'agent 시작시 실행(F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0070', 'agent', 'agent.after.login.exec', 'F', 'ENABLED', 'agent login 후 실행(F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0071', 'agent', 'agent.after.logout.exec', 'F', 'ENABLED', 'agent logout 후 실행(F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0072', 'agent', 'agent.stop.exec', 'F', 'ENABLED', 'agent 종료시 실행(F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0073', 'agent', 'agent.version', 'F', 'ENABLED', 'agent 현재 버전(F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0074', 'agent', 'agent.download.url', 'F', 'ENABLED', 'agent 다운로드 URL(F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0075', 'agent', 'agent.custom.info', 'F', 'ENABLED', 'agent Custom DATA (F:빈값)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid');

INSERT INTO now_login_config (oid, config_group, config_id, config_value, item_status, config_title, insert_time, insert_user, update_time, update_user) VALUES
    ('config0001', 'admin', 'admin.login.two.factor.check', 'true', 'ENABLED', '관리자 로그인 2차인증 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0002', 'admin', 'admin.password.change.period', '180', 'ENABLED', '관리자 비밀번호 변경기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0003', 'admin', 'admin.password.max.fail.count', '5', 'ENABLED', '관리자 비밀번호 최대 실패 회수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0004', 'admin', 'admin.unlock.auto.period', '1', 'ENABLED', '관리자 잠길경우 자동으로  unlock 되는 시간(분) 1보다 크면', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0067', 'admin', 'admin.login.user.status.check', 'false', 'ENABLED', '관리자 로그인 시 사용자 상태여부 체크', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0005', 'audit', 'audit.log.use', 'true', 'ENABLED', '감사 로그 기록 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0006', 'audit', 'audit.log.max.size', '1000', 'ENABLED', 'sso audit log 최대 용량 (MB)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0007', 'audit', 'audit.log.sendmail.percent', '80', 'ENABLED', 'sso audit log 경고 메일 발송 (%)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0008', 'audit', 'audit.log.remove.percent', '90', 'ENABLED', 'sso audit log 삭제 한계 (%)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0009', 'audit', 'audit.log.remove.period', '12', 'ENABLED', 'SSO Audit Log 유지 기간(달)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0010', 'user', 'user.unlock.auto.period', '0', 'ENABLED', '사용자 잠길경우 자동으로  unlock 되는 시간(분) 1보다 크면', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0011', 'user', 'userid.min.length', '5', 'ENABLED', '사용자 아이디 최소 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0012', 'user', 'userid.max.length', '30', 'ENABLED', '사용자 아이디 최대 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0013', 'user', 'userid.first.english.count', '1', 'ENABLED', '사용자 아이디 처음 영어 알파벳 사용 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0014', 'user', 'userid.check.pattern', '^[a-zA-Z0-9]*$', 'ENABLED', '사용자 아이디 검사 정규식 ', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0064', 'user', 'user.sleeper.check.period', '365', 'ENABLED', '휴번계정 검사 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0065', 'user', 'user.info.remove', 'true', 'ENABLED', '사용자 삭제시 사용자정보 삭제 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0066', 'user', 'user.add.init.status', 'INIT', 'ENABLED', '사용자 등록 시 초기상태', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0068', 'user', 'user.check.valid.after.password', 'false', 'ENABLED', '비밀번호 검사 전에 사용자 유효한지 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0015', 'password', 'password.lower.case.count', '1', 'ENABLED', '비밀번호 알파벳 소문자 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0016', 'password', 'password.min.length', '10', 'ENABLED', '비밀번호 최소 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0017', 'password', 'password.max.length', '30', 'ENABLED', '비밀번호 최대 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0018', 'password', 'password.inputable.special.characters', '`~!@#$%^&*()-_=+[]{};:''"\|,.<>/?', 'ENABLED', '입력할 수 툭수 문자열', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0019', 'password', 'password.special.characters.count', '1', 'ENABLED', '비밀번호 특수 문자  개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0020', 'password', 'password.non.repeatable.count', '3', 'ENABLED', '똑같은 문자 반복 회수 제한', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0021', 'password', 'password.number.count', '1', 'ENABLED', '비밀번호 숫자 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0022', 'password', 'password.recent.check.count', '3', 'ENABLED', '최근 사용한 비밀번호 입력불가 수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0023', 'password', 'password.upper.case.count', '0', 'ENABLED', '비밀번호 알파벳 대문자 개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0024', 'password', 'password.init.method', 'random', 'ENABLED', '비밀번호 초기화 방법(input, random, fixed)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0025', 'password', 'password.init.method.fixed.value', '_', 'ENABLED', '비밀번호 초기화 고정값', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0026', 'password', 'password.change.period', '180', 'ENABLED', '비밀번호 변경기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0027', 'password', 'password.change.delay.day', '10', 'ENABLED', '비밀번호 변경하지 않고 다음에 연기하는 기간(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0028', 'password', 'password.max.fail.count', '5', 'ENABLED', '비밀번호 최대 실패 회수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0029', 'password', 'password.use.salt', 'true', 'ENABLED', '비밀번호 암호화에 salt 사용 여부(true/false)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0030', 'password', 'password.salt.length', '32', 'ENABLED', '비밀번호 암호화에 salt 길이', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0031', 'password', 'password.change.check.day', '10', 'ENABLED', '비밀번호 변경 검사 일(일)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0032', 'password', 'two.factor.expire.time', '600', 'ENABLED', 'Two Factor 인증 만료시간 (초단위)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0040', 'login', 'login.duplicate.count', '2', 'ENABLED', '중복로그인 허용개수', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0041', 'login', 'login.duplicate.exceed.method', 'logout', 'ENABLED', '중복 로그인 처리 방법(logout, exception)', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0042', 'login', 'login.duplicate.token.type.check', 'true', 'ENABLED', '토튼 로그인 타입별 중복 로그인 검사 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid'),
    ('config0043', 'login', 'login.form.use.pki', 'false', 'ENABLED', '로그인 폼 공개키 방식 사용 여부', 1576573317531, 'sysuseroid', 1576573317531, 'sysuseroid');
    

INSERT INTO now_am_role
(oid, group_oid, role_id, role_name, role_cate, delegate_yn, security_level,role_note, item_status, insert_user, insert_time, update_user, update_time) VALUES
('roleoid0001', 'sharegroup0003', 'SYS_ADMIN',   '시스템 관리자',      'SYSTEM',      'Y', 5, '시스템 전체 관리 롤',       'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleoid0002', 'sharegroup0004', 'SSO_USER',    'SSO 기본 사용자',     'APPLICATION', 'N', 5, 'SSO 로그인 기본 롤',        'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleoid0003', 'sharegroup0004', 'MOBILE_USER', '모바일 전용 사용자', 'APPLICATION', 'N', 5, '모바일 전용 SSO 롤',        'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_role_subject(oid, role_oid, subject_type, subject_oid, subject_name, start_time, end_time, insert_user, insert_time, update_user, update_time) VALUES
('rolesubj0001', 'roleoid0001', 'USER', 'sysuseroid', 'Bandisnc', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubj0002', 'roleoid0002', 'USER', 'useroid0001', '김X석', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubj0003', 'roleoid0003', 'USER', 'useroid0001', '김X석', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0001', 'roleoid0002', 'GROUP', 'deptoid0002', '연구소', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0002', 'roleoid0003', 'GROUP', 'deptoid0005', '개발본부', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('rolesubg0003', 'roleoid0002', 'GROUP', 'deptoid0007', '사업본부', 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_perm(oid, group_oid, client_oid, res_type, perm_action, perm_scope, perm_code, perm_name, perm_note, ext_id, first_str, second_str, third_str, item_status, insert_user, insert_time, update_user, update_time) VALUES
('permoid0001', 'sharegroup0006', 'client0001', 'MENU', 'READ', 'ANY', 'MENU:READ:ANY', '메뉴 읽기', '전체 메뉴 읽기 권한', NULL, NULL, NULL, NULL, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permoid0002', 'sharegroup0006', 'client0001', 'MENU', 'WRITE', 'ANY', 'MENU:WRITE:ANY', '메뉴 쓰기', '메뉴 등록/수정/삭제 권한', NULL, NULL, NULL, NULL, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permoid0003', 'sharegroup0007', 'client0001', 'USER', 'READ', 'OWN', 'USER:READ:OWN', '본인 정보 조회', '본인 정보만 조회 가능', NULL, NULL, NULL, NULL, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permoid0004', 'sharegroup0007', 'client0001', 'USER', 'READ', 'ANY', 'USER:READ:ANY', '모든 정보 조회', '모든 정보만 조회 가능', NULL, NULL, NULL, NULL, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permoid0005', 'sharegroup0007', 'client0001', 'USER', 'WRITE', 'ANY', 'USER:WRITE:ANY', '모든 정보 수정', '모든 정보 수정 가능', NULL, NULL, NULL, NULL, 'ENABLED', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_role_perm(oid, role_oid, perm_oid, insert_user, insert_time, update_user, update_time) VALUES
('roleperm0001', 'roleoid0001', 'permoid0001', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleperm0002', 'roleoid0001', 'permoid0002', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleperm0003', 'roleoid0001', 'permoid0003', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleperm0004', 'roleoid0002', 'permoid0001', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleperm0005', 'roleoid0002', 'permoid0003', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('roleperm0006', 'roleoid0003', 'permoid0001', 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_perm_subject(oid, perm_oid, subject_type, effect_type, subject_oid, subject_name, cascade_yn, cond_count, start_time, end_time, insert_user, insert_time, update_user, update_time) VALUES
('permsubj0001', 'permoid0001', 'GROUP', 'ALLOW', 'deptoid0002', '연구소', 'Y', 2, 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0002', 'permoid0002', 'USER', 'ALLOW', 'useroid0001', '김봉X', 'N', 0, 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0003', 'permoid0003', 'ATTR', 'ALLOW', 'ATTR', 'ATTR', 'N', 2, 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0004', 'permoid0004', 'GROUP', 'ALLOW', 'deptoid0007', '사업본부', 'Y', 0, 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595),
('permsubj0005', 'permoid0004', 'USER', 'DENY', 'useroid0013', '김도X', 'N', 0, 0, 4102441199000, 'sysuseroid', 1566277486595, 'sysuseroid', 1566277486595);

INSERT INTO now_am_perm_subject_cond(oid, perm_subject_oid, cond_type, cond_oid, cond_name, insert_user, insert_time) VALUES
('permcond0001', 'permsubj0001', 'POSITION', 'positionoid06', '부장', 'sysuseroid', 1566277486595),
('permcond0002', 'permsubj0001', 'JOB', 'joboid05', '품질관리', 'sysuseroid', 1566277486595),
('permcond0003', 'permsubj0003', 'POSITION', 'positionoid03', '부사장', 'sysuseroid', 1566277486595),
('permcond0004', 'permsubj0003', 'GRADE', 'gradeoid09', '9호봉', 'sysuseroid', 1566277486595);

INSERT INTO now_am_resource (oid, parent_oid, client_oid, res_type, res_id, res_name, res_url, res_icon, res_i18n, perm_hash_oid, owner_user_oid, owner_group_oid, sort_order, node_depth, full_path, item_status, insert_user, insert_time, update_user, update_time) VALUES
('res_menu_0000', NULL, 'client0001', 'ADMIN_INDEX', 'adminindex', '관리 인덱스', '/adm', 'fa-solid fa-user-gear', 'menu.admin', NULL, NULL, NULL, 1, 0, '/res_menu_0000', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0001', NULL, 'client0001', 'MENU', 'corpadmin', '관리', NULL, 'fa-solid fa-user-gear', 'menu.admin', NULL, NULL, NULL, 1, 0, '/res_menu_0001', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0002', 'res_menu_0001', 'client0001', 'MENU', 'corpgroup', '그룹관리', '/adm/corp-group', 'fa-solid fa-layer-group', 'domain.corpGroup.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0001/res_menu_0002', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0003', 'res_menu_0001', 'client0001', 'MENU', 'corpcompany', '회사관리', '/adm/corp-company', 'fa-solid fa-building', 'domain.companyManage', NULL, NULL, NULL, 2, 1, '/res_menu_0001/res_menu_0003', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0004', 'res_menu_0001', 'client0001', 'MENU', 'corpschema', '스키마관리', '/adm/corp-schema', 'fa-solid fa-database', 'domain.corpSchema.entity', NULL, NULL, NULL, 3, 1, '/res_menu_0001/res_menu_0004', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_approval', NULL, 'client0001', 'MENU', 'approval', '전자결재', NULL, 'fa-solid fa-file-signature', 'menu.approval', NULL, NULL, NULL, 12, 0, '/res_menu_approval', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_approval_inbox', 'res_menu_approval', 'client0001', 'MENU', 'approvalInbox', '결재함', '/adm/approval-inbox', 'fa-solid fa-inbox', 'menu.approvalInbox', NULL, NULL, NULL, 1, 1, '/res_menu_approval/res_menu_approval_inbox', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_approval_settings', 'res_menu_approval', 'client0001', 'MENU', 'approvalSettings', '결재 설정', '/adm/approval-settings', 'fa-solid fa-sliders', 'menu.approvalSettings', NULL, NULL, NULL, 2, 1, '/res_menu_approval/res_menu_approval_settings', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0005', NULL, 'client0001', 'MENU', 'share', '공통', NULL, 'fa-solid fa-circle-stop', 'menu.share', NULL, NULL, NULL, 1, 0, '/res_menu_0005', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0006', 'res_menu_0005', 'client0001', 'MENU', 'sharegroup', '공통그룹', '/adm/share-group', 'fa-solid fa-layer-group', 'domain.shareGroup.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0005/res_menu_0006', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0007', 'res_menu_0005', 'client0001', 'MENU', 'shareconfig', '설정', '/adm/share-config', 'fa-solid fa-gears', 'domain.shareConfig.entity', NULL, NULL, NULL, 2, 1, '/res_menu_0005/res_menu_0007', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0008', 'res_menu_0005', 'client0001', 'MENU', 'shareserverkey', '서버키', '/adm/share-serverkey', 'fa-solid fa-key', 'domain.shareServerKey.entity', NULL, NULL, NULL, 3, 1, '/res_menu_0005/res_menu_0008', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0009', 'res_menu_0005', 'client0001', 'MENU', 'sharecode', '공토코드', '/adm/share-code', 'fa-solid fa-bars', 'domain.shareCode.entity', NULL, NULL, NULL, 4, 1, '/res_menu_0005/res_menu_0009', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0010', 'res_menu_0005', 'client0001', 'MENU', 'shareipfilter', 'IP', '/adm/share-ipfilter', 'fa-solid fa-location-crosshairs', 'domain.shareIpFilter.entity', NULL, NULL, NULL, 5, 1, '/res_menu_0005/res_menu_0010', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0011', 'res_menu_0005', 'client0001', 'MENU', 'shareauthcode', 'AuthCode', '/adm/share-authcode', 'fa-solid fa-square-binary', 'domain.shareAuthCode.entity', NULL, NULL, NULL, 6, 1, '/res_menu_0005/res_menu_0011', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0012', 'res_menu_0005', 'client0001', 'MENU', 'sharehistory', '이벤트기록', '/adm/share-history', 'fa-solid fa-file-waveform', 'domain.shareHistory.entity', NULL, NULL, NULL, 7, 1, '/res_menu_0005/res_menu_0012', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0013', 'res_menu_0005', 'client0001', 'MENU', 'sharesolidcache', 'Solid Cache', '/adm/share-solidcache', 'fa-solid fa-file-waveform', 'domain.shareSolidCache.entity', NULL, NULL, NULL, 8, 1, '/res_menu_0005/res_menu_0013', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0014', 'res_menu_0005', 'client0001', 'MENU', 'sharedbcache', 'DB Cache', '/adm/share-dbcache', 'fa-solid fa-file-waveform', 'domain.shareDbCache.entity', NULL, NULL, NULL, 9, 1, '/res_menu_0005/res_menu_0014', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0015', NULL, 'client0001', 'MENU', 'corp', '기업', NULL, 'fa-solid fa-place-of-worship', 'menu.corp', NULL, NULL, NULL, 1, 0, '/res_menu_0015', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0016', 'res_menu_0015', 'client0001', 'MENU', 'corpcompany_view', '회사정보', '/adm/corp-company-view', 'fa-solid fa-building', 'domain.corpCompany.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0015/res_menu_0016', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0020', NULL, 'client0001', 'MENU', 'ct', '클라이언트', NULL, 'fa-solid fa-square-share-nodes', 'menu.ct', NULL, NULL, NULL, 1, 0, '/res_menu_0020', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0021', 'res_menu_0020', 'client0001', 'MENU', 'ctclient', '클라이언트', '/adm/ct-client', 'fa-solid fa-address-book', 'domain.ctClient.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0020/res_menu_0021', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0030', NULL, 'client0001', 'MENU', 'hr', 'HR', NULL, 'fa-solid fa-users', 'menu.hr', NULL, NULL, NULL, 1, 0, '/res_menu_0030', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0031', 'res_menu_0030', 'client0001', 'MENU', 'hruser', '사용자', '/adm/hr-user', 'fa-solid fa-user', 'domain.hrUser.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0030/res_menu_0031', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0032', 'res_menu_0030', 'client0001', 'MENU', 'hrdept', '부서', '/adm/hr-dept', 'fa-solid fa-table-cells', 'domain.hrDept.entity', NULL, NULL, NULL, 2, 1, '/res_menu_0030/res_menu_0032', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0033', 'res_menu_0030', 'client0001', 'MENU', 'hrdeptuser', '부서 사용자', '/adm/hr-dept-user', 'fa-solid fa-users-rectangle', 'domain.title.hrDeptUser', NULL, NULL, NULL, 3, 1, '/res_menu_0030/res_menu_0033', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0034', 'res_menu_0030', 'client0001', 'MENU', 'hrvugroup', '가상그룹', '/adm/hr-vugroup', 'fa-solid fa-border-none', 'domain.title.hrVugroup', NULL, NULL, NULL, 4, 1, '/res_menu_0030/res_menu_0034', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0035', 'res_menu_0030', 'client0001', 'MENU', 'hrvugroupuser', '가상그룹 사용자', '/adm/hr-vugroup-user', 'fa-solid fa-users-viewfinder', 'domain.title.hrVugroupUser', NULL, NULL, NULL, 5, 1, '/res_menu_0030/res_menu_0035', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0036', 'res_menu_0030', 'client0001', 'MENU', 'hrgroup', '그룹', '/adm/hr-group', 'fa-solid fa-border-none', 'domain.hrGroup.entity', NULL, NULL, NULL, 6, 1, '/res_menu_0030/res_menu_0036', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0037', 'res_menu_0030', 'client0001', 'MENU', 'hrgroupuser', '그룹 사용자', '/adm/hr-group-user', 'fa-solid fa-users-viewfinder', 'domain.hrGroupUser.entity', NULL, NULL, NULL, 7, 1, '/res_menu_0030/res_menu_0037', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0040', NULL, 'client0001', 'MENU', 'am', '권한 리소스', NULL, 'fa-solid fa-building-shield', 'menu.am', NULL, NULL, NULL, 1, 0, '/res_menu_0040', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0041', 'res_menu_0040', 'client0001', 'MENU', 'amrole', '역할', '/adm/am-role', 'fa-solid fa-address-card', 'domain.amRole.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0040/res_menu_0041', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0042', 'res_menu_0040', 'client0001', 'MENU', 'amrolesubject', '역할 주체', '/adm/am-role-subject', 'fa-solid fa-user-secret', 'domain.amRoleSubject.entity', NULL, NULL, NULL, 2, 1, '/res_menu_0040/res_menu_0042', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0043', 'res_menu_0040', 'client0001', 'MENU', 'amroleperm', '역할 권한', '/adm/am-role-perm', 'fa-solid fa-id-badge', 'domain.amRolePerm.entity', NULL, NULL, NULL, 3, 1, '/res_menu_0040/res_menu_0043', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0044', 'res_menu_0040', 'client0001', 'MENU', 'amperm', '권한', '/adm/am-perm', 'fa-solid fa-tags', 'domain.amPerm.entity', NULL, NULL, NULL, 4, 1, '/res_menu_0040/res_menu_0044', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0045', 'res_menu_0040', 'client0001', 'MENU', 'ampermsubject', '권한 주체', '/adm/am-perm-subject', 'fa-solid fa-user-tag', 'domain.amPermSubject.entity', NULL, NULL, NULL, 5, 1, '/res_menu_0040/res_menu_0045', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0046', 'res_menu_0040', 'client0001', 'MENU', 'ammenu', '메뉴', '/adm/am-menu', 'fa-solid fa-rectangle-list', 'domain.titie.amMenu', NULL, NULL, NULL, 6, 1, '/res_menu_0040/res_menu_0046', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0047', 'res_menu_0040', 'client0001', 'MENU', 'ammenuperm', '메뉴 권한', '/adm/am-menu-perm', 'fa-regular fa-rectangle-list', 'domain.titie.amMenuPerm', NULL, NULL, NULL, 7, 1, '/res_menu_0040/res_menu_0047', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0048', 'res_menu_0040', 'client0001', 'MENU', 'amresource', '리소스', '/adm/am-resource', 'fa-solid fa-images', 'domain.amResource.entity', NULL, NULL, NULL, 8, 1, '/res_menu_0040/res_menu_0048', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0049', 'res_menu_0040', 'client0001', 'MENU', 'amresourceperm', '리소스 권한', '/adm/am-resource-perm', 'fa-regular fa-images', 'domain.titie.amResourcePerm', NULL, NULL, NULL, 9, 1, '/res_menu_0040/res_menu_0049', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0149', 'res_menu_0040', 'client0001', 'MENU', 'amentityhash', '엔티티 권한', '/adm/am-entity-hash', 'fa-regular fa-images', 'domain.amEntityHash.entity', NULL, NULL, NULL, 10, 1, '/res_menu_0040/res_menu_0149', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0050', NULL, 'client0001', 'MENU', 'login', '로그인 관리', NULL, 'fa-solid fa-circle-user', 'menu.login', NULL, NULL, NULL, 1, 0, '/res_menu_0050', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0051', 'res_menu_0050', 'client0001', 'MENU', 'loginuserinfo', '로그인 정보', '/adm/login-user-info', 'fa-solid fa-user-check', 'domain.loginUserInfo.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0050/res_menu_0051', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0052', 'res_menu_0050', 'client0001', 'MENU', 'loginalk', '대체 로그인', '/adm/login-alk', 'fa-solid fa-person-circle-plus', 'domain.loginAlk.entity', NULL, NULL, NULL, 2, 1, '/res_menu_0050/res_menu_0052', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0053', 'res_menu_0050', 'client0001', 'MENU', 'logininuser', '로그인 사용자', '/adm/login-inuser', 'fa-solid fa-house-user', 'domain.loginInUser.entity', NULL, NULL, NULL, 3, 1, '/res_menu_0050/res_menu_0053', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0054', 'res_menu_0050', 'client0001', 'MENU', 'loginhistory', '로그인 기록', '/adm/login-history', 'fa-solid fa-user-pen', 'domain.loginHistory.entity', NULL, NULL, NULL, 4, 1, '/res_menu_0050/res_menu_0054', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0055', 'res_menu_0050', 'client0001', 'MENU', 'loginconfig', '로그인 설정', '/adm/login-config', 'fa-solid fa-gear', 'domain.loginConfig.entity', NULL, NULL, NULL, 5, 1, '/res_menu_0050/res_menu_0055', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0060', NULL, 'client0001', 'MENU', 'cms', 'CMS 관리', NULL, 'fa-solid fa-newspaper', 'menu.cms', NULL, NULL, NULL, 1, 0, '/res_menu_0060', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0061', 'res_menu_0060', 'client0001', 'MENU', 'cmscontent', '컨텐츠 관리', '/adm/cms-content', 'fa-solid fa-file-lines', 'domain.cmsContent.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0060/res_menu_0061', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0100', NULL, 'client0001', 'COMMON', 'common0100', '공통0100', '/adm/common-0100', 'fa-solid fa-person-circle-plus', 'domain.loginAlk.entity', NULL, NULL, NULL, 1, 0, '/res_menu_0100', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0101', NULL, 'client0001', 'COMMON', 'common0101', '공통0101', '/adm/common-0101', 'fa-solid fa-house-user', 'domain.loginInUser.entity', NULL, NULL, NULL, 1, 0, '/res_menu_0101', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0102', NULL, 'client0001', 'COMMON', 'common0102', '공통0102', '/adm/common-0102', 'fa-solid fa-user-pen', 'domain.loginHistory.entity', NULL, NULL, NULL, 1, 0, '/res_menu_0102', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0080', NULL, 'client0001', 'MENU', 'flm', '파일관리', NULL, 'fa-solid fa-floppy-disk', 'menu.flm', NULL, NULL, NULL, 1, 0, '/res_menu_0080', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0081', 'res_menu_0080', 'client0001', 'MENU', 'flmfilefolder', '폴더관리', '/adm/flm-file-folder', 'fa-solid fa-folder', 'domain.flmFileFolder.entity', NULL, NULL, NULL, 1, 1, '/res_menu_0080/res_menu_0081', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0082', 'res_menu_0080', 'client0001', 'MENU', 'flmfilemanager', '파일', '/adm/flm-file-manager', 'fa-solid fa-floppy-disk', 'domain.flmFile.entity', NULL, NULL, NULL, 2, 1, '/res_menu_0080/res_menu_0082', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000),
('res_menu_0083', 'res_menu_0080', 'client0001', 'MENU', 'flmattach', '첨부파일', '/adm/flm-attach', 'fa-solid fa-file-arrow-up', 'domain.flmAttach.entity', NULL, NULL, NULL, 3, 1, '/res_menu_0080/res_menu_0083', 'ENABLED', 'sysuseroid', 1734835200000, 'sysuseroid', 1734835200000);

INSERT INTO now_am_perm_hash(oid, hash_code, hash_name, insert_user, insert_time) VALUES
    ('perm_hash_0001', 'QDGkVhUtlizDjx4TPB8bYjXk1Rqs-ZWWu5XymMvQQrY', 'perm_hahs_0001', 'sysuseroid', 1734835200000),
    ('perm_hash_0002', 'aQyzks2p3rwusR_CTL_KYSCy9H0k8EamERQ2gww0Wy8', 'perm_hahs_0002', 'sysuseroid', 1734835200000);

INSERT INTO now_am_perm_hash_list(oid, hash_oid, perm_oid, insert_user, insert_time) VALUES
    ('hash_list_0001', 'perm_hash_0001', 'permoid0001', 'sysuseroid', 1734835200000),
    ('hash_list_0002', 'perm_hash_0001', 'permoid0002', 'sysuseroid', 1734835200000),
    ('hash_list_0003', 'perm_hash_0002', 'permoid0003', 'sysuseroid', 1734835200000),
    ('hash_list_0004', 'perm_hash_0002', 'permoid0004', 'sysuseroid', 1734835200000);

INSERT INTO now_flm_file_folder (oid, parent_oid, folder_name, folder_type, owner_oid, folder_note, full_path, node_depth, sort_order, item_status, insert_user, insert_time, update_user, update_time) VALUES
-- 1. 최상위 루트 폴더 (System, Shared, Personal)
('f_root_shared', NULL, '공유 디렉터리', 'SHARED', 'testoid', '전사 공유 문서 보관소', '/f_root_shared', 0, 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_root_system', NULL, '시스템 폴더', 'SYSTEM', 'testoid', '시스템 자동 생성 및 관리 폴더', '/f_root_system', 0, 1, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_root_attach', NULL, '첨부파일', 'ATTACH', 'testoid', '첨부파일 목록', '/f_root_attach', 0, 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_root_personal', NULL, '개인 디렉터리', 'PERSONAL', 'testoid', '사용자 개인 드라이브 루트', '/f_root_personal', 0, 2, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000),
('f_user_test', 'f_root_personal', '테스트', 'PERSONAL', 'testoid', '테스트 사용자', '/f_root_personal/f_user_test', 0, 0, 'ENABLED', 'sysuseroid', 1700000000000, 'sysuseroid', 1700000000000);
