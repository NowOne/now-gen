INSERT INTO now_cms_cnt
    (oid, cnt_type, cnt_status, cnt_title, owner_user_oid, item_status, insert_user, update_user, insert_time, update_time)
VALUES ('e2eNotice', 'POST', 'PUBLISHED', '공개 공지', 'sysuseroid', 'ENABLED', 'sysuseroid', 'sysuseroid', 1700000000000, 1700000000000);

INSERT INTO now_cms_cnt_rev
    (oid, cnt_oid, version_no, cnt_title, body_format, cnt_body, item_status, insert_user, update_user, insert_time, update_time)
VALUES ('e2ePrevious', 'e2eNotice', 1, '이전 공지', 'HTML', '<p>이전 본문</p>', 'ENABLED', 'sysuseroid', 'sysuseroid', 1690000000000, 1690000000000),
       ('e2eLive', 'e2eNotice', 2, '공개 공지', 'HTML', '<p>공개 본문</p>', 'ENABLED', 'sysuseroid', 'sysuseroid', 1700000000000, 1700000000000);

UPDATE now_cms_cnt SET live_rev_oid='e2eLive' WHERE oid='e2eNotice';

INSERT INTO now_cms_route
    (oid, cnt_locale, cnt_path, cnt_oid, primary_yn, item_status, insert_user, update_user, insert_time, update_time)
VALUES ('e2eRoute', 'ko', '/e2e/notice', 'e2eNotice', 'Y', 'ENABLED', 'sysuseroid', 'sysuseroid', 1700000000000, 1700000000000);
