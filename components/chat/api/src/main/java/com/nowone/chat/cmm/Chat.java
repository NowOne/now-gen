package com.nowone.chat.cmm;

import com.nowone.chat.service.ChatException;
import java.util.List;

/** 회사는 호스트 인증 문맥에서만 얻는다. 클라이언트 명령에는 발신자와 회사를 받지 않는다. */
public final class Chat {
    private Chat() {}

    public record Actor(String company, String user) {
        public Actor {
            if (company == null || company.isBlank() || user == null || user.isBlank()) {
                throw new ChatException(ChatException.Code.DENIED);
            }
        }
    }

    public record Receipt(
            String roomId,
            long readSeq,
            long unread,
            long peerReadSeq,
            String roomType,
            long visibleAfter,
            long joinedAt) {}

    public record Conversation(String roomId, List<String> members) {}

    public record Room(String roomId, long messageSeq, long changeSeq) {}

    public record Attachment(String name, String mediaType, byte[] data) {}

    public record Content(String type, int version, String body) {
        public Content {
            if (type == null || type.isBlank() || version <= 0 || body == null || body.isBlank()) {
                throw new ChatException(ChatException.Code.INVALID);
            }
        }
    }

    public record Send(String roomId, String requestId, Content content, String replyTo, List<String> mentions) {
        public Send(String roomId, String requestId, Content content, String replyTo) {
            this(roomId, requestId, content, replyTo, null);
        }

        public Send(String roomId, String requestId, Content content) {
            this(roomId, requestId, content, null);
        }
    }

    public record Forward(String roomId, String messageId, String target, String requestId) {}

    public record Reaction(String roomId, String messageId, Boolean active) {}

    public record Quote(String messageId, long messageSeq, String sender, String summary) {}

    public record Interaction(String messageId, long count, boolean mine, boolean forwarded, Quote quote) {}

    public record Respond(String roomId, String messageId, String value) {}

    public sealed interface Change permits Message, Answer, Skipped {
        /** 변경을 적용할 방을 식별한다. */
        String roomId();
        /** 원문과 응답을 같은 타임라인 항목에 연결한다. */
        String messageId();
        /** 방 안에서 메시지 생성과 응답에 공통으로 부여한 변경 순번이다. */
        long changeSeq();
    }

    public record Skipped(String roomId, String messageId, long changeSeq, boolean skipped) implements Change {}

    public record Message(
            String messageId,
            String roomId,
            String sender,
            String requestId,
            long messageSeq,
            long changeSeq,
            Content content,
            Long sentAt)
            implements Change {
        /** 시각이 저장되지 않은 이전 메시지도 읽을 수 있게 한다. */
        public Message(
                String messageId,
                String roomId,
                String sender,
                String requestId,
                long messageSeq,
                long changeSeq,
                Content content) {
            this(messageId, roomId, sender, requestId, messageSeq, changeSeq, content, null);
        }
    }

    public record Answer(String roomId, String messageId, String responder, String value, long changeSeq)
            implements Change {}
    /** answer는 응답이 없는 경우에만 null이다. */
    public record Entry(Message message, Answer answer) {}

    public record History(Room snapshot, List<Entry> entries) {
        public History {
            entries = List.copyOf(entries);
        }
    }
    /** 마지막 항목 이후부터 같은 through까지 이어 읽는다. through는 첫 조회에서 고정한다. */
    public record Changes(long through, List<Change> items) {
        public Changes {
            items = List.copyOf(items);
        }
    }

    public record Changed(String company, String roomId, long changeSeq) {}

    public record Revise(
            String roomId, String messageId, String requestId, long expected, String action, String body) {}

    public record Revision(String actor, long at, String action, long previous, long version, String body) {}

    public record AlertSetting(String roomId, String mode) {}

    public record Alerts(java.util.Map<String, String> modes, java.util.Map<String, Long> incoming) {}

    public record Mention(String roomId, String messageId, long messageSeq, String sender) {}

    public record Retention(
            String company, String action, int days, boolean files, String version, long cutoff, int limit) {}

    public record Audit(String company, String actor, long at, String action, String scope, int total) {}

    public record RetentionResult(
            String version,
            int days,
            boolean files,
            long cutoff,
            long messages,
            long filesDue,
            long revisions,
            int processed,
            List<Audit> log) {}

    public record Work(String roomId, String requestId, String type, String title, List<String> people, long due) {}

    public record WorkDetail(Work original, boolean done, boolean canFinish) {}
}
