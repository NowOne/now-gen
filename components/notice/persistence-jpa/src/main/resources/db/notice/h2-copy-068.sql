-- H2 전용. 기본값으로 기존 알림을 확인·상위 보고에서 제외한다.
INSERT INTO now_notice_outbox (oid,company_oid,event_id,recipient_oid,importance,title,body,due_at,next_at,attempts,state,delivered_at)
SELECT CAST(RANDOM_UUID() AS VARCHAR),company_oid,event_id,recipient_oid,importance,title,body,due_at,next_at,attempts,state,delivered_at FROM old_notice_outbox;
INSERT INTO now_notice_attempt (oid,company_oid,event_id,recipient_oid,attempt_no,attempted_at,state)
SELECT CAST(RANDOM_UUID() AS VARCHAR),company_oid,event_id,recipient_oid,attempt_no,attempted_at,state FROM old_notice_attempt;
INSERT INTO now_notice_muted (oid,company_oid,recipient_oid,importance)
SELECT CAST(RANDOM_UUID() AS VARCHAR),company_oid,recipient_oid,importance FROM old_notice_muted;
INSERT INTO now_notice_template (oid,company_oid,event_type,language_tag,channel_name,revision,title,body)
SELECT CAST(RANDOM_UUID() AS VARCHAR),company_oid,event_type,language_tag,channel_name,revision,title,body FROM old_notice_template;
