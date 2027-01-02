package com.nowone.chat.persistence.jpa;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.ChatException;
import jakarta.persistence.*;
import java.util.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.hibernate.Session;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

final class JpaChatRepository implements ChatRepository {
    // 새 방은 아직 잠글 행이 없다. 단일 서버에서 같은 쌍의 조회부터 커밋까지 직렬화한다.
    private final ReentrantLock[] openings =
            Stream.generate(ReentrantLock::new).limit(128).toArray(ReentrantLock[]::new);
    private final EntityManager entityManager;
    private static final String ACTIVE = " m.joinedAt<=:now and (m.leftAt is null or m.leftAt>:now) ";

    JpaChatRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    private void checkCompany(Actor actor) {
        if (!actor.company().equals(entityManager.unwrap(Session.class).getTenantIdentifier()))
            throw new ChatException(ChatException.Code.DENIED);
    }

    @Override
    public List<Conversation> rooms(Actor actor) {
        checkCompany(actor);
        List<Object[]> rows = entityManager
                .createQuery(
                        "select p.room.oid,p.userOid from ChatMemberEntity m join ChatMemberEntity p on p.room=m.room where m.userOid=:user and "
                                + ACTIVE
                                + " and p.joinedAt<=:now and (p.leftAt is null or p.leftAt>:now) order by p.room.oid,p.userOid",
                        Object[].class)
                .setParameter("user", actor.user())
                .setParameter("now", System.currentTimeMillis())
                .getResultList();
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        for (Object[] row : rows)
            grouped.computeIfAbsent((String) row[0], k -> new ArrayList<>()).add((String) row[1]);
        return grouped.entrySet().stream()
                .map(e -> new Conversation(e.getKey(), List.copyOf(e.getValue())))
                .toList();
    }

    @Override
    public Room openDirect(Actor actor, String peer) {
        checkCompany(actor);
        boolean first = actor.user().compareTo(peer) < 0;
        String a = first ? actor.user() : peer, b = first ? peer : actor.user();
        lockOpening(actor.company(), a, b);
        Optional<ChatRoomEntity> found = entityManager
                .createQuery(
                        "from ChatRoomEntity r where r.roomType='DIRECT' and r.directFirst=:a and r.directSecond=:b",
                        ChatRoomEntity.class)
                .setParameter("a", a)
                .setParameter("b", b)
                .getResultList()
                .stream()
                .findFirst();
        if (found.isPresent()) {
            String id = found.get().oid;
            if (!active(id, peer) || !active(id, actor.user())) throw new ChatException(ChatException.Code.DENIED);
            return snapshot(found.get());
        }
        ChatRoomEntity room = new ChatRoomEntity();
        room.oid = id();
        room.roomType = "DIRECT";
        room.directFirst = a;
        room.directSecond = b;
        entityManager.persist(room);
        for (String user : List.of(a, b)) {
            ChatMemberEntity member = new ChatMemberEntity();
            member.oid = id();
            member.room = room;
            member.userOid = user;
            member.joinedAt = System.currentTimeMillis();
            entityManager.persist(member);
        }
        return snapshot(room);
    }

    private void lockOpening(Object... keys) {
        ReentrantLock opening = openings[Math.floorMod(Arrays.hashCode(keys), openings.length)];
        opening.lock();
        try {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    opening.unlock();
                }
            });
        } catch (RuntimeException failure) {
            opening.unlock();
            throw failure;
        }
    }

    @Override
    public Room createGroup(Actor actor, String requestId, List<String> users) {
        checkCompany(actor);
        String key = actor.user().length() + ":" + actor.user() + requestId;
        String oid = UUID.nameUUIDFromBytes(key.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                .toString();
        lockOpening(actor.company(), oid);
        ChatRoomEntity room = entityManager.find(ChatRoomEntity.class, oid);
        if (room != null) {
            if (!"GROUP".equals(room.roomType) || !active(oid, actor.user()))
                throw new ChatException(ChatException.Code.DENIED);
            return snapshot(room);
        }
        room = new ChatRoomEntity();
        room.oid = oid;
        room.roomType = "GROUP";
        entityManager.persist(room);
        join(room, actor.user());
        for (String user : users) join(room, user);
        return snapshot(room);
    }

    private void join(ChatRoomEntity room, String user) {
        ChatMemberEntity member = entityManager
                .createQuery("from ChatMemberEntity m where m.room=:room and m.userOid=:user", ChatMemberEntity.class)
                .setParameter("room", room)
                .setParameter("user", user)
                .getResultList()
                .stream()
                .findFirst()
                .orElse(null);
        long now = System.currentTimeMillis();
        if (member == null) {
            member = new ChatMemberEntity();
            member.oid = id();
            member.room = room;
            member.userOid = user;
        } else if (member.leftAt == null || member.leftAt > now) return;
        member.joinedAt = now;
        member.leftAt = null;
        member.readSeq = room.messageSeq;
        member.visibleAfter = room.messageSeq;
        member.joinedChange = room.changeSeq;
        entityManager.persist(member);
    }

    private ChatRoomEntity group(Actor actor, String roomId) {
        checkCompany(actor);
        ChatRoomEntity room = entityManager.find(ChatRoomEntity.class, roomId);
        if (room == null || !"GROUP".equals(room.roomType)) throw new ChatException(ChatException.Code.DENIED);
        return room;
    }

    @Override
    public Room invite(Actor actor, String roomId, List<String> users) {
        ChatRoomEntity room = group(actor, roomId);
        for (String user : users) join(room, user);
        return snapshot(room);
    }

    @Override
    public Room leave(Actor actor, String roomId) {
        ChatRoomEntity room = group(actor, roomId);
        membership(actor, roomId).leftAt = System.currentTimeMillis();
        return snapshot(room);
    }

    @Override
    public long joinedAt(Actor actor, String roomId) {
        return membership(actor, roomId).joinedAt;
    }

    private ChatMemberEntity membership(Actor actor, String roomId) {
        checkCompany(actor);
        return entityManager
                .createQuery(
                        "from ChatMemberEntity m where m.room.oid=:room and m.userOid=:user and " + ACTIVE,
                        ChatMemberEntity.class)
                .setParameter("room", roomId)
                .setParameter("user", actor.user())
                .setParameter("now", System.currentTimeMillis())
                .getResultList()
                .stream()
                .findFirst()
                .orElseThrow(() -> new ChatException(ChatException.Code.DENIED));
    }

    private boolean active(String roomId, String user) {
        return !entityManager
                .createQuery(
                        "select m.oid from ChatMemberEntity m where m.room.oid=:room and m.userOid=:user and " + ACTIVE,
                        String.class)
                .setParameter("room", roomId)
                .setParameter("user", user)
                .setParameter("now", System.currentTimeMillis())
                .getResultList()
                .isEmpty();
    }

    @Override
    public Optional<Room> memberRoom(Actor actor, String roomId, boolean forUpdate) {
        checkCompany(actor);
        ChatRoomEntity room = entityManager.find(
                ChatRoomEntity.class, roomId, forUpdate ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE);
        return room != null && active(roomId, actor.user()) ? Optional.of(snapshot(room)) : Optional.empty();
    }

    @Override
    public Optional<Message> findRequest(Actor actor, String roomId, String requestId) {
        checkCompany(actor);
        return entityManager
                .createQuery(
                        "from ChatMessageEntity m where m.room.oid=:room and m.senderOid=:user and m.requestId=:request",
                        ChatMessageEntity.class)
                .setParameter("room", roomId)
                .setParameter("user", actor.user())
                .setParameter("request", requestId)
                .getResultList()
                .stream()
                .map(m -> {
                    if (m.messageSeq <= membership(actor, roomId).visibleAfter)
                        throw new ChatException(ChatException.Code.DENIED);
                    return message(m);
                })
                .findFirst();
    }

    @Override
    public Message append(Actor actor, Room room, Send send) {
        checkCompany(actor);
        ChatRoomEntity locked = entityManager.find(ChatRoomEntity.class, room.roomId());
        ChatMessageEntity m = new ChatMessageEntity();
        m.room = locked;
        m.oid = id();
        m.senderOid = actor.user();
        m.requestId = send.requestId();
        m.messageSeq = ++locked.messageSeq;
        m.changeSeq = ++locked.changeSeq;
        m.contentType = send.content().type();
        m.contentVersion = send.content().version();
        m.body = send.content().body();
        m.sentAt = System.currentTimeMillis();
        m.replyTo = send.replyTo();
        entityManager.persist(m);
        return message(m);
    }

    @Override
    public Optional<Entry> entry(Actor actor, String roomId, String messageId) {
        checkCompany(actor);
        List<ChatMessageEntity> rows = entityManager
                .createQuery(
                        "from ChatMessageEntity m where m.oid=:id and m.room.oid=:room and m.messageSeq>:floor",
                        ChatMessageEntity.class)
                .setParameter("floor", membership(actor, roomId).visibleAfter)
                .setParameter("id", messageId)
                .setParameter("room", roomId)
                .getResultList();
        return entries(roomId, rows).stream().findFirst();
    }

    @Override
    public Answer saveAnswer(Actor actor, Room room, Respond respond) {
        checkCompany(actor);
        ChatRoomEntity locked = entityManager.find(ChatRoomEntity.class, room.roomId());
        ChatResponseEntity a = new ChatResponseEntity();
        a.oid = id();
        a.message = entityManager.find(ChatMessageEntity.class, respond.messageId());
        a.responderOid = actor.user();
        a.responseValue = respond.value();
        a.changeSeq = ++locked.changeSeq;
        entityManager.persist(a);
        return answer(a);
    }

    @Override
    public List<Entry> history(Actor actor, Room room, Long before, int limit) {
        checkCompany(actor);
        long end = before == null ? room.messageSeq() : Math.min(room.messageSeq(), before - 1);
        List<ChatMessageEntity> rows = entityManager
                .createQuery(
                        "from ChatMessageEntity m where m.room.oid=:room and m.messageSeq between :start and :end order by m.messageSeq desc",
                        ChatMessageEntity.class)
                .setParameter("room", room.roomId())
                // 순번은 원문과 같은 트랜잭션에서 증가하며 1차 기록은 삭제되지 않는다.
                .setParameter("start", Math.max(membership(actor, room.roomId()).visibleAfter + 1, end - limit + 1))
                .setParameter("end", end)
                .setMaxResults(limit)
                .getResultList();
        return entries(room.roomId(), rows.reversed());
    }

    private List<Entry> entries(String roomId, List<ChatMessageEntity> rows) {
        if (rows.isEmpty()) return List.of();
        Map<String, Answer> answers = entityManager
                .createQuery(
                        "from ChatResponseEntity a join fetch a.message m where m.room.oid=:room and m.oid in :ids",
                        ChatResponseEntity.class)
                .setParameter("room", roomId)
                .setParameter("ids", rows.stream().map(m -> m.oid).toList())
                .getResultList()
                .stream()
                .map(this::answer)
                .collect(Collectors.toMap(Answer::messageId, a -> a));
        return rows.stream().map(m -> new Entry(message(m), answers.get(m.oid))).toList();
    }

    @Override
    public List<Change> changes(Actor actor, String roomId, long after, long through, int limit) {
        checkCompany(actor);
        ChatMemberEntity member = membership(actor, roomId);
        if (after < member.joinedChange) throw new ChatException(ChatException.Code.DENIED);
        List<Change> changes = new ArrayList<>();
        entityManager
                .createQuery(
                        "from ChatMessageEntity m where m.room.oid=:room and m.changeSeq>:after and m.changeSeq<=:upper order by m.changeSeq",
                        ChatMessageEntity.class)
                .setParameter("room", roomId)
                .setParameter("after", after)
                .setParameter("upper", through)
                .setMaxResults(limit)
                .getResultList()
                .forEach(m -> changes.add(
                        m.messageSeq <= member.visibleAfter ? new Skipped(roomId, "", m.changeSeq, true) : message(m)));
        // 교체된 순번도 복구 구간을 채우되 과거 본문과 식별자는 내보내지 않는다.
        entityManager
                .createQuery(
                        "select r.previous from ChatRevisionEntity r where r.roomOid=:room and r.previous>:after and r.previous<=:upper order by r.previous",
                        Long.class)
                .setParameter("room", roomId)
                .setParameter("after", after)
                .setParameter("upper", through)
                .setMaxResults(limit)
                .getResultList()
                .forEach(seq -> changes.add(new Skipped(roomId, "", seq, true)));
        entityManager
                .createQuery(
                        "from ChatResponseEntity a join fetch a.message m where m.room.oid=:room and a.changeSeq>:after and a.changeSeq<=:upper order by a.changeSeq",
                        ChatResponseEntity.class)
                .setParameter("room", roomId)
                .setParameter("after", after)
                .setParameter("upper", through)
                .setMaxResults(limit)
                .getResultList()
                .forEach(a -> changes.add(
                        a.message.messageSeq <= member.visibleAfter
                                ? new Skipped(roomId, "", a.changeSeq, true)
                                : answer(a)));
        return changes.stream()
                .sorted(Comparator.comparingLong(Change::changeSeq))
                .limit(limit)
                .toList();
    }

    @Override
    public List<Receipt> receipts(Actor actor) {
        checkCompany(actor);
        return entityManager
                .createQuery("""
                select m.room.oid, m.readSeq,
                  (select count(x) from ChatMessageEntity x where x.room=m.room
                   and x.messageSeq>m.readSeq and x.senderOid<>m.userOid),
                  (select coalesce(max(p.readSeq),0L) from ChatMemberEntity p where p.room=m.room
                   and p.userOid<>m.userOid and p.room.roomType='DIRECT' and p.joinedAt<=:now
                   and (p.leftAt is null or p.leftAt>:now)),m.room.roomType,m.visibleAfter,m.joinedAt
                from ChatMemberEntity m where m.userOid=:user and
                """ + ACTIVE + " order by m.room.oid", Object[].class)
                .setParameter("user", actor.user())
                .setParameter("now", System.currentTimeMillis())
                .getResultList()
                .stream()
                .map(row -> new Receipt(
                        (String) row[0],
                        (Long) row[1],
                        (Long) row[2],
                        (Long) row[3],
                        (String) row[4],
                        (Long) row[5],
                        (Long) row[6]))
                .toList();
    }

    @Override
    public long read(Actor actor, String roomId, long seq) {
        checkCompany(actor);
        ChatMemberEntity member = membership(actor, roomId);
        if (seq <= member.visibleAfter) throw new ChatException(ChatException.Code.DENIED);
        member.readSeq = Math.max(seq, member.readSeq);
        return member.readSeq;
    }

    @Override
    public Map<String, Long> incoming(Actor actor) {
        checkCompany(actor);
        var rows = entityManager
                .createQuery("""
        select m.room.oid,max(x.messageSeq) from ChatMemberEntity m
        join ChatMessageEntity x on x.room=m.room
        left join ChatPreferenceEntity p on p.userOid=m.userOid and p.scope=m.room.oid
        left join ChatPreferenceEntity d on d.userOid=m.userOid and d.scope='*'
        where x.contentType<>'DELETED' and (coalesce(p.mode,d.mode,'ALL')='ALL' or
        (coalesce(p.mode,d.mode,'ALL')='MENTIONS' and exists(select 1 from ChatMentionEntity t where t.message=x and t.userOid=m.userOid)))
        and m.userOid=:user and x.senderOid<>m.userOid and x.messageSeq>m.readSeq
        and x.messageSeq>m.visibleAfter and
        """ + ACTIVE + " group by m.room.oid", Object[].class)
                .setParameter("user", actor.user())
                .setParameter("now", System.currentTimeMillis())
                .getResultList();
        Map<String, Long> result = new HashMap<>();
        for (Object[] row : rows) result.put((String) row[0], (Long) row[1]);
        return result;
    }

    @Override
    public List<Message> search(Actor actor, String term, String roomId, String cursorRoom, Long before) {
        checkCompany(actor);
        String query = """
            select x from ChatMemberEntity m join ChatMessageEntity x on x.room=m.room join fetch x.room
            where m.userOid=:user and x.messageSeq>m.visibleAfter
            and x.contentType in ('TEXT','YES_NO') and locate(:term,cast(x.body as String))>0 and
            """ + ACTIVE;
        if (roomId != null) query += " and x.room.oid=:room";
        if (cursorRoom != null) query += " and (x.room.oid<:cursor or (x.room.oid=:cursor and x.messageSeq<:before))";
        var rows = entityManager
                .createQuery(query + " order by x.room.oid desc,x.messageSeq desc", ChatMessageEntity.class)
                .setParameter("user", actor.user())
                .setParameter("now", System.currentTimeMillis())
                .setParameter("term", term);
        if (roomId != null) rows.setParameter("room", roomId);
        if (cursorRoom != null) rows.setParameter("cursor", cursorRoom).setParameter("before", before);
        return rows.setMaxResults(20).getResultList().stream()
                .map(this::message)
                .toList();
    }

    @Override
    public boolean sameReference(Actor actor, String messageId, String replyTo, String forwardedFrom) {
        checkCompany(actor);
        ChatMessageEntity row = entityManager.find(ChatMessageEntity.class, messageId);
        return Objects.equals(row.replyTo, replyTo) && Objects.equals(row.forwardedFrom, forwardedFrom);
    }

    @Override
    public void linkForward(Actor actor, String messageId, String sourceId) {
        checkCompany(actor);
        entityManager.find(ChatMessageEntity.class, messageId).forwardedFrom = sourceId;
    }

    @Override
    public void react(Actor actor, Reaction command) {
        checkCompany(actor);
        List<ChatReactionEntity> existing = entityManager
                .createQuery(
                        "from ChatReactionEntity r where r.message.oid=:id and r.userOid=:user",
                        ChatReactionEntity.class)
                .setParameter("id", command.messageId())
                .setParameter("user", actor.user())
                .getResultList();
        if (command.active() && existing.isEmpty()) {
            ChatReactionEntity reaction = new ChatReactionEntity();
            reaction.oid = id();
            reaction.message = entityManager.getReference(ChatMessageEntity.class, command.messageId());
            reaction.userOid = actor.user();
            entityManager.persist(reaction);
        } else if (!command.active()) {
            existing.forEach(entityManager::remove);
        }
    }

    @Override
    public List<Interaction> interactions(Actor actor, String roomId, List<String> messageIds) {
        checkCompany(actor);
        long floor = membership(actor, roomId).visibleAfter;
        List<Object[]> totals = entityManager
                .createQuery("""
                select m.oid, m.forwardedFrom, m.replyTo, count(u.oid), sum(case when u.userOid=:user then 1 else 0 end)
                from ChatMessageEntity m left join ChatReactionEntity u on u.message=m
                where m.room.oid=:room and m.messageSeq>:floor and m.oid in :ids
                group by m.oid, m.forwardedFrom, m.replyTo
                """, Object[].class)
                .setParameter("user", actor.user())
                .setParameter("room", roomId)
                .setParameter("floor", floor)
                .setParameter("ids", messageIds)
                .getResultList();
        Set<String> ids = totals.stream()
                .map(row -> (String) row[2])
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, Quote> quotes = new HashMap<>();
        if (!ids.isEmpty()) {
            List<ChatMessageEntity> originals = entityManager
                    .createQuery(
                            "from ChatMessageEntity m where m.room.oid=:room and m.messageSeq>:floor and m.oid in :ids",
                            ChatMessageEntity.class)
                    .setParameter("room", roomId)
                    .setParameter("floor", floor)
                    .setParameter("ids", ids)
                    .getResultList();
            for (ChatMessageEntity original : originals) {
                if ("DELETED".equals(original.contentType)) continue;
                String summary = switch (original.contentType) {
                    case "TEXT" ->
                        original.body.substring(
                                0,
                                original.body.offsetByCodePoints(
                                        0, Math.min(80, original.body.codePointCount(0, original.body.length()))));
                    case "FILE" -> "첨부 파일";
                    default -> "업무 카드";
                };
                quotes.put(original.oid, new Quote(original.oid, original.messageSeq, original.senderOid, summary));
            }
        }
        return totals.stream()
                .map(row -> new Interaction(
                        (String) row[0], (Long) row[3], (Long) row[4] > 0, row[1] != null, quotes.get(row[2])))
                .toList();
    }

    @Override
    public void store(Actor actor, String messageId, Attachment file) {
        checkCompany(actor);
        ChatAttachmentEntity item = new ChatAttachmentEntity();
        item.message = entityManager.getReference(ChatMessageEntity.class, messageId);
        item.fileName = file.name();
        item.mediaType = file.mediaType();
        item.payload = file.data();
        entityManager.persist(item);
    }

    @Override
    public Attachment attachment(Actor actor, String messageId) {
        checkCompany(actor);
        ChatAttachmentEntity item = entityManager.find(ChatAttachmentEntity.class, messageId);
        if (item == null) throw new ChatException(ChatException.Code.DENIED);
        return new Attachment(item.fileName, item.mediaType, item.payload);
    }

    private String id() {
        return UUID.randomUUID().toString();
    }

    private Room snapshot(ChatRoomEntity r) {
        return new Room(r.oid, r.messageSeq, r.changeSeq);
    }

    private Message message(ChatMessageEntity m) {
        return new Message(
                m.oid,
                m.room.oid,
                m.senderOid,
                m.requestId,
                m.messageSeq,
                m.changeSeq,
                new Content(m.contentType, m.contentVersion, m.body),
                m.sentAt);
    }

    private Answer answer(ChatResponseEntity a) {
        return new Answer(a.message.room.oid, a.message.oid, a.responderOid, a.responseValue, a.changeSeq);
    }

    @Override
    public List<Revision> revisions(Actor actor, String messageId) {
        checkCompany(actor);
        return entityManager
                .createQuery(
                        "from ChatRevisionEntity r where r.message.oid=:id order by r.previous",
                        ChatRevisionEntity.class)
                .setParameter("id", messageId)
                .getResultList()
                .stream()
                .map(r -> new Revision(r.actor, r.at, r.action, r.previous, r.version, r.body))
                .toList();
    }

    @Override
    public Message revise(Actor actor, Revise command) {
        checkCompany(actor);
        ChatMessageEntity m = entityManager.find(ChatMessageEntity.class, command.messageId());
        var old = entityManager
                .createQuery(
                        "from ChatRevisionEntity r where r.message=:message and r.requestId=:req",
                        ChatRevisionEntity.class)
                .setParameter("message", m)
                .setParameter("req", command.requestId())
                .getResultList();
        boolean delete = "DELETE".equals(command.action());
        if (!old.isEmpty()) {
            ChatRevisionEntity r = old.getFirst();
            if (r.previous != command.expected()
                    || !r.action.equals(command.action())
                    || (!delete
                            && !Objects.equals(
                                    command.body(),
                                    r.version == m.changeSeq
                                            ? m.body
                                            : entityManager
                                                    .createQuery(
                                                            "select v.body from ChatRevisionEntity v where v.message=:m and v.previous=:v",
                                                            String.class)
                                                    .setParameter("m", m)
                                                    .setParameter("v", r.version)
                                                    .getSingleResult())))
                throw new ChatException(ChatException.Code.REQUEST_CONFLICT);
            return message(m);
        }
        if (command.expected() != m.changeSeq) throw new ChatException(ChatException.Code.REQUEST_CONFLICT);
        if (!"TEXT".equals(m.contentType)) throw new ChatException(ChatException.Code.DENIED);
        ChatRevisionEntity r = new ChatRevisionEntity();
        r.oid = id();
        r.message = m;
        r.roomOid = m.room.oid;
        r.actor = actor.user();
        r.at = System.currentTimeMillis();
        r.previous = m.changeSeq;
        r.version = ++m.room.changeSeq;
        r.body = m.body;
        r.action = command.action();
        r.requestId = command.requestId();
        entityManager.persist(r);
        m.changeSeq = r.version;
        m.contentVersion++;
        m.body = delete ? "삭제된 메시지" : command.body();
        if (delete) m.contentType = "DELETED";
        return message(m);
    }

    @Override
    public List<Mention> mentions(Actor actor) {
        checkCompany(actor);
        return entityManager
                .createQuery("""
            select x from ChatMentionEntity t join t.message x join fetch x.room
            join ChatMemberEntity m on m.room=x.room and m.userOid=t.userOid
            where t.userOid=:user and x.messageSeq>m.visibleAfter and x.contentType='TEXT' and
            """ + ACTIVE + " order by x.sentAt desc,x.oid desc", ChatMessageEntity.class)
                .setParameter("user", actor.user())
                .setParameter("now", System.currentTimeMillis())
                .setMaxResults(50)
                .getResultList()
                .stream()
                .map(x -> new Mention(x.room.oid, x.oid, x.messageSeq, x.senderOid))
                .toList();
    }

    @Override
    public List<String> tagged(Actor actor, String messageId) {
        checkCompany(actor);
        return entityManager
                .createQuery("select t.userOid from ChatMentionEntity t where t.message.oid=:id", String.class)
                .setParameter("id", messageId)
                .getResultList();
    }

    @Override
    public void tag(Actor actor, Message message, List<String> users) {
        checkCompany(actor);
        for (String user : users) {
            if (!active(message.roomId(), user)) throw new ChatException(ChatException.Code.DENIED);
            ChatMentionEntity t = new ChatMentionEntity();
            t.oid = id();
            t.userOid = user;
            t.message = entityManager.getReference(ChatMessageEntity.class, message.messageId());
            entityManager.persist(t);
        }
    }

    @Override
    public Alerts alerts(Actor actor) {
        checkCompany(actor);
        var modes = entityManager
                .createQuery("from ChatPreferenceEntity p where p.userOid=:user", ChatPreferenceEntity.class)
                .setParameter("user", actor.user())
                .getResultList()
                .stream()
                .collect(Collectors.toMap(p -> p.scope, p -> p.mode));
        return new Alerts(modes, incoming(actor));
    }

    @Override
    public void configure(Actor actor, AlertSetting setting) {
        checkCompany(actor);
        String scope = Objects.requireNonNullElse(setting.roomId(), "*");
        var rows = entityManager
                .createQuery(
                        "from ChatPreferenceEntity p where p.userOid=:user and p.scope=:scope",
                        ChatPreferenceEntity.class)
                .setParameter("user", actor.user())
                .setParameter("scope", scope)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if ("DEFAULT".equals(setting.mode())) {
            rows.forEach(entityManager::remove);
            return;
        }
        ChatPreferenceEntity p = rows.isEmpty() ? new ChatPreferenceEntity() : rows.getFirst();
        p.mode = setting.mode();
        if (rows.isEmpty()) {
            p.oid = id();
            p.scope = scope;
            p.userOid = actor.user();
            entityManager.persist(p);
        }
    }

    private static final String DUE = """
        m.sentAt<:cutoff and (m.contentType='TEXT' or (:files=true and m.contentType='FILE')
        or (m.contentType='DELETED' and exists (select 1 from ChatRevisionEntity v where v.message=m and v.body is not null)))
        """;

    private <T> TypedQuery<T> due(String select, String suffix, Class<T> type, long cutoff, boolean files) {
        return entityManager
                .createQuery(select + " from ChatMessageEntity m where " + DUE + suffix, type)
                .setParameter("cutoff", cutoff)
                .setParameter("files", files);
    }

    @Override
    public void audit(Actor actor, String action, String scope, int count) {
        checkCompany(actor);
        ChatAuditEntity a = new ChatAuditEntity();
        a.oid = id();
        a.company = actor.company();
        a.actor = actor.user();
        a.at = System.currentTimeMillis();
        a.action = action;
        a.scope = scope;
        a.total = count;
        entityManager.persist(a);
    }

    @Override
    public RetentionResult retention(Actor actor, Retention cmd) {
        checkCompany(actor);
        boolean view = "VIEW".equals(cmd.action()),
                save = "SAVE".equals(cmd.action()),
                apply = "APPLY".equals(cmd.action());
        ChatPolicyEntity row = entityManager.find(
                ChatPolicyEntity.class,
                "retention",
                save || apply ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE);
        String version = row == null ? "none" : row.stamp;
        if ((save || apply) && !version.equals(cmd.version()))
            throw new ChatException(ChatException.Code.REQUEST_CONFLICT);
        int days = view || apply ? (row == null ? 0 : row.days) : cmd.days();
        boolean files = view || apply ? row != null && row.files : cmd.files();
        if (apply && (days == 0 || cmd.days() != days || files != cmd.files()))
            throw new ChatException(ChatException.Code.DENIED);
        long boundary = Math.max(0, System.currentTimeMillis() - days * 86400000L);
        long cutoff = days == 0 ? 0 : cmd.cutoff() == 0 || view ? boundary : cmd.cutoff();
        if (cutoff < 0 || days > 0 && cutoff > boundary) throw new ChatException(ChatException.Code.INVALID);
        String scope = days + "d / " + (files ? "text+file" : "text") + " / " + cutoff;
        int processed = 0;
        if (save) {
            if (row == null) {
                row = new ChatPolicyEntity();
                row.oid = "retention";
            }
            row.days = days;
            row.files = files;
            row.stamp = id();
            if (!entityManager.contains(row)) entityManager.persist(row);
            version = row.stamp;
            audit(actor, "SAVE", scope, 1);
        }
        if (apply) {
            // 방 순서대로 잠근 뒤 현재 버전을 다시 읽는다. 중단 시 다음 호출은 아직 지우지 않은 원문부터 처리한다.
            List<Object[]> candidates = due(
                            "select m.room.oid,m.oid",
                            " order by m.room.oid,m.messageSeq",
                            Object[].class,
                            cutoff,
                            files)
                    .setMaxResults(cmd.limit())
                    .getResultList();
            for (Object[] pair : candidates) {
                ChatRoomEntity room = entityManager.find(ChatRoomEntity.class, pair[0], LockModeType.PESSIMISTIC_WRITE);
                var current = due("select m", " and m.oid=:id", ChatMessageEntity.class, cutoff, files)
                        .setParameter("id", pair[1])
                        .getResultList();
                if (current.isEmpty()) continue;
                expire(actor, room, current.getFirst());
                processed++;
            }
            audit(actor, "APPLY", scope, processed);
        }
        long messages = due("select count(m)", " and m.contentType<>'FILE'", Long.class, cutoff, files)
                .getSingleResult();
        long fileCount = due("select count(m)", " and m.contentType='FILE'", Long.class, cutoff, files)
                .getSingleResult();
        long history = entityManager
                .createQuery(
                        "select count(v) from ChatRevisionEntity v join v.message m where v.body is not null and m.sentAt<:cutoff",
                        Long.class)
                .setParameter("cutoff", cutoff)
                .getSingleResult();
        var log = entityManager
                .createQuery("from ChatAuditEntity a order by a.at desc,a.oid desc", ChatAuditEntity.class)
                .setMaxResults(50)
                .getResultList()
                .stream()
                .map(a -> new Audit(a.company, a.actor, a.at, a.action, a.scope, a.total))
                .toList();
        return new RetentionResult(version, days, files, cutoff, messages, fileCount, history, processed, log);
    }

    private void expire(Actor actor, ChatRoomEntity room, ChatMessageEntity m) {
        entityManager
                .createQuery("update ChatRevisionEntity v set v.body=null where v.message=:m")
                .setParameter("m", m)
                .executeUpdate();
        if ("DELETED".equals(m.contentType)) return;
        // 첨부는 메시지별 독립 사본이다. 공유된 원본 업무 파일은 이 테이블에 속하지 않는다.
        if ("FILE".equals(m.contentType)) {
            ChatAttachmentEntity file = entityManager.find(ChatAttachmentEntity.class, m.oid);
            if (file != null) entityManager.remove(file);
        }
        ChatRevisionEntity tombstone = new ChatRevisionEntity();
        tombstone.oid = id();
        tombstone.message = m;
        tombstone.roomOid = room.oid;
        tombstone.actor = actor.user();
        tombstone.at = System.currentTimeMillis();
        tombstone.previous = m.changeSeq;
        tombstone.version = ++room.changeSeq;
        tombstone.action = "EXPIRE";
        tombstone.requestId = id();
        entityManager.persist(tombstone);
        m.body = "삭제된 메시지";
        m.contentType = "DELETED";
        m.contentVersion++;
        m.changeSeq = tombstone.version;
    }

    @Override
    public String createWork(Actor actor, Work cmd) {
        checkCompany(actor);
        ChatWorkEntity w = new ChatWorkEntity();
        w.oid = id();
        w.roomOid = cmd.roomId();
        w.creator = actor.user();
        w.requestId = cmd.requestId();
        w.kind = cmd.type();
        w.title = cmd.title();
        w.people = String.join("\n", cmd.people());
        w.due = cmd.due();
        entityManager.persist(w);
        return w.oid;
    }

    @Override
    public WorkDetail work(Actor actor, String reference, boolean finish) {
        checkCompany(actor);
        ChatWorkEntity w = entityManager.find(
                ChatWorkEntity.class, reference, finish ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE);
        if (w == null) throw new ChatException(ChatException.Code.DENIED);
        List<String> people = List.of(w.people.split("\n"));
        boolean owner = actor.user().equals(w.creator);
        if (!owner && !people.contains(actor.user())) throw new ChatException(ChatException.Code.DENIED);
        boolean allowed = owner || "TASK".equals(w.kind);
        if (finish) {
            if (!allowed) throw new ChatException(ChatException.Code.DENIED);
            w.done = true;
        }
        return new WorkDetail(
                new Work(w.roomOid, w.requestId, w.kind, w.title, people, w.due), w.done, allowed && !w.done);
    }
}
