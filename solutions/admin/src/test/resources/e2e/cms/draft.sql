INSERT INTO now_cms_cnt
    (oid, cnt_type, cnt_status, cnt_title, owner_user_oid, item_status, insert_user, update_user, insert_time, update_time)
VALUES ('e2eReview', 'POST', 'REVIEW', '발행 대기', 'sysuseroid', 'ENABLED', 'sysuseroid', 'sysuseroid', 1700000000000, 1700000000000);

INSERT INTO now_cms_cnt_rev
    (oid, cnt_oid, version_no, cnt_title, body_format, cnt_body, item_status, insert_user, update_user, insert_time, update_time)
VALUES ('e2eDraft', 'e2eNotice', 3, '작업 중 공지', 'HTML', '<p>초안</p>', 'ENABLED', 'sysuseroid', 'sysuseroid', 1700000000000, 1700000000000),
       ('e2ePending', 'e2eReview', 1, '발행 대기', 'HTML', '<p>검토 중</p>', 'ENABLED', 'sysuseroid', 'sysuseroid', 1700000000000, 1700000000000);

UPDATE now_cms_cnt SET draft_rev_oid='e2eDraft' WHERE oid='e2eNotice';
UPDATE now_cms_cnt SET draft_rev_oid='e2ePending' WHERE oid='e2eReview';
