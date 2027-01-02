package com.nowone.solutions.desk.notice;

import jakarta.persistence.*;

@Entity
@Table(name = "now_desk_notice_draft")
public class ChatNoticeDraftEntity {
    @Id
    @Column(name = "oid", length = 50)
    protected String oid;

    @Column(name = "room_oid", nullable = false, length = 50)
    protected String room;

    @Column(name = "body", nullable = false, length = 1000)
    protected String body;

    protected ChatNoticeDraftEntity() {}
}
