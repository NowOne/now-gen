package com.nowone.solutions.desk.notice;

import com.nowone.approval.inter.ApprovalService.*;
import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.*;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.web.chat.ChatSession;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;

public class NoticeAction implements Action<Send>, ChatCardHandler {
    private final EntityManager entityManager;
    private final ObjectProvider<ChatService> chats;
    private final ChatRepository chatRepository;
    private final ChatSession chatSession;
    private final String tenant;
    private final String reviewer;
    private final ScopedValue<String> issuing = ScopedValue.newInstance();

    public NoticeAction(
            EntityManager entityManager,
            ObjectProvider<ChatService> chats,
            ChatRepository chatRepository,
            ChatSession chatSession,
            @Value("${now.chat.approval.company}") String tenant,
            @Value("${now.chat.approval.reviewer}") String reviewer) {
        this.entityManager = entityManager;
        this.chats = chats;
        this.chatRepository = chatRepository;
        this.chatSession = chatSession;
        this.tenant = tenant;
        this.reviewer = reviewer;
    }

    public String name() {
        return "DESK_NOTICE";
    }

    public void checkScope(String company, String schema) {
        if (!company.equals(tenant) || !company.equals(schema)) throw new ChatException(ChatException.Code.DENIED);
    }

    public boolean supports(String type, int version) {
        return "APPROVAL".equals(type) && version == 1;
    }

    public void validate(Content content) {
        if (!issuing.isBound() || !issuing.get().equals(content.body()))
            throw new ChatException(ChatException.Code.INVALID);
    }

    public void validateAnswer(Actor actor, Message message, String value) {
        throw new ChatException(ChatException.Code.DENIED);
    }

    Message post(Send input, String oid) {
        return ScopedValue.where(issuing, oid)
                .call(() -> chats.getObject()
                        .send(new Send(input.roomId(), input.requestId(), new Content("APPROVAL", 1, oid))));
    }

    public Subject prepare(CmUserInfo actor, String oid, Send input) {
        Actor sender = chatSession.current();
        if (!chatSession.canChatWith(sender, reviewer)
                || !chatRepository.receipts(sender).stream()
                        .anyMatch(r -> r.roomId().equals(input.roomId()) && "GROUP".equals(r.roomType()))
                || chatRepository
                        .memberRoom(new Actor(sender.company(), reviewer), input.roomId(), false)
                        .isEmpty()) throw new ChatException(ChatException.Code.DENIED);
        ChatNoticeDraftEntity draft = new ChatNoticeDraftEntity();
        draft.oid = oid;
        draft.room = input.roomId();
        draft.body = input.content().body();
        entityManager.persist(draft);
        return new Subject(oid, "1", reviewer);
    }

    private ChatNoticeDraftEntity draft(String oid) {
        return entityManager.find(ChatNoticeDraftEntity.class, oid);
    }

    public boolean matches(String oid, Send input) {
        ChatNoticeDraftEntity d = draft(oid);
        return d != null
                && d.room.equals(input.roomId())
                && d.body.equals(input.content().body());
    }

    public boolean canReview(String company, String user) {
        return tenant.equals(company) && reviewer.equals(user);
    }

    public Preview preview(CmUserInfo actor, Reference ref) {
        return new Preview(draft(ref.oid()).body, null, null);
    }

    public boolean current(String company, Reference ref) {
        return chatRepository
                .memberRoom(new Actor(company, ref.requester()), draft(ref.oid()).room, false)
                .isPresent();
    }

    public void apply(String company, String requester, String oid, Subject subject) {
        ChatNoticeDraftEntity d = draft(oid);
        chats.getObject().send(new Send(d.room, "notice-" + oid, new Content("TEXT", 1, "공지 · " + d.body)));
    }
}
