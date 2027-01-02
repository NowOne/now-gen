package com.nowone.chat.persistence;

import com.nowone.chat.cmm.Chat.*;
import java.util.List;
import java.util.Optional;

/** 모든 접근은 인증 회사 스키마와 지정한 방에 한정한다. 쓰기는 호출자 트랜잭션에 참여한다. */
public interface ChatRepository {
    List<Message> search(Actor actor, String term, String roomId, String cursorRoom, Long before);

    void store(Actor actor, String messageId, Attachment file);

    Attachment attachment(Actor actor, String messageId);

    Room createGroup(Actor actor, String requestId, List<String> users);

    Room invite(Actor actor, String roomId, List<String> users);

    Room leave(Actor actor, String roomId);

    long joinedAt(Actor actor, String roomId);

    /** 모든 활성 참여 방의 읽은 위치를 사용자별로 조회한다. */
    List<Receipt> receipts(Actor actor);
    /** 방 잠금 안에서 활성 참여자의 마지막 읽은 위치를 전진시킨다. */
    long read(Actor actor, String roomId, long seq);

    /** 해당 직원이 참여 중인 방의 현재 참여자들을 묶어 반환한다. */
    List<Conversation> rooms(Actor actor);
    /** 정규화한 두 직원의 방과 참여자를 원자적으로 확보하고 동시 개설에도 같은 방을 반환한다. */
    Room openDirect(Actor actor, String peer);
    /** 유효한 참여자의 방만 반환한다. 쓰기 시 방을 잠근 뒤 참여 자격과 순번을 읽는다. */
    Optional<Room> memberRoom(Actor actor, String roomId, boolean forUpdate);
    /** 방과 발신자가 일치하는 요청 원본만 찾는다. */
    Optional<Message> findRequest(Actor actor, String roomId, String requestId);
    /** 잠근 방의 메시지·변경 순번을 각각 하나 올려 메시지와 함께 저장한다. */
    Message append(Actor actor, Room room, Send send);
    /** 지정한 방에 속한 원문과 현재 응답을 함께 읽는다. */
    Optional<Entry> entry(Actor actor, String roomId, String messageId);
    /** 잠근 방의 변경 순번만 하나 올려 최초 응답과 함께 저장한다. */
    Answer saveAnswer(Actor actor, Room room, Respond respond);
    /** snapshot 이내에서 before 미만의 최신 limit건과 응답을 메시지 순번 오름차순으로 반환한다. */
    List<Entry> history(Actor actor, Room snapshot, Long before, int limit);
    /** (after, through] 안의 생성과 응답을 변경 순번 오름차순으로 최대 limit건 반환한다. */
    List<Change> changes(Actor actor, String roomId, long after, long through, int limit);
}
