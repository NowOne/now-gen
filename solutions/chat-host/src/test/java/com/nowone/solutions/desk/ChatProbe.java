package com.nowone.solutions.desk;

import com.nowone.chat.cmm.Chat.Changed;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

/** 시험 JAR에만 포함한다. 임시 DB의 커밋 결과와 전달 신호를 별도로 관찰한다. */
@RestController
public class ChatProbe {
    private final org.springframework.context.ApplicationContext applicationContext;
    private final JdbcTemplate jdbcTemplate;
    private final List<Changed> events = new CopyOnWriteArrayList<>();

    ChatProbe(JdbcTemplate jdbcTemplate, org.springframework.context.ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
        this.jdbcTemplate = jdbcTemplate;
        jdbcTemplate.execute(
                "alter table now_chat_message add constraint if not exists rollback_send check (request_id <> 'rollback')");
    }

    @PostMapping("/api/mirror")
    void mirror(@RequestBody Map<String, String> data) {
        jdbcTemplate.update(
                "insert into ZETA.now_chat_room select * from PUBLIC.now_chat_room where oid=?", data.get("room"));
        jdbcTemplate.update(
                "insert into ZETA.now_chat_room_member select * from PUBLIC.now_chat_room_member where room_oid=?",
                data.get("room"));
    }

    @PostMapping("/api/expire")
    void expire(jakarta.servlet.http.HttpSession session) {
        session.invalidate();
    }

    @PostMapping("/api/revoke")
    void revoke(@RequestBody Map<String, String> data) {
        jdbcTemplate.update(
                "update now_chat_room_member set left_at=? where room_oid=? and user_oid='b'",
                System.currentTimeMillis(),
                data.get("room"));
    }

    @PostMapping("/api/futureVersion")
    void futureVersion() {
        jdbcTemplate.update("update now_chat_message set content_version=2 where request_id='legacy'");
    }

    /** 3인 방은 시험 DB에만 직접 구성한다. 개설 명령과 메시지 처리는 변경하지 않는다. */
    @PostMapping("/api/trio")
    void trio() {
        jdbcTemplate.update(
                "insert into now_chat_room(oid,room_type,message_seq,change_seq) values ('trio','GROUP',0,0)");
        for (String user : List.of("a", "b", "c")) {
            jdbcTemplate.update(
                    "insert into now_chat_room_member(oid,room_oid,user_oid,joined_at) values (?,'trio',?,1)",
                    "trio-" + user,
                    user);
        }
    }

    @PostMapping("/api/seed")
    void seed(@RequestBody Map<String, String> body) {
        String room = body.get("room");
        jdbcTemplate.update(
                "insert into now_chat_message(oid,room_oid,sender_oid,request_id,message_seq,change_seq,content_type,content_version,body) select 'm'||x,?,case mod(x,2) when 0 then 'a' else 'b' end,'r'||x,x,x,'TEXT',1,'기록 '||x from system_range(1,100000)",
                room);
        jdbcTemplate.update("update now_chat_room set message_seq=100000,change_seq=100000 where oid=?", room);
    }

    @GetMapping("/api/plan")
    String plan(@RequestParam String room, @RequestParam long end) {
        return jdbcTemplate.queryForObject(
                "explain analyze select * from now_chat_message where room_oid=? and message_seq between ? and ? order by message_seq desc fetch first 50 rows only",
                String.class,
                room,
                end - 49,
                end);
    }

    private volatile boolean crash;

    @PostMapping("/api/crash")
    void crash() {
        crash = true;
    }

    @org.springframework.core.annotation.Order(org.springframework.core.Ordered.HIGHEST_PRECEDENCE)
    @EventListener
    public void record(Changed changed) {
        if (crash) Runtime.getRuntime().halt(87);
        events.add(changed);
    }

    @PostMapping("/api/rejectAnswer")
    void rejectAnswer() {
        jdbcTemplate.execute(
                "alter table now_chat_card_response add constraint reject_answer check (change_seq<>101) nocheck");
    }

    @PostMapping("/api/allowAnswer")
    void allowAnswer() {
        jdbcTemplate.execute("alter table now_chat_card_response drop constraint reject_answer");
    }

    @GetMapping("/api/probe")
    Map<String, Object> probe() {
        return Map.of(
                "notifiers",
                applicationContext.getBeanNamesForType(com.nowone.chat.service.ChatNotifier.class),
                "answers",
                jdbcTemplate.queryForObject("select count(*) from now_chat_card_response", Integer.class),
                "rooms",
                jdbcTemplate.queryForList("select oid,message_seq,change_seq from now_chat_room order by oid"),
                "members",
                jdbcTemplate.queryForList("select user_oid from now_chat_room_member order by user_oid", String.class),
                "ids",
                jdbcTemplate.queryForList("select oid from now_chat_message order by message_seq", String.class),
                "events",
                events);
    }
}
