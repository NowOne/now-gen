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
                .forEach(m -> changes.add(message(m)));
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
        where m.userOid=:user and x.senderOid<>m.userOid and x.messageSeq>m.readSeq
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
}
