-- 관리자 문구 재정의를 사용하는 기존 회사 스키마마다 한 번 적용한다.
CREATE TABLE IF NOT EXISTS now_share_message (
    comp_oid VARCHAR(50) NOT NULL,
    language_code VARCHAR(8) NOT NULL,
    message_key VARCHAR(100) NOT NULL,
    message_text VARCHAR(500) NOT NULL,
    version_no BIGINT NOT NULL,
    PRIMARY KEY (comp_oid, language_code, message_key)
);
