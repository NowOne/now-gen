package com.nowone.chat.service.impl;

import static com.nowone.chat.service.ChatException.Code.*;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.*;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Transactional(readOnly = true)
public class DefaultChatService implements ChatService {
    private final ChatIdentity chatIdentity;
    private final ChatRepository chatRepository;
    private final ChatNotifier chatNotifier;
    private final List<ChatCardHandler> chatCardHandlers;

    public DefaultChatService(
            ChatIdentity chatIdentity,
            ChatRepository chatRepository,
            ChatNotifier chatNotifier,
            List<ChatCardHandler> chatCardHandlers) {
        this.chatIdentity = chatIdentity;
        this.chatRepository = chatRepository;
        this.chatNotifier = chatNotifier;
        this.chatCardHandlers = List.copyOf(chatCardHandlers);
    }

    private List<String> eligible(Actor actor, List<String> members, int minimum) {
        if (members == null) throw new ChatException(INVALID);
        List<String> users = members.stream().distinct().toList();
        if (users.size() < minimum) throw new ChatException(INVALID);
        for (String user : users) {
            requireText(user);
            if (actor.user().equals(user) || !chatIdentity.canChatWith(actor, user)) throw new ChatException(DENIED);
        }
        return users;
    }

    @Override
    @Transactional
    public Room group(String requestId, List<String> members) {
        Actor actor = current();
        requireText(requestId);
        return chatRepository.createGroup(actor, requestId, eligible(actor, members, 2));
    }

    @Override
    @Transactional
    public Room invite(String roomId, List<String> members) {
        Actor actor = current();
        memberRoom(actor, roomId, true);
        return chatRepository.invite(actor, roomId, eligible(actor, members, 1));
    }

    @Override
    @Transactional
    public Room leave(String roomId) {
        Actor actor = current();
        memberRoom(actor, roomId, true);
        return chatRepository.leave(actor, roomId);
    }

    @Override
    @Transactional
    public Room open(String peer) {
        Actor actor = current();
        requireText(peer);
        if (actor.user().equals(peer) || !chatIdentity.canChatWith(actor, peer)) throw new ChatException(DENIED);
        return chatRepository.openDirect(actor, peer);
    }

    @Override
    public List<Message> search(String q, String roomId, String cursorRoom, Long before) {
        requireText(q);
        if (q.length() > 200 || (cursorRoom == null) != (before == null) || (before != null && before <= 0))
            throw new ChatException(INVALID);
        return chatRepository.search(current(), q.strip(), roomId, cursorRoom, before);
    }

    @Override
    @Transactional
    public Message attach(String roomId, String requestId, Attachment file) {
        Actor actor = current();
        requireText(requestId);
        Room room = memberRoom(actor, roomId, true);
        Content content = new Content("FILE", 1, file.data().length + ":" + file.name());
        Optional<Message> prior = chatRepository.findRequest(actor, roomId, requestId);
        if (prior.isPresent()) {
            Message original = prior.get();
            if (!original.content().equals(content)
                    || !chatRepository.sameReference(actor, original.messageId(), null, null)
                    || !java.util.Arrays.equals(
                            file.data(),
                            chatRepository
                                    .attachment(actor, original.messageId())
                                    .data())) throw new ChatException(REQUEST_CONFLICT);
            return original;
        }
        Message saved = chatRepository.append(actor, room, new Send(roomId, requestId, content));
        chatRepository.store(actor, saved.messageId(), file);
        afterCommit(actor, saved);
        return saved;
    }

    @Override
    public Attachment download(String roomId, String messageId) {
        Actor actor = current();
        memberRoom(actor, roomId, false);
        chatRepository
                .entry(actor, roomId, messageId)
                .filter(e -> "FILE".equals(e.message().content().type()))
                .orElseThrow(() -> new ChatException(DENIED));
        return chatRepository.attachment(actor, messageId);
    }

    @Override
    public List<Interaction> interactions(String roomId, List<String> messageIds) {
        if (messageIds == null || messageIds.isEmpty() || messageIds.size() > 100) throw new ChatException(INVALID);
        Actor actor = current();
        memberRoom(actor, roomId, false);
        return chatRepository.interactions(actor, roomId, messageIds);
    }

    private Message source(Actor actor, String roomId, String id) {
        requireText(id);
        return chatRepository
                .entry(actor, roomId, id)
                .orElseThrow(() -> new ChatException(DENIED))
                .message();
    }

    @Override
    @Transactional
    public Interaction react(Reaction command) {
        if (command.active() == null) throw new ChatException(INVALID);
        Actor actor = current();
        memberRoom(actor, command.roomId(), true);
        source(actor, command.roomId(), command.messageId());
        chatRepository.react(actor, command);
        return chatRepository
                .interactions(actor, command.roomId(), List.of(command.messageId()))
                .getFirst();
    }

    @Override
    @Transactional
    public Message forward(Forward command) {
        Actor actor = current();
        requireText(command.roomId());
        requireText(command.target());
        requireText(command.requestId());
        if (command.roomId().equals(command.target()) || command.requestId().length() > 128)
            throw new ChatException(INVALID);
        // 반대 방향 전달도 동일한 순서로 잠가 두 방의 참여 상태를 커밋까지 유지한다.
        boolean first = command.roomId().compareTo(command.target()) < 0;
        Room left = memberRoom(actor, first ? command.roomId() : command.target(), true);
        Room right = memberRoom(actor, first ? command.target() : command.roomId(), true);
        Room destination = first ? right : left;
        Message origin = source(actor, command.roomId(), command.messageId());
        boolean file = "FILE".equals(origin.content().type());
        if (file
                ? !actor.user().equals(origin.sender())
                : !"TEXT".equals(origin.content().type())) {
            throw new ChatException(DENIED);
        }
        Optional<Message> previous = chatRepository.findRequest(actor, command.target(), command.requestId());
        if (previous.isPresent()) {
            Message saved = previous.get();
            if (!chatRepository.sameReference(actor, saved.messageId(), null, origin.messageId())) {
                throw new ChatException(REQUEST_CONFLICT);
            }
            return saved;
        }
        Message saved = chatRepository.append(
                actor, destination, new Send(command.target(), command.requestId(), origin.content()));
        chatRepository.linkForward(actor, saved.messageId(), origin.messageId());
        if (file) chatRepository.store(actor, saved.messageId(), chatRepository.attachment(actor, origin.messageId()));
        afterCommit(actor, saved);
        return saved;
    }

    @Override
    @Transactional
    public Message send(Send send) {
        Actor actor = current();
        if (send == null
                || send.content() == null
                || "DELETED".equals(send.content().type())
                || "FILE".equals(send.content().type())) throw new ChatException(INVALID);
        requireText(send.requestId());
        Room room = memberRoom(actor, send.roomId(), true);
        List<String> tags = send.mentions() == null ? List.of() : eligible(actor, send.mentions(), 0);
        if (!tags.isEmpty() && (!"TEXT".equals(send.content().type()) || tags.size() > 50))
            throw new ChatException(INVALID);
        if (send.replyTo() != null) {
            if (!"TEXT".equals(send.content().type())) throw new ChatException(INVALID);
            if ("DELETED"
                    .equals(source(actor, send.roomId(), send.replyTo())
                            .content()
                            .type())) throw new ChatException(DENIED);
        }
        Optional<Message> prior = chatRepository.findRequest(actor, room.roomId(), send.requestId());
        if (prior.isPresent()) {
            Message original = prior.get();
            if (!original.content().equals(send.content())
                    || !new java.util.HashSet<>(tags)
                            .equals(new java.util.HashSet<>(chatRepository.tagged(actor, original.messageId())))
                    || !chatRepository.sameReference(actor, original.messageId(), send.replyTo(), null))
                throw new ChatException(REQUEST_CONFLICT);
            return original;
        }
        Content content = send.content();
        if ("TEXT".equals(content.type())) {
            if (content.version() != 1) throw new ChatException(INVALID);
        } else {
            handler(content).validate(content);
        }
        Message saved = chatRepository.append(actor, room, send);
        if (!tags.isEmpty()) chatRepository.tag(actor, saved, tags);
        afterCommit(actor, saved);
        return saved;
    }

    @Override
    public History history(String roomId, Long before, int limit) {
        Actor actor = current();
        if (limit <= 0 || (before != null && before <= 0)) throw new ChatException(INVALID);
        Room room = memberRoom(actor, roomId, false);
        return new History(room, chatRepository.history(actor, room, before, limit));
    }

    @Override
    public Changes changes(String roomId, long after, Long through, int limit) {
        Actor actor = current();
        Room room = memberRoom(actor, roomId, false);
        long upper = through == null ? room.changeSeq() : through;
        if (limit <= 0 || after < 0 || upper < after || upper > room.changeSeq()) throw new ChatException(INVALID);
        return new Changes(upper, chatRepository.changes(actor, roomId, after, upper, limit));
    }

    @Override
    @Transactional
    public Answer respond(Respond respond) {
        Actor actor = current();
        if (respond == null) throw new ChatException(INVALID);
        requireText(respond.messageId());
        requireText(respond.value());
        Room room = memberRoom(actor, respond.roomId(), true);
        Entry entry = chatRepository
                .entry(actor, room.roomId(), respond.messageId())
                .orElseThrow(() -> new ChatException(DENIED));
        handler(entry.message().content()).validateAnswer(actor, entry.message(), respond.value());
        Answer original = entry.answer();
        if (original != null) {
            if (!original.responder().equals(actor.user())) throw new ChatException(DENIED);
            if (!original.value().equals(respond.value())) throw new ChatException(ANSWER_CONFLICT);
            return original;
        }
        Answer saved = chatRepository.saveAnswer(actor, room, respond);
        afterCommit(actor, saved);
        return saved;
    }

    @Override
    public List<Conversation> rooms() {
        return chatRepository.rooms(current());
    }

    @Override
    public List<Receipt> receipts() {
        return chatRepository.receipts(current());
    }

    @Override
    @Transactional
    public long read(String roomId, long seq) {
        Actor actor = current();
        Room room = memberRoom(actor, roomId, true);
        if (seq < 1 || seq > room.messageSeq()) throw new ChatException(INVALID);
        return chatRepository.read(actor, roomId, seq);
    }

    private Actor current() {
        Actor actor = chatIdentity.current();
        if (actor == null) throw new ChatException(DENIED);
        return actor;
    }

    private Room memberRoom(Actor actor, String roomId, boolean forUpdate) {
        requireText(roomId);
        return chatRepository.memberRoom(actor, roomId, forUpdate).orElseThrow(() -> new ChatException(DENIED));
    }

    private ChatCardHandler handler(Content content) {
        if ("TEXT".equals(content.type())) throw new ChatException(UNSUPPORTED_CARD);
        List<ChatCardHandler> matches = chatCardHandlers.stream()
                .filter(handler -> handler.supports(content.type(), content.version()))
                .toList();
        if (matches.size() != 1) throw new ChatException(UNSUPPORTED_CARD);
        return matches.getFirst();
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) throw new ChatException(INVALID);
    }

    private void afterCommit(Actor actor, Change change) {
        Changed signal = new Changed(actor.company(), change.roomId(), change.changeSeq());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                // 커밋된 쓰기는 알림 실패로 취소할 수 없다. 구독자는 변경 순번으로 복구한다.
                try {
                    chatNotifier.notifyChange(signal);
                } catch (RuntimeException failure) {
                    System.getLogger(DefaultChatService.class.getName())
                            .log(System.Logger.Level.WARNING, "채팅 변경 알림 전달 실패", failure);
                }
            }
        });
    }

    @Override
    @Transactional
    public Message revise(Revise command) {
        Actor actor = current();
        requireText(command.requestId());
        if (command.requestId().length() > 128 || command.expected() < 1) throw new ChatException(INVALID);
        if ("EDIT".equals(command.action())) requireText(command.body());
        else if (!"DELETE".equals(command.action()) || command.body() != null) throw new ChatException(INVALID);
        memberRoom(actor, command.roomId(), true);
        Message m = source(actor, command.roomId(), command.messageId());
        if (!actor.user().equals(m.sender())) throw new ChatException(DENIED);
        Message saved = chatRepository.revise(actor, command);
        if (saved.changeSeq() != m.changeSeq()) afterCommit(actor, saved);
        return saved;
    }

    @Override
    @Transactional
    public List<Revision> revisions(String roomId, String messageId) {
        Actor actor = current();
        memberRoom(actor, roomId, false);
        Message m = source(actor, roomId, messageId);
        if (!actor.user().equals(m.sender()) || !"TEXT".equals(m.content().type())) throw new ChatException(DENIED);
        List<Revision> rows = chatRepository.revisions(actor, messageId);
        chatRepository.audit(actor, "HISTORY", roomId + "/" + messageId, rows.size());
        return rows;
    }

    @Override
    public List<Mention> mentions() {
        return chatRepository.mentions(current());
    }

    @Override
    public Alerts alerts() {
        return chatRepository.alerts(current());
    }

    @Override
    @Transactional
    public Alerts configure(AlertSetting setting) {
        Actor actor = current();
        if (setting.roomId() != null) memberRoom(actor, setting.roomId(), true);
        requireText(setting.mode());
        if (!List.of("ALL", "OFF", "MENTIONS", "DEFAULT").contains(setting.mode())) throw new ChatException(INVALID);
        chatRepository.configure(actor, setting);
        return chatRepository.alerts(actor);
    }

    @Override
    @Transactional
    public RetentionResult retention(Retention command) {
        Actor actor = current();
        if (!actor.company().equals(command.company()) || !chatIdentity.retentionAdmin(actor))
            throw new ChatException(DENIED);
        requireText(command.action());
        if (!List.of("VIEW", "PREVIEW", "SAVE", "APPLY").contains(command.action())
                || command.days() < 0
                || command.days() > 36500
                || ("APPLY".equals(command.action())
                        && (command.limit() < 1 || command.limit() > 100 || command.cutoff() <= 0)))
            throw new ChatException(INVALID);
        return chatRepository.retention(actor, command);
    }

    private ChatWorkProvider provider(Content content) {
        if (handler(content) instanceof ChatWorkProvider work) return work;
        throw new ChatException(DENIED);
    }

    @Override
    @Transactional
    public Message createWork(Work cmd) {
        Actor actor = current();
        requireText(cmd.title());
        requireText(cmd.requestId());
        if (!("TASK".equals(cmd.type()) || "MEETING".equals(cmd.type()))
                || cmd.title().length() > 500
                || cmd.requestId().length() > 128
                || cmd.due() <= 0
                || cmd.due() > 253402300799999L
                || cmd.people() == null
                || cmd.people().isEmpty()
                || cmd.people().size() > 50
                || ("TASK".equals(cmd.type()) && cmd.people().size() != 1)) throw new ChatException(INVALID);
        Room room = memberRoom(actor, cmd.roomId(), true);
        ChatWorkProvider work = provider(new Content(cmd.type(), 1, "create"));
        for (String person : cmd.people()) {
            requireText(person);
            if (person.contains("\n") || (!actor.user().equals(person) && !chatIdentity.canChatWith(actor, person)))
                throw new ChatException(DENIED);
            memberRoom(new Actor(actor.company(), person), room.roomId(), false);
        }
        Optional<Message> prior = chatRepository.findRequest(actor, room.roomId(), cmd.requestId());
        if (prior.isPresent()) {
            Message saved = prior.get();
            if (!saved.content().type().equals(cmd.type())
                    || !work.detail(actor, saved.content().body(), false)
                            .original()
                            .equals(cmd)) throw new ChatException(REQUEST_CONFLICT);
            return saved;
        }
        String reference = work.create(actor, cmd);
        Message saved = chatRepository.append(
                actor, room, new Send(room.roomId(), cmd.requestId(), new Content(cmd.type(), 1, reference)));
        afterCommit(actor, saved);
        return saved;
    }

    @Override
    @Transactional
    public WorkDetail work(String roomId, String messageId, boolean finish) {
        Actor actor = current();
        memberRoom(actor, roomId, finish);
        Content content = source(actor, roomId, messageId).content();
        return provider(content).detail(actor, content.body(), finish);
    }
}
