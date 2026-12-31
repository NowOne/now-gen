CREATE TABLE now_cms_comment (
  oid VARCHAR(50) PRIMARY KEY,
  cnt_oid VARCHAR(50) NOT NULL,
  parent_oid VARCHAR(50),
  body VARCHAR(2000) NOT NULL,
  item_status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
  delete_user VARCHAR(50),
  delete_time BIGINT,
  insert_user VARCHAR(50) NOT NULL,
  update_user VARCHAR(50),
  insert_time BIGINT NOT NULL,
  update_time BIGINT,
  CONSTRAINT uq_now_cms_comment_cnt_oid UNIQUE (cnt_oid, oid)
);

CREATE INDEX idx_now_cms_comment_cnt_time ON now_cms_comment (cnt_oid, insert_time, oid);

ALTER TABLE now_cms_comment ADD FOREIGN KEY (cnt_oid) REFERENCES now_cms_cnt (oid);

ALTER TABLE now_cms_comment ADD FOREIGN KEY (cnt_oid, parent_oid) REFERENCES now_cms_comment (cnt_oid, oid);

insert into content_schema_history values (3, 'V003__staff_comment.sql', current_timestamp);
