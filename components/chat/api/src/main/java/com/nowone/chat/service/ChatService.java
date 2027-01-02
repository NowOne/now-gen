package com.nowone.chat.service;

import com.nowone.chat.cmm.Chat.*;

public interface ChatService {
    /** 현재 참여 기간에 보이는 메시지의 반응과 열람 가능한 인용만 반환한다. */
    java.util.List<Interaction> interactions(String roomId, java.util.List<String> messageIds);

    /** 해당 메시지에 본인 반응을 지정한 상태로 맞춘다. */
    Interaction react(Reaction command);

    /** 두 방의 접근 자격을 검사하고 텍스트나 본인이 올린 고정 파일을 새 메시지로 복사한다. */
    Message forward(Forward command);

    /** 참여 방 원문에서 키워드를 찾는다. 다음 구간은 마지막 결과의 방과 순번으로 지정한다. */
    java.util.List<Message> search(String q, String roomId, String cursorRoom, Long before);

    /** 검사를 거친 파일을 메시지와 함께 한 번만 저장한다. */
    Message attach(String roomId, String requestId, Attachment file);

    /** 회사와 원문 열람 자격 확인 후 고정된 첨부를 반환한다. */
    Attachment download(String roomId, String messageId);

    /** 동일 회사의 다른 직원 두 명 이상을 초대하여 그룹을 개설한다. */
    Room group(String requestId, java.util.List<String> members);

    /** 참여 중인 그룹에 동료를 초대한다. 중복 초대는 기존 열람 범위를 유지한다. */
    Room invite(String roomId, java.util.List<String> members);

    /** 본인만 그룹에서 퇴장하며 해당 방의 기록과 알림 권한을 잃는다. */
    Room leave(String roomId);

    /** 사용자별 읽은 위치와 상대가 보낸 미확인 원문 수를 반환한다. */
    java.util.List<Receipt> receipts();
    /** 참여자의 현재 위치보다 앞선 메시지까지만 읽음 처리한다. */
    long read(String roomId, long seq);

    /** 현재 참여 중인 대화와 유효한 참여자만 반환한다. */
    java.util.List<Conversation> rooms();
    /** 대화 가능한 같은 회사 직원과 기존 1:1 방을 열거나 생성한다. */
    Room open(String peer);
    /** 같은 방·발신자·요청 ID의 재전송은 원본을 반환하고 내용이 다르면 충돌로 거절한다. */
    Message send(Send send);
    /** before는 제외할 메시지 순번이다. null이면 최신 구간을 반환한다. */
    History history(String roomId, Long before, int limit);
    /** after 초과 through 이하의 변경을 읽는다. 처음에는 through에 null을 전달한다. */
    Changes changes(String roomId, long after, Long through, int limit);
    /** 수신자의 최초 답을 유지한다. 같은 답이면 원래 결과를 반환한다. */
    Answer respond(Respond respond);

    /** 본인 텍스트의 지정한 버전을 교체한다. */
    Message revise(Revise command);
    /** 삭제 전 본인 메시지의 변경 내역을 조회한다. */
    java.util.List<Revision> revisions(String roomId, String messageId);

    /** 본인의 멘션 위치를 최근 순으로 조회한다. */
    java.util.List<Mention> mentions();
    /** 본인의 알림 정책과 알림 대상을 읽는다. */
    Alerts alerts();
    /** 본인의 알림을 설정하거나 상속으로 되돌린다. */
    Alerts configure(AlertSetting setting);

    /** 회사 관리자의 미리보기·저장·제한된 만료 실행을 처리한다. */
    RetentionResult retention(Retention command);

    /** 참여 자격과 대상자를 검증한 뒤 원본 생성과 카드를 함께 확정한다. */
    Message createWork(Work command);
    /** 방과 원본의 권한을 다시 검사한 뒤 현재 상태를 조회하거나 완료한다. */
    WorkDetail work(String roomId, String messageId, boolean finish);
}
