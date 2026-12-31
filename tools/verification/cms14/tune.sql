-- 전용 시험 DB에서만 사용한다. 운영 배포 DDL과 분리한다.
CREATE INDEX cms14_board_cover ON public.now_cms_cnt_board(board_oid,cnt_oid) WHERE item_status='ENABLED';
CREATE INDEX cms14_live_cover ON public.now_cms_cnt(oid) INCLUDE(live_rev_oid,cnt_type)
    WHERE item_status='ENABLED' AND cnt_status<>'ARCHIVED';
CREATE INDEX cms14_event_lookup ON public.now_cms_cnt_pub_evt(cnt_oid,rev_oid,pub_status,published_time DESC)
    INCLUDE(insert_time,oid);
VACUUM ANALYZE;
