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
    private final JdbcTemplate jdbcTemplate;
    private final List<Changed> events = new CopyOnWriteArrayList<>();

    ChatProbe(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        jdbcTemplate.execute(
                "alter table now_chat_message add constraint if not exists rollback_send check (request_id <> 'rollback')");
    }

    @EventListener
    public void record(Changed changed) {
        events.add(changed);
    }

    @GetMapping("/api/probe")
    Map<String, Object> probe() {
        return Map.of(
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
