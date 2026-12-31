INSERT INTO now_cms_board(oid,board_type,board_name,board_slug,sort_order,node_depth,full_path,item_status,insert_user,update_user,insert_time,update_time)
SELECT x,'NOTICE',x,x,1,0,'/'||x,'ENABLED','sysuseroid','sysuseroid',1,1 FROM (VALUES ('notice'),('news'),('faq'),('other')) v(x);

INSERT INTO now_cms_cnt_board(oid,cnt_oid,board_oid,sort_order,primary_yn,item_status,insert_user,update_user,insert_time,update_time)
VALUES ('mapping','e2eNotice','notice',0,'Y','ENABLED','sysuseroid','sysuseroid',1,1);

INSERT INTO now_cms_cnt_pub_evt(oid,cnt_oid,rev_oid,pub_status,published_time,sched_key,item_status,insert_user,update_user,insert_time,update_time)
VALUES ('publication','e2eNotice','e2eLive','PUBLISHED',1735689600000,'first','ENABLED','sysuseroid','sysuseroid',1,1);

UPDATE now_cms_cnt SET cnt_status='DRAFT' where oid='e2eNotice';
UPDATE now_cms_cnt_rev SET cnt_summary='공지 요약' where oid='e2eLive';
