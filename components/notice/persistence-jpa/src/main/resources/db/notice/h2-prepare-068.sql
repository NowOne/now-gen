-- H2 전용. 기존 행을 보존한 뒤 notice.sql, lock-rows.sql, h2-copy-068.sql을 순서대로 적용한다.
ALTER TABLE now_notice_attempt RENAME TO old_notice_attempt;
ALTER TABLE now_notice_outbox RENAME TO old_notice_outbox;
ALTER TABLE now_notice_muted RENAME TO old_notice_muted;
ALTER TABLE now_notice_template RENAME TO old_notice_template;
