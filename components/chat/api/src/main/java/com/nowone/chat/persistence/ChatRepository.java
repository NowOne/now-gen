package com.nowone.chat.persistence;

import com.nowone.chat.cmm.Chat.*;
import java.util.List;
import java.util.Optional;

/** 모든 접근은 인증 회사 스키마와 지정한 방에 한정한다. 쓰기는 호출자 트랜잭션에 참여한다. */
public interface ChatRepository {
    /** 참여 이전 인용 원문과 다른 방의 정보는 제외하고 반응 수를 일괄 조회한다. */
    List<Interaction> interactions(Actor actor, String roomId, List<String> messageIds);

    /** 잠근 방의 열람 가능한 메시지에 본인의 반응을 한 번만 기록하거나 제거한다. */
    void react(Actor actor, Reaction command);

    /** 같은 요청 번호가 서로 다른 인용이나 전달에 재사용되는지 확인한다. */
    boolean sameReference(Actor actor, String messageId, String replyTo, String forwardedFrom);

    /** 방금 저장한 전달 메시지의 원본 키를 서버에서만 보관한다. */
    void linkForward(Actor actor, String messageId, String sourceId);

    /** 마지막 가입·읽음 이후 수신한 원문의 방별 최대 순번이다. */
    java.util.Map<String, Long> incoming(Actor actor);

    /** 가입 후 원문에서 방과 순번의 복합 커서를 제외하고 다음 20건을 반환한다. */
    List<Message> search(Actor actor, String term, String roomId, String cursorRoom, Long before);

    /** 새 메시지와 같은 트랜잭션에서 원본 한 개를 고정한다. */
    void store(Actor actor, String messageId, Attachment file);

    /** 호출자가 원문 접근을 허가한 메시지의 첨부만 읽는다. */
    Attachment attachment(Actor actor, String messageId);

    /** 개설 요청을 재시도하면 같은 그룹을 반환한다. */
    Room createGroup(Actor actor, String requestId, List<String> users);

    /** 잠근 그룹에 비활성 참여자를 추가하고 새 열람 시작점을 정한다. */
    Room invite(Actor actor, String roomId, List<String> users);

    /** 잠근 그룹에서 본인의 참여를 종료한다. */
    Room leave(Actor actor, String roomId);

    /** 유효한 마지막 가입 시점을 반환하며 구독 취소 여부 확인에 사용한다. */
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

    /** 방 잠금 안에서 재시도와 버전을 검사한 후 원문과 변경 이력을 함께 보관한다. */
    Message revise(Actor actor, Revise command);
    /** 권한을 확인한 원문의 이전 본문과 버전 목록이다. */
    List<Revision> revisions(Actor actor, String messageId);

    /** 본인이 받은 최근 멘션의 위치만 반환한다. */
    List<Mention> mentions(Actor actor);
    /** 저장된 실제 수신자 목록을 읽는다. */
    List<String> tagged(Actor actor, String messageId);
    /** 방 잠금 상태에서 참여자를 확인하고 중복 없이 저장한다. */
    void tag(Actor actor, Message message, List<String> users);
    /** 개인과 대화별 알림 정책 및 미확인 알림을 조회한다. */
    Alerts alerts(Actor actor);
    /** 개인 또는 방 알림 방식을 변경한다. */
    void configure(Actor actor, AlertSetting setting);

    /** 보존 정책 버전과 만료 기준을 잠금 안에서 확인한다. */
    RetentionResult retention(Actor actor, Retention command);
    /** 본문 없이 성공한 작업의 범위와 건수를 기록한다. */
    void audit(Actor actor, String action, String scope, int count);

    /** 독립형 일정과 업무의 원본을 저장한다. */
    String createWork(Actor actor, Work command);
    /** 원본 작성자와 참여자의 열람·완료 권한을 검사한다. */
    WorkDetail work(Actor actor, String reference, boolean finish);
}
