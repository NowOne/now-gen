-- 기존 공개 게시판의 독자 범위와 기본 설정을 유지한다.
alter table now_cms_board add column dept_oid varchar(50);
alter table now_cms_board add column write_yn varchar(1);
alter table now_cms_board add column comment_yn varchar(1);
insert into content_schema_history values (2, 'V002__staff_board.sql', current_timestamp);
