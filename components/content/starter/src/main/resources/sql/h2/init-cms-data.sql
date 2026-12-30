-- CMS DBML 기반 샘플 데이터: 13개 테이블 x 10건 = 130건
-- 전제: now_corp_company.oid=corpcompany0001, now_hr_user.oid=sysuseroid 존재
-- 외부 FLM 미디어 참조(flmfileoid0001~0010)는 별도 생성 필요
-- webhook URL은 example.com 예시이며 실제 전송 대상이 아닙니다.
-- 원본 DBML의 각 테이블 컬럼을 기준으로 작성

-- now_cms_cnt (10건)
INSERT INTO now_cms_cnt(oid, cnt_type, cnt_status, cnt_title, cnt_summary, owner_user_oid, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmscnt0001', 'PAGE', 'PUBLISHED', '회사 소개', '회사 소개 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmscnt0002', 'PAGE', 'PUBLISHED', '서비스 안내', '서비스 안내 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmscnt0003', 'POST', 'PUBLISHED', '공지사항', '공지사항 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmscnt0004', 'PAGE', 'PUBLISHED', '제품 소개', '제품 소개 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmscnt0005', 'POST', 'PUBLISHED', '기술 블로그', '기술 블로그 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmscnt0006', 'DOC', 'PUBLISHED', '자주 묻는 질문', '자주 묻는 질문 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmscnt0007', 'PAGE', 'REVIEW', '채용 안내', '채용 안내 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmscnt0008', 'DOC', 'DRAFT', '고객 지원', '고객 지원 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmscnt0009', 'PAGE', 'PUBLISHED', '개인정보 처리방침', '개인정보 처리방침 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmscnt0010', 'PAGE', 'PUBLISHED', '이용약관', '이용약관 예제 콘텐츠입니다.', 'sysuseroid', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_cnt_rev (10건)
INSERT INTO now_cms_cnt_rev(oid, cnt_oid, version_no, cnt_title, cnt_summary, body_format, cnt_body, meta_json, seo_title, seo_description, canonical_url, robots, og_image_media_oid, change_note, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmsrev0001', 'cmscnt0001', 1, '회사 소개', '회사 소개 예제 콘텐츠입니다.', 'HTML', '<h1>회사 소개</h1><p>CMS 예제 본문 1</p>', '{"sample": true, "order": 1}', '회사 소개', '회사 소개 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmsrev0002', 'cmscnt0002', 1, '서비스 안내', '서비스 안내 예제 콘텐츠입니다.', 'HTML', '<h1>서비스 안내</h1><p>CMS 예제 본문 2</p>', '{"sample": true, "order": 2}', '서비스 안내', '서비스 안내 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmsrev0003', 'cmscnt0003', 1, '공지사항', '공지사항 예제 콘텐츠입니다.', 'HTML', '<h1>공지사항</h1><p>CMS 예제 본문 3</p>', '{"sample": true, "order": 3}', '공지사항', '공지사항 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmsrev0004', 'cmscnt0004', 1, '제품 소개', '제품 소개 예제 콘텐츠입니다.', 'HTML', '<h1>제품 소개</h1><p>CMS 예제 본문 4</p>', '{"sample": true, "order": 4}', '제품 소개', '제품 소개 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmsrev0005', 'cmscnt0005', 1, '기술 블로그', '기술 블로그 예제 콘텐츠입니다.', 'HTML', '<h1>기술 블로그</h1><p>CMS 예제 본문 5</p>', '{"sample": true, "order": 5}', '기술 블로그', '기술 블로그 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmsrev0006', 'cmscnt0006', 1, '자주 묻는 질문', '자주 묻는 질문 예제 콘텐츠입니다.', 'HTML', '<h1>자주 묻는 질문</h1><p>CMS 예제 본문 6</p>', '{"sample": true, "order": 6}', '자주 묻는 질문', '자주 묻는 질문 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmsrev0007', 'cmscnt0007', 1, '채용 안내', '채용 안내 예제 콘텐츠입니다.', 'HTML', '<h1>채용 안내</h1><p>CMS 예제 본문 7</p>', '{"sample": true, "order": 7}', '채용 안내', '채용 안내 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmsrev0008', 'cmscnt0008', 1, '고객 지원', '고객 지원 예제 콘텐츠입니다.', 'HTML', '<h1>고객 지원</h1><p>CMS 예제 본문 8</p>', '{"sample": true, "order": 8}', '고객 지원', '고객 지원 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmsrev0009', 'cmscnt0009', 1, '개인정보 처리방침', '개인정보 처리방침 예제 콘텐츠입니다.', 'HTML', '<h1>개인정보 처리방침</h1><p>CMS 예제 본문 9</p>', '{"sample": true, "order": 9}', '개인정보 처리방침', '개인정보 처리방침 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmsrev0010', 'cmscnt0010', 1, '이용약관', '이용약관 예제 콘텐츠입니다.', 'HTML', '<h1>이용약관</h1><p>CMS 예제 본문 10</p>', '{"sample": true, "order": 10}', '이용약관', '이용약관 관련 정보', NULL, 'index,follow', NULL, '최초 작성', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_cnt_pub_evt (10건)
INSERT INTO now_cms_cnt_pub_evt(oid, cnt_oid, rev_oid, pub_status, scheduled_time, published_time, published_user, error_code, error_message, failed_time, retry_count, sched_key, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmspub0001', 'cmscnt0001', 'cmsrev0001', 'PUBLISHED', 1793260001000, 1793260001000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0001:1793260001000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmspub0002', 'cmscnt0002', 'cmsrev0002', 'PUBLISHED', 1793260002000, 1793260002000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0002:1793260002000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmspub0003', 'cmscnt0003', 'cmsrev0003', 'PUBLISHED', 1793260003000, 1793260003000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0003:1793260003000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmspub0004', 'cmscnt0004', 'cmsrev0004', 'PUBLISHED', 1793260004000, 1793260004000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0004:1793260004000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmspub0005', 'cmscnt0005', 'cmsrev0005', 'PUBLISHED', 1793260005000, 1793260005000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0005:1793260005000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmspub0006', 'cmscnt0006', 'cmsrev0006', 'PUBLISHED', 1793260006000, 1793260006000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0006:1793260006000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmspub0007', 'cmscnt0007', 'cmsrev0007', 'SCHEDULED', 1793260007000, NULL, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0007:1793260007000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmspub0008', 'cmscnt0008', 'cmsrev0008', 'CANCELED', 1793260008000, NULL, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0008:1793260008000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmspub0009', 'cmscnt0009', 'cmsrev0009', 'PUBLISHED', 1793260009000, 1793260009000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0009:1793260009000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmspub0010', 'cmscnt0010', 'cmsrev0010', 'PUBLISHED', 1793260010000, 1793260010000, 'sysuseroid', NULL, NULL, NULL, 0, 'cmscnt0010:1793260010000', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_route (10건)
INSERT INTO now_cms_route(oid, cnt_locale, cnt_path, cnt_oid, primary_yn, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmsroute0001', 'ko', '/about', 'cmscnt0001', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmsroute0002', 'ko', '/services', 'cmscnt0002', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmsroute0003', 'ko', '/notice', 'cmscnt0003', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmsroute0004', 'ko', '/products', 'cmscnt0004', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmsroute0005', 'ko', '/blog/tech', 'cmscnt0005', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmsroute0006', 'ko', '/faq', 'cmscnt0006', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmsroute0007', 'ko', '/careers', 'cmscnt0007', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmsroute0008', 'ko', '/support', 'cmscnt0008', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmsroute0009', 'ko', '/privacy', 'cmscnt0009', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmsroute0010', 'ko', '/terms', 'cmscnt0010', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_preview_token (10건)
INSERT INTO now_cms_preview_token(oid, cnt_oid, cnt_locale, cnt_path, token_hash, expire_time, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmsprev0001', 'cmscnt0001', 'ko', '/about', '50f6b376f9908bd7d01a38c7fd89943765a34fb3fbdaf47d086d91d29f58cf0b', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmsprev0002', 'cmscnt0002', 'ko', '/services', '643af76a13b3af740672273ef7bb1546fa65bbdba607350eca81c106131df704', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmsprev0003', 'cmscnt0003', 'ko', '/notice', '09d3c181663da514d01d5ff8c37f5a9b0fce5100cf07542bbfaa8b2be67c6bca', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmsprev0004', 'cmscnt0004', 'ko', '/products', 'bca3736b39ec58ed007b90f7d61fc6eff416bd910cd09db67ce07900a433e594', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmsprev0005', 'cmscnt0005', 'ko', '/blog/tech', '99d5a16139991aae2833e16ce85458b0d3b863682aa1608d94f1903e6f34b053', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmsprev0006', 'cmscnt0006', 'ko', '/faq', '9e7c7c3c96bb5af9d5c0db4f630c02e0e15f3ae21429b82219730a0f6ec0a72d', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmsprev0007', 'cmscnt0007', 'ko', '/careers', '5e5eaff38f0a4c6b117ecba0db4d653050b175cca8b7471e5d1fc931dbae63ec', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmsprev0008', 'cmscnt0008', 'ko', '/support', '4fb70b59f6d1d67ce41639d4fdb883d298c084a6a8603c4b94793adf853d04d0', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmsprev0009', 'cmscnt0009', 'ko', '/privacy', '8bcfbde0601e8302a21b74faf39c2d26e0c66f1c018a9547a37975b1ceae0c8a', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmsprev0010', 'cmscnt0010', 'ko', '/terms', '9489f839e1f80e4f3f80693522a7ec8114f3783422362e963cd829b407cb6c6e', 1893456000000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_cnt_media_ref (10건)
INSERT INTO now_cms_cnt_media_ref(oid, cnt_oid, rev_oid, field_key, media_oid, sort_order, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmsmediaref0001', 'cmscnt0001', 'cmsrev0001', 'body.image', 'flmfileoid0001', 10, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmsmediaref0002', 'cmscnt0002', 'cmsrev0002', 'body.image', 'flmfileoid0002', 20, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmsmediaref0003', 'cmscnt0003', 'cmsrev0003', 'body.image', 'flmfileoid0003', 30, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmsmediaref0004', 'cmscnt0004', 'cmsrev0004', 'body.image', 'flmfileoid0004', 40, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmsmediaref0005', 'cmscnt0005', 'cmsrev0005', 'body.image', 'flmfileoid0005', 50, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmsmediaref0006', 'cmscnt0006', 'cmsrev0006', 'body.image', 'flmfileoid0006', 60, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmsmediaref0007', 'cmscnt0007', 'cmsrev0007', 'body.image', 'flmfileoid0007', 70, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmsmediaref0008', 'cmscnt0008', 'cmsrev0008', 'body.image', 'flmfileoid0008', 80, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmsmediaref0009', 'cmscnt0009', 'cmsrev0009', 'body.image', 'flmfileoid0009', 90, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmsmediaref0010', 'cmscnt0010', 'cmsrev0010', 'body.image', 'flmfileoid0010', 100, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_taxon (10건)
INSERT INTO now_cms_taxon(oid, taxon_type, taxon_code, taxon_name, taxon_slug, parent_oid, sort_order, node_depth, full_path, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmstaxon0001', 'CATEGORY', 'CAT001', '전체 분류', 'category-1', NULL, 10, 0, '/cmstaxon0001', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmstaxon0002', 'CATEGORY', 'CAT002', '제품', 'category-2', 'cmstaxon0001', 20, 1, '/cmstaxon0001/cmstaxon0002', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmstaxon0003', 'CATEGORY', 'CAT003', '소프트웨어', 'category-3', 'cmstaxon0002', 30, 2, '/cmstaxon0001/cmstaxon0002/cmstaxon0003', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmstaxon0004', 'CATEGORY', 'CAT004', '클라우드', 'category-4', 'cmstaxon0002', 40, 2, '/cmstaxon0001/cmstaxon0002/cmstaxon0004', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmstaxon0005', 'CATEGORY', 'CAT005', '서비스', 'category-5', 'cmstaxon0001', 50, 1, '/cmstaxon0001/cmstaxon0005', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmstaxon0006', 'CATEGORY', 'CAT006', '고객지원', 'category-6', 'cmstaxon0005', 60, 2, '/cmstaxon0001/cmstaxon0005/cmstaxon0006', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmstaxon0007', 'CATEGORY', 'CAT007', '기술', 'category-7', 'cmstaxon0001', 70, 1, '/cmstaxon0001/cmstaxon0007', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmstaxon0008', 'CATEGORY', 'CAT008', '개발', 'category-8', 'cmstaxon0007', 80, 2, '/cmstaxon0001/cmstaxon0007/cmstaxon0008', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmstaxon0009', 'CATEGORY', 'CAT009', '공지', 'category-9', 'cmstaxon0001', 90, 1, '/cmstaxon0001/cmstaxon0009', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmstaxon0010', 'CATEGORY', 'CAT010', '이벤트', 'category-10', 'cmstaxon0009', 100, 2, '/cmstaxon0001/cmstaxon0009/cmstaxon0010', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_cnt_taxon (10건)
INSERT INTO now_cms_cnt_taxon(oid, cnt_oid, rev_oid, taxon_oid, sort_order, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmscnttax0001', 'cmscnt0001', 'cmsrev0001', 'cmstaxon0001', 10, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmscnttax0002', 'cmscnt0002', 'cmsrev0002', 'cmstaxon0002', 20, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmscnttax0003', 'cmscnt0003', 'cmsrev0003', 'cmstaxon0003', 30, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmscnttax0004', 'cmscnt0004', 'cmsrev0004', 'cmstaxon0004', 40, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmscnttax0005', 'cmscnt0005', 'cmsrev0005', 'cmstaxon0005', 50, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmscnttax0006', 'cmscnt0006', 'cmsrev0006', 'cmstaxon0006', 60, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmscnttax0007', 'cmscnt0007', 'cmsrev0007', 'cmstaxon0007', 70, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmscnttax0008', 'cmscnt0008', 'cmsrev0008', 'cmstaxon0008', 80, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmscnttax0009', 'cmscnt0009', 'cmsrev0009', 'cmstaxon0009', 90, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmscnttax0010', 'cmscnt0010', 'cmsrev0010', 'cmstaxon0010', 100, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_webhook (10건)
INSERT INTO now_cms_webhook(oid, webhook_name, webhook_url, webhook_secret, event_types, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time, retry_count, timeout_ms) VALUES
('cmshook0001', 'CMS 알림 1', 'https://example.com/webhooks/cms/1', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000, 0, 30000),
('cmshook0002', 'CMS 알림 2', 'https://example.com/webhooks/cms/2', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000, 0, 30000),
('cmshook0003', 'CMS 알림 3', 'https://example.com/webhooks/cms/3', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000, 0, 30000),
('cmshook0004', 'CMS 알림 4', 'https://example.com/webhooks/cms/4', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000, 0, 30000),
('cmshook0005', 'CMS 알림 5', 'https://example.com/webhooks/cms/5', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000, 0, 30000),
('cmshook0006', 'CMS 알림 6', 'https://example.com/webhooks/cms/6', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000, 0, 30000),
('cmshook0007', 'CMS 알림 7', 'https://example.com/webhooks/cms/7', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000, 0, 30000),
('cmshook0008', 'CMS 알림 8', 'https://example.com/webhooks/cms/8', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000, 0, 30000),
('cmshook0009', 'CMS 알림 9', 'https://example.com/webhooks/cms/9', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000, 0, 30000),
('cmshook0010', 'CMS 알림 10', 'https://example.com/webhooks/cms/10', NULL, 'CONTENT_PUBLISHED,CONTENT_UNPUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000, 0, 30000);

-- now_cms_webhook_event (10건)
INSERT INTO now_cms_webhook_event(oid, webhook_oid, event_type, payload, status, retry_count, response_status_code, response_body, error_message, scheduled_time, delivered_time, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmshookevt0001', 'cmshook0001', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0001", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260001000, 1793260001000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmshookevt0002', 'cmshook0002', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0002", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260002000, 1793260002000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmshookevt0003', 'cmshook0003', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0003", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260003000, 1793260003000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmshookevt0004', 'cmshook0004', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0004", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260004000, 1793260004000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmshookevt0005', 'cmshook0005', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0005", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260005000, 1793260005000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmshookevt0006', 'cmshook0006', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0006", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260006000, 1793260006000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmshookevt0007', 'cmshook0007', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0007", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260007000, 1793260007000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmshookevt0008', 'cmshook0008', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0008", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260008000, 1793260008000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmshookevt0009', 'cmshook0009', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0009", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260009000, 1793260009000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmshookevt0010', 'cmshook0010', 'CONTENT_PUBLISHED', '{"contentOid": "cmscnt0010", "event": "CONTENT_PUBLISHED"}', 'SUCCESS', 0, 200, '{"ok":true}', NULL, 1793260010000, 1793260010000, 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_content_review (10건)
INSERT INTO now_cms_content_review(oid, cnt_oid, review_type, reviewer_oid, feedback, from_status, to_status, item_status, delete_user, delete_time, insert_user, insert_time) VALUES
('cmsreview0001', 'cmscnt0001', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260001000),
('cmsreview0002', 'cmscnt0002', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260002000),
('cmsreview0003', 'cmscnt0003', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260003000),
('cmsreview0004', 'cmscnt0004', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260004000),
('cmsreview0005', 'cmscnt0005', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260005000),
('cmsreview0006', 'cmscnt0006', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260006000),
('cmsreview0007', 'cmscnt0007', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260007000),
('cmsreview0008', 'cmscnt0008', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260008000),
('cmsreview0009', 'cmscnt0009', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260009000),
('cmsreview0010', 'cmscnt0010', 'APPROVE', 'sysuseroid', '검토 완료', 'REVIEW', 'PUBLISHED', 'ENABLED', NULL, NULL, 'sysuseroid', 1793260010000);

-- now_cms_board (10건)
INSERT INTO now_cms_board(oid, board_type, board_code, board_name, board_slug, board_desc, parent_oid, sort_order, node_depth, full_path, owner_user_oid, default_yn, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmsboard0001', 'GENERAL', 'BOARD001', '전체 게시판', 'board-1', '전체 게시판 게시판', NULL, 10, 0, '/cmsboard0001', 'sysuseroid', 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmsboard0002', 'NOTICE', 'BOARD002', '공지사항', 'board-2', '공지사항 게시판', 'cmsboard0001', 20, 1, '/cmsboard0001/cmsboard0002', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmsboard0003', 'NOTICE', 'BOARD003', '회사 소식', 'board-3', '회사 소식 게시판', 'cmsboard0002', 30, 2, '/cmsboard0001/cmsboard0002/cmsboard0003', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmsboard0004', 'GENERAL', 'BOARD004', '서비스 안내', 'board-4', '서비스 안내 게시판', 'cmsboard0002', 40, 2, '/cmsboard0001/cmsboard0002/cmsboard0004', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmsboard0005', 'GENERAL', 'BOARD005', '고객센터', 'board-5', '고객센터 게시판', 'cmsboard0001', 50, 1, '/cmsboard0001/cmsboard0005', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmsboard0006', 'FAQ', 'BOARD006', '자주 묻는 질문', 'board-6', '자주 묻는 질문 게시판', 'cmsboard0005', 60, 2, '/cmsboard0001/cmsboard0005/cmsboard0006', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmsboard0007', 'GENERAL', 'BOARD007', '기술 게시판', 'board-7', '기술 게시판 게시판', 'cmsboard0001', 70, 1, '/cmsboard0001/cmsboard0007', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmsboard0008', 'GENERAL', 'BOARD008', '개발 가이드', 'board-8', '개발 가이드 게시판', 'cmsboard0007', 80, 2, '/cmsboard0001/cmsboard0007/cmsboard0008', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmsboard0009', 'GENERAL', 'BOARD009', '자료실', 'board-9', '자료실 게시판', 'cmsboard0001', 90, 1, '/cmsboard0001/cmsboard0009', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmsboard0010', 'GALLERY', 'BOARD010', '갤러리', 'board-10', '갤러리 게시판', 'cmsboard0009', 100, 2, '/cmsboard0001/cmsboard0009/cmsboard0010', 'sysuseroid', 'N', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- now_cms_cnt_board (10건)
INSERT INTO now_cms_cnt_board(oid, cnt_oid, board_oid, sort_order, primary_yn, item_status, delete_user, delete_time, insert_user, update_user, insert_time, update_time) VALUES
('cmscntboard0001', 'cmscnt0001', 'cmsboard0001', 10, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260001000, 1793260001000),
('cmscntboard0002', 'cmscnt0002', 'cmsboard0002', 20, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260002000, 1793260002000),
('cmscntboard0003', 'cmscnt0003', 'cmsboard0003', 30, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260003000, 1793260003000),
('cmscntboard0004', 'cmscnt0004', 'cmsboard0004', 40, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260004000, 1793260004000),
('cmscntboard0005', 'cmscnt0005', 'cmsboard0005', 50, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260005000, 1793260005000),
('cmscntboard0006', 'cmscnt0006', 'cmsboard0006', 60, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260006000, 1793260006000),
('cmscntboard0007', 'cmscnt0007', 'cmsboard0007', 70, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260007000, 1793260007000),
('cmscntboard0008', 'cmscnt0008', 'cmsboard0008', 80, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260008000, 1793260008000),
('cmscntboard0009', 'cmscnt0009', 'cmsboard0009', 90, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260009000, 1793260009000),
('cmscntboard0010', 'cmscnt0010', 'cmsboard0010', 100, 'Y', 'ENABLED', NULL, NULL, 'sysuseroid', 'sysuseroid', 1793260010000, 1793260010000);

-- 리비전 생성 후 콘텐츠 포인터 연결 (순환 참조 FK 안전)
UPDATE now_cms_cnt SET draft_rev_oid = CASE oid
    WHEN 'cmscnt0001' THEN 'cmsrev0001'
    WHEN 'cmscnt0002' THEN 'cmsrev0002'
    WHEN 'cmscnt0003' THEN 'cmsrev0003'
    WHEN 'cmscnt0004' THEN 'cmsrev0004'
    WHEN 'cmscnt0005' THEN 'cmsrev0005'
    WHEN 'cmscnt0006' THEN 'cmsrev0006'
    WHEN 'cmscnt0007' THEN 'cmsrev0007'
    WHEN 'cmscnt0008' THEN 'cmsrev0008'
    WHEN 'cmscnt0009' THEN 'cmsrev0009'
    WHEN 'cmscnt0010' THEN 'cmsrev0010'
END WHERE oid IN ('cmscnt0001', 'cmscnt0002', 'cmscnt0003', 'cmscnt0004', 'cmscnt0005', 'cmscnt0006', 'cmscnt0007', 'cmscnt0008', 'cmscnt0009', 'cmscnt0010');
UPDATE now_cms_cnt SET live_rev_oid = CASE oid
    WHEN 'cmscnt0001' THEN 'cmsrev0001'
    WHEN 'cmscnt0002' THEN 'cmsrev0002'
    WHEN 'cmscnt0003' THEN 'cmsrev0003'
    WHEN 'cmscnt0004' THEN 'cmsrev0004'
    WHEN 'cmscnt0005' THEN 'cmsrev0005'
    WHEN 'cmscnt0006' THEN 'cmsrev0006'
    WHEN 'cmscnt0007' THEN NULL
    WHEN 'cmscnt0008' THEN NULL
    WHEN 'cmscnt0009' THEN 'cmsrev0009'
    WHEN 'cmscnt0010' THEN 'cmsrev0010'
END WHERE oid IN ('cmscnt0001', 'cmscnt0002', 'cmscnt0003', 'cmscnt0004', 'cmscnt0005', 'cmscnt0006', 'cmscnt0007', 'cmscnt0008', 'cmscnt0009', 'cmscnt0010');
