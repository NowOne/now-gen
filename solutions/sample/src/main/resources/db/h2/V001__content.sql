-- 빈 H2 전용. 기존 DB에서 재실행하지 않는다. 마지막 행이 있어야 이행이 끝난 상태다.

create table now_cms_board (
    default_yn varchar(1),
    node_depth integer,
    delete_time bigint,
    insert_time bigint,
    sort_order bigint,
    update_time bigint,
    item_status varchar(20) not null,
    board_type varchar(30),
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    owner_user_oid varchar(50),
    parent_oid varchar(50),
    update_user varchar(50),
    board_code varchar(60),
    board_name varchar(250) not null,
    board_slug varchar(250),
    full_path varchar(500),
    board_desc varchar(1000),
    primary key (oid),
    constraint uq_now_cms_board_type_slug unique (board_type, board_slug)
);

create table now_cms_cnt (
    delete_time bigint,
    insert_time bigint,
    update_time bigint,
    cnt_status varchar(20) not null,
    item_status varchar(20) not null,
    cnt_type varchar(30) not null,
    delete_user varchar(50),
    draft_rev_oid varchar(50),
    insert_user varchar(50),
    live_rev_oid varchar(50),
    oid varchar(50) not null,
    owner_user_oid varchar(50) not null,
    update_user varchar(50),
    cnt_title varchar(250) not null,
    cnt_summary varchar(1000),
    primary key (oid)
);

create table now_cms_cnt_board (
    primary_yn varchar(1) not null,
    delete_time bigint,
    insert_time bigint,
    sort_order bigint,
    update_time bigint,
    item_status varchar(20) not null,
    board_oid varchar(50) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    primary key (oid),
    constraint uq_now_cms_cnt_board_cnt_board unique (cnt_oid, board_oid)
);

create table now_cms_cnt_media_ref (
    delete_time bigint,
    insert_time bigint,
    sort_order bigint,
    update_time bigint,
    item_status varchar(20) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    media_oid varchar(50) not null,
    oid varchar(50) not null,
    rev_oid varchar(50) not null,
    update_user varchar(50),
    field_key varchar(100) not null,
    primary key (oid)
);

create table now_cms_cnt_pub_evt (
    retry_count integer,
    delete_time bigint,
    failed_time bigint,
    insert_time bigint,
    published_time bigint,
    scheduled_time bigint,
    update_time bigint,
    item_status varchar(20) not null,
    pub_status varchar(20) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    published_user varchar(50),
    rev_oid varchar(50) not null,
    update_user varchar(50),
    error_code varchar(100),
    sched_key varchar(100) not null,
    error_message varchar(500),
    primary key (oid),
    constraint uq_now_cms_cnt_pub_evt_cnt_oid_sched_key unique (cnt_oid, sched_key)
);

create table now_cms_cnt_rev (
    version_no integer not null,
    delete_time bigint,
    insert_time bigint,
    update_time bigint,
    body_format varchar(20) not null,
    item_status varchar(20) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    og_image_media_oid varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    robots varchar(120),
    cnt_title varchar(250) not null,
    seo_title varchar(250),
    change_note varchar(500),
    seo_description varchar(500),
    canonical_url varchar(1000),
    cnt_summary varchar(1000),
    cnt_body clob not null,
    meta_json clob,
    primary key (oid),
    constraint uq_now_cms_cnt_rev_cnt_oid_version_no unique (cnt_oid, version_no)
);

create table now_cms_cnt_taxon (
    delete_time bigint,
    insert_time bigint,
    sort_order bigint,
    update_time bigint,
    item_status varchar(20) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    rev_oid varchar(50) not null,
    taxon_oid varchar(50) not null,
    update_user varchar(50),
    primary key (oid)
);

create table now_cms_content_review (
    delete_time bigint,
    insert_time bigint,
    update_time bigint,
    from_status varchar(20),
    item_status varchar(20) not null,
    review_type varchar(20) not null,
    to_status varchar(20),
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    reviewer_oid varchar(50),
    update_user varchar(50),
    feedback varchar(2000),
    primary key (oid)
);

create table now_cms_preview_token (
    delete_time bigint,
    expire_time bigint not null,
    insert_time bigint,
    update_time bigint,
    cnt_locale varchar(10) not null,
    item_status varchar(20) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    token_hash varchar(128) not null,
    cnt_path varchar(300) not null,
    primary key (oid),
    constraint uq_now_cms_preview_token_hash unique (token_hash)
);

create table now_cms_route (
    primary_yn varchar(1) not null,
    delete_time bigint,
    insert_time bigint,
    update_time bigint,
    cnt_locale varchar(10) not null,
    item_status varchar(20) not null,
    cnt_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    cnt_path varchar(300) not null,
    primary key (oid),
    constraint uq_now_cms_route_locale_path unique (cnt_locale, cnt_path)
);

create table now_cms_taxon (
    node_depth integer,
    delete_time bigint,
    insert_time bigint,
    sort_order bigint,
    update_time bigint,
    item_status varchar(20) not null,
    taxon_type varchar(30),
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    parent_oid varchar(50),
    update_user varchar(50),
    taxon_code varchar(60),
    taxon_name varchar(250),
    taxon_slug varchar(250),
    full_path varchar(500),
    primary key (oid)
);

create table now_cms_webhook (
    retry_count integer,
    timeout_ms integer,
    delete_time bigint,
    insert_time bigint,
    update_time bigint,
    item_status varchar(20) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    webhook_name varchar(100) not null,
    webhook_secret varchar(256),
    event_types varchar(500),
    webhook_url varchar(500) not null,
    primary key (oid)
);

create table now_cms_webhook_event (
    response_status_code integer,
    retry_count integer,
    delete_time bigint,
    delivered_time bigint,
    insert_time bigint,
    scheduled_time bigint,
    update_time bigint,
    item_status varchar(20) not null,
    status varchar(20) not null,
    delete_user varchar(50),
    event_type varchar(50) not null,
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    webhook_oid varchar(50) not null,
    error_message varchar(1000),
    payload clob,
    response_body clob,
    primary key (oid)
);

create table now_flm_attach (
    file_count integer,
    delete_time bigint,
    file_size bigint,
    insert_time bigint,
    update_time bigint,
    biz_type varchar(20) not null,
    item_status varchar(20) not null,
    biz_oid varchar(50) not null,
    delete_user varchar(50),
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    biz_title varchar(250) not null,
    primary key (oid)
);

create table now_flm_file (
    current_version_no integer,
    lock_yn varchar(1) not null,
    delete_time bigint,
    down_count bigint,
    file_size bigint,
    insert_time bigint,
    lock_time bigint,
    update_time bigint,
    file_ext varchar(10),
    file_status varchar(20) not null,
    file_type varchar(20) not null,
    item_status varchar(20) not null,
    current_item_oid varchar(50) not null,
    delete_user varchar(50),
    folder_oid varchar(50) not null,
    insert_user varchar(50),
    lock_user_oid varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    content_type varchar(250),
    file_name varchar(250) not null,
    thumbnail_path varchar(1000),
    file_desc varchar(2000),
    tag_text varchar(2000),
    primary key (oid)
);

create table now_flm_file_asset (
    image_height integer,
    image_width integer,
    page_no integer,
    content_size bigint,
    delete_time bigint,
    insert_time bigint,
    update_time bigint,
    asset_status varchar(20) not null,
    item_status varchar(20) not null,
    lang_code varchar(20),
    storage_type varchar(20) not null,
    asset_type varchar(30) not null,
    delete_user varchar(50),
    file_item_oid varchar(50) not null,
    file_oid varchar(50) not null,
    insert_user varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    storage_key varchar(1000),
    error_msg varchar(2000),
    asset_option varchar(255) not null,
    content_type varchar(255),
    storage_bucket varchar(255),
    content_text clob,
    primary key (oid)
);

create table now_flm_file_folder (
    node_depth integer,
    delete_time bigint,
    insert_time bigint,
    sort_order bigint,
    update_time bigint,
    item_status varchar(20) not null,
    owner_oid varchar(20) not null,
    delete_user varchar(50),
    folder_type varchar(50) not null,
    insert_user varchar(50),
    oid varchar(50) not null,
    parent_oid varchar(50),
    update_user varchar(50),
    folder_name varchar(250) not null,
    folder_note varchar(500),
    full_path varchar(500),
    primary key (oid)
);

create table now_flm_file_item (
    image_height integer,
    image_width integer,
    page_count integer,
    version_no integer not null,
    delete_time bigint,
    file_size bigint,
    insert_time bigint,
    source_modified_time bigint,
    update_time bigint,
    video_duration bigint,
    item_status varchar(20) not null,
    parse_status varchar(20) not null,
    scan_status varchar(20) not null,
    source_type varchar(20) not null,
    storage_type varchar(20) not null,
    upload_status varchar(20) not null,
    delete_user varchar(50),
    file_oid varchar(50) not null,
    insert_user varchar(50),
    item_ext varchar(50),
    oid varchar(50) not null,
    update_user varchar(50),
    file_hash varchar(64),
    item_name varchar(500) not null,
    source_id varchar(500),
    source_version varchar(500),
    source_uri varchar(1000),
    storage_key varchar(1000) not null,
    thumbnail_path varchar(1000),
    content_type varchar(255),
    storage_bucket varchar(255),
    text_content clob,
    primary key (oid)
);
create index idx_now_cms_board_parent on now_cms_board (parent_oid);
create index idx_now_cms_board_status on now_cms_board (item_status);
create index idx_now_cms_board_default on now_cms_board (default_yn);
create index idx_now_cms_board_owner on now_cms_board (owner_user_oid);
create index idx_now_cms_cnt_type_status_update_time on now_cms_cnt (cnt_type, cnt_status, update_time);
create index idx_now_cms_cnt_status_update_time on now_cms_cnt (cnt_status, update_time);
create index idx_now_cms_cnt_owner_update_time on now_cms_cnt (owner_user_oid, update_time);
create index idx_now_cms_cnt_title on now_cms_cnt (cnt_title);
create index idx_now_cms_cnt_board_board_sort on now_cms_cnt_board (board_oid, sort_order);
create index idx_now_cms_cnt_board_cnt_primary on now_cms_cnt_board (cnt_oid, primary_yn);
create index idx_now_cms_cnt_media_ref_rev_sort on now_cms_cnt_media_ref (cnt_oid, rev_oid, sort_order);
create index idx_now_cms_cnt_media_ref_media on now_cms_cnt_media_ref (media_oid);
create index idx_now_cms_cnt_media_ref_field on now_cms_cnt_media_ref (field_key);
create index idx_now_cms_cnt_pub_evt_status_scheduled_time on now_cms_cnt_pub_evt (pub_status, scheduled_time);
create index idx_now_cms_cnt_pub_evt_cnt_status_scheduled_time on now_cms_cnt_pub_evt (cnt_oid, pub_status, scheduled_time);
create index idx_now_cms_cnt_rev_cnt_insert_time on now_cms_cnt_rev (cnt_oid, insert_time);
create index idx_now_cms_cnt_taxon_rev_sort on now_cms_cnt_taxon (cnt_oid, rev_oid, sort_order);
create index idx_now_cms_cnt_taxon_taxon_sort on now_cms_cnt_taxon (taxon_oid, sort_order);
create index idx_now_cms_cnt_taxon_status on now_cms_cnt_taxon (item_status);
create index idx_now_cms_preview_token_scope_active on now_cms_preview_token (cnt_oid, cnt_locale, cnt_path, item_status);
create index idx_now_cms_preview_token_expire_time on now_cms_preview_token (expire_time);
create index idx_now_cms_preview_token_status_update_time on now_cms_preview_token (item_status, update_time);
create index idx_now_cms_route_cnt_locale_primary on now_cms_route (cnt_oid, cnt_locale, primary_yn);
create index idx_now_cms_taxon_type_slug on now_cms_taxon (taxon_type, taxon_slug);
create index idx_now_cms_taxon_parent on now_cms_taxon (parent_oid);
create index idx_now_cms_taxon_parent_sort on now_cms_taxon (parent_oid, sort_order);
create index idx_now_cms_taxon_status on now_cms_taxon (item_status);
create index idx_now_cms_webhook_status on now_cms_webhook (item_status);
create index idx_now_cms_webhook_event_delivery on now_cms_webhook_event (webhook_oid, status, scheduled_time);
create index idx_now_cms_webhook_event_pending on now_cms_webhook_event (status, scheduled_time);
alter table now_cms_cnt_board add constraint FKr07mdghxxdt9ri8membok5dyy foreign key (board_oid) references now_cms_board;
alter table now_cms_cnt_board add constraint FK2r1q0nfstl90n59y26bw6yuxy foreign key (cnt_oid) references now_cms_cnt;
alter table now_cms_cnt_taxon add constraint FK6qrsapht79xlch4kp28u3eskq foreign key (cnt_oid) references now_cms_cnt;
alter table now_cms_cnt_taxon add constraint FKivhpe0qytxj5kdi3c8fc57j6 foreign key (rev_oid) references now_cms_cnt_rev;
alter table now_cms_cnt_taxon add constraint FKpnv66xthrb0tkq20vc030gf2i foreign key (taxon_oid) references now_cms_taxon;
alter table now_flm_file add constraint FKh0bpejbl0r4l44b45rtbrya12 foreign key (current_item_oid) references now_flm_file_item;

create table content_schema_history (
    version integer primary key,
    script varchar(100) not null,
    installed_at timestamp with time zone not null
);
insert into content_schema_history (version, script, installed_at)
values (1, 'V001__content.sql', current_timestamp);
