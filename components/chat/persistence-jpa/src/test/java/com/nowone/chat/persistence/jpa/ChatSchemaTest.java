package com.nowone.chat.persistence.jpa;

import static org.junit.jupiter.api.Assertions.*;

import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.jupiter.api.Test;

class ChatSchemaTest {
    /** 동일 방·참여자·전송·응답의 키를 각각 중복시키고 다른 방의 원문도 참조해 실제 DB 제약이 거절하는지 확인한다. */
    @Test
    void databaseEnforcesRoomScopedKeys() {
        try (SessionFactory factory = new Configuration()
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:chat_" + UUID.randomUUID())
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .addAnnotatedClass(ChatRoomEntity.class)
                .addAnnotatedClass(ChatMemberEntity.class)
                .addAnnotatedClass(ChatMessageEntity.class)
                .addAnnotatedClass(ChatRevisionEntity.class)
                .addAnnotatedClass(ChatMentionEntity.class)
                .addAnnotatedClass(ChatPreferenceEntity.class)
                .addAnnotatedClass(ChatAuditEntity.class)
                .addAnnotatedClass(ChatPolicyEntity.class)
                .addAnnotatedClass(ChatWorkEntity.class)
                .addAnnotatedClass(ChatReactionEntity.class)
                .addAnnotatedClass(ChatResponseEntity.class)
                .buildSessionFactory()) {
            factory.inTransaction(session -> session.doWork(connection -> {
                try (Statement sql = connection.createStatement()) {
                    String room =
                            "insert into now_chat_room(oid,room_type,direct_first,direct_second,message_seq,change_seq) values ";
                    sql.executeUpdate(room + "('r','DIRECT','a','b',0,0),('s','DIRECT','b','c',0,0)");
                    reject(sql, room + "('x','DIRECT','a','b',0,0)", "23505");
                    String member = "insert into now_chat_room_member(oid,room_oid,user_oid,joined_at) values ";
                    sql.executeUpdate(member + "('ma','r','a',1),('mb','r','b',1),('ms','s','b',1)");
                    reject(sql, member + "('x','r','a',1)", "23505");
                    String message =
                            "insert into now_chat_message(oid,room_oid,sender_oid,request_id,message_seq,change_seq,content_type,content_version,body) values ";
                    sql.executeUpdate(message + "('m','r','a','req',1,1,'YES_NO',1,'question')");
                    reject(sql, message + "('x','r','a','req',2,2,'TEXT',1,'x')", "23505");
                    reject(sql, message + "('x','r','b','req',1,2,'TEXT',1,'x')", "23505");
                    reject(sql, message + "('x','r','b','req',2,1,'TEXT',1,'x')", "23505");
                    reject(sql, message + "('x','s','a','req',1,1,'TEXT',1,'x')", "23506");
                    String answer =
                            "insert into now_chat_card_response(oid,room_oid,message_oid,responder_oid,response_value,change_seq) values ";
                    reject(sql, answer + "('x','s','m','b','YES',2)", "23506");
                    reject(sql, answer + "('x','r','m','c','YES',2)", "23506");
                    sql.executeUpdate(answer + "('v','r','m','b','YES',2)");
                    reject(sql, answer + "('x','r','m','b','NO',3)", "23505");
                }
            }));
        }
    }

    private static void reject(Statement sql, String insert, String expectedState) {
        SQLException error = assertThrows(SQLException.class, () -> sql.executeUpdate(insert));
        assertEquals(expectedState, error.getSQLState(), insert);
    }
}
