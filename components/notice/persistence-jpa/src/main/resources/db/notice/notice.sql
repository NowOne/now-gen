CREATE TABLE now_notice_lock (oid VARCHAR(50) NOT NULL PRIMARY KEY);
CREATE TABLE now_notice_outbox (
    oid VARCHAR(50) NOT NULL PRIMARY KEY,
    company_oid VARCHAR(50) NOT NULL,
    event_id VARCHAR(128) NOT NULL,
    recipient_oid VARCHAR(50) NOT NULL,
    importance VARCHAR(12) NOT NULL,
    title VARCHAR(250) NOT NULL,
    body VARCHAR(2000) NOT NULL,
    due_at BIGINT NOT NULL,
    next_at BIGINT NOT NULL,
    attempts INTEGER NOT NULL,
    state VARCHAR(16) NOT NULL,
    delivered_at BIGINT,
    ack_required BOOLEAN DEFAULT FALSE NOT NULL,
    read_at BIGINT,
    ack_due_at BIGINT,
    ack_at BIGINT,
    escalated_at BIGINT,
    UNIQUE (company_oid,event_id,recipient_oid)
);
CREATE INDEX idx_notice_jpa_due ON now_notice_outbox(company_oid,state,next_at);
CREATE INDEX idx_notice_jpa_inbox ON now_notice_outbox(company_oid,recipient_oid,state,delivered_at);
CREATE INDEX idx_notice_report ON now_notice_outbox(company_oid,state,ack_required,ack_at,escalated_at,ack_due_at);
CREATE TABLE now_notice_muted (
    oid VARCHAR(50) NOT NULL PRIMARY KEY,
    company_oid VARCHAR(50) NOT NULL,
    recipient_oid VARCHAR(50) NOT NULL,
    importance VARCHAR(12) NOT NULL,
    UNIQUE (company_oid,recipient_oid,importance)
);
CREATE TABLE now_notice_attempt (
    oid VARCHAR(50) NOT NULL PRIMARY KEY,
    company_oid VARCHAR(50) NOT NULL,
    event_id VARCHAR(128) NOT NULL,
    recipient_oid VARCHAR(50) NOT NULL,
    attempt_no INTEGER NOT NULL,
    attempted_at BIGINT NOT NULL,
    state VARCHAR(16) NOT NULL,
    UNIQUE (company_oid,event_id,recipient_oid,attempt_no),
    FOREIGN KEY (company_oid,event_id,recipient_oid)
        REFERENCES now_notice_outbox(company_oid,event_id,recipient_oid)
);
CREATE TABLE now_notice_template (
    oid VARCHAR(50) NOT NULL PRIMARY KEY,
    company_oid VARCHAR(50) NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    language_tag VARCHAR(16) NOT NULL,
    channel_name VARCHAR(16) NOT NULL,
    revision INTEGER NOT NULL,
    title VARCHAR(250) NOT NULL,
    body VARCHAR(2000) NOT NULL,
    UNIQUE (company_oid,event_type,language_tag,channel_name,revision)
);
