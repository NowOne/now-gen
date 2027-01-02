package com.nowone.chat.service.impl;

import static com.nowone.chat.cmm.Chat.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.chat.persistence.ChatRepository;
import com.nowone.chat.service.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DefaultChatServiceTest {
    private final ChatIdentity identity = mock(ChatIdentity.class);
    private final ChatRepository repository = mock(ChatRepository.class);
    private final ChatNotifier notifier = mock(ChatNotifier.class);
    private final ChatService service =
            new DefaultChatService(identity, repository, notifier, List.of(new YesNoCardHandler()));
    private final Actor actor = new Actor("company", "a");
    private final Room room = new Room("r", 100, 105);
    private final Send send = new Send("r", "req", new Content("TEXT", 1, "hello"));
    private final Message message = new Message("m", "r", "a", "req", 100, 105, send.content());

    /** 인증된 회사에서 허용된 상대만 선택해 방을 열며 본인과 다른 회사의 후보는 거절한다. */
    @Test
    void openOnlyAllowedPeer() {
        when(identity.current()).thenReturn(actor);
        when(identity.canChatWith(actor, "b")).thenReturn(true);
        when(repository.openDirect(actor, "b")).thenReturn(room);
        assertEquals(room, service.open("b"));
        assertEquals(
                ChatException.Code.DENIED,
                assertThrows(ChatException.class, () -> service.open("a")).code());
        assertThrows(ChatException.class, () -> service.open("other"));
        verify(repository, only()).openDirect(actor, "b");
    }

    /** 동일 요청을 다시 보내면 원본을 반환하고 내용을 바꾸면 충돌로 거절하므로 저장과 통지가 없다. */
    @Test
    void retryOrConflict() {
        when(identity.current()).thenReturn(actor);
        when(repository.memberRoom(actor, "r", true)).thenReturn(Optional.of(room));
        when(repository.findRequest(actor, "r", "req")).thenReturn(Optional.of(message));
        when(repository.sameReference(actor, "m", null, null)).thenReturn(true);
        assertEquals(message, service.send(send));
        Send changed = new Send("r", "req", new Content("TEXT", 1, "other"));
        assertEquals(
                ChatException.Code.REQUEST_CONFLICT,
                assertThrows(ChatException.class, () -> service.send(changed)).code());
        verify(repository, never()).append(any(), any(), any());
        verifyNoInteractions(notifier);
    }

    /** 참여하지 않은 방에서는 조회와 모든 쓰기를 거절해 원문과 변경 정보가 유출되지 않는다. */
    @Test
    void denyBeforeAccess() {
        when(identity.current()).thenReturn(actor);
        for (Runnable operation : List.<Runnable>of(
                () -> service.send(send),
                () -> service.history("r", null, 50),
                () -> service.changes("r", 0, null, 50),
                () -> service.respond(new Respond("r", "m", "YES")))) {
            assertEquals(
                    ChatException.Code.DENIED,
                    assertThrows(ChatException.class, operation::run).code());
        }
        verify(repository, times(4)).memberRoom(eq(actor), eq("r"), anyBoolean());
        verifyNoMoreInteractions(repository, notifier);
    }

    /** 100번까지 읽고 80번 카드만 변경된 경우 메시지 순번이 그대로여도 변경 105를 복구한다. */
    @Test
    void historyAndChangesHaveSeparateCursors() {
        when(identity.current()).thenReturn(actor);
        when(repository.memberRoom(actor, "r", false)).thenReturn(Optional.of(room));
        Answer answer = new Answer("r", "card", "a", "YES", 105);
        when(repository.changes(actor, "r", 104, 105, 50)).thenReturn(List.of(answer));
        assertEquals(new Changes(105, List.of(answer)), service.changes("r", 104, null, 50));
        when(repository.history(actor, room, 101L, 50)).thenReturn(List.of(new Entry(message, null)));
        assertEquals(new History(room, List.of(new Entry(message, null))), service.history("r", 101L, 50));
        service.changes("r", 100, 103L, 2);
        verify(repository).changes(actor, "r", 100, 103, 2);
        assertThrows(ChatException.class, () -> service.changes("r", 104, 103L, 2));
        assertThrows(ChatException.class, () -> service.history("r", null, 0));
    }

    /** 인증 정보가 없으면 오픈·조회·전송이 모두 거절되며 회사별 저장소를 호출하지 않는다. */
    @Test
    void unauthenticatedCannotAccessRepository() {
        assertThrows(ChatException.class, () -> service.open("b"));
        assertThrows(ChatException.class, () -> service.history("r", null, 50));
        assertThrows(ChatException.class, () -> service.send(send));
        verifyNoInteractions(repository, notifier);
    }

    /** 빈 본문과 미지원 카드 버전, 본인의 질문에 대한 응답은 변경이나 알림을 만들지 않는다. */
    @Test
    void rejectInvalidContentAndOwnCard() {
        when(identity.current()).thenReturn(actor);
        when(repository.memberRoom(actor, "r", true)).thenReturn(Optional.of(room));
        assertThrows(ChatException.class, () -> new Content("TEXT", 1, " "));
        Send unsupported = new Send("r", "new", new Content("YES_NO", 2, "질문"));
        assertEquals(
                ChatException.Code.UNSUPPORTED_CARD,
                assertThrows(ChatException.class, () -> service.send(unsupported))
                        .code());
        Message own = new Message("card", "r", "a", "q", 80, 83, new Content("YES_NO", 1, "질문"));
        when(repository.entry(actor, "r", "card")).thenReturn(Optional.of(new Entry(own, null)));
        assertEquals(
                ChatException.Code.DENIED,
                assertThrows(ChatException.class, () -> service.respond(new Respond("r", "card", "YES")))
                        .code());
        verify(repository, never()).append(any(), any(), any());
        verify(repository, never()).saveAnswer(any(), any(), any());
        verifyNoInteractions(notifier);
    }

    /** 다른 창이 이미 답한 카드의 동일 답은 재사용하고 상반된 답은 덮어쓰지 않는다. */
    @Test
    void preserveFirstAnswer() {
        when(identity.current()).thenReturn(actor);
        when(repository.memberRoom(actor, "r", true)).thenReturn(Optional.of(room));
        Answer answer = new Answer("r", "card", "a", "YES", 105);
        Message card = new Message("card", "r", "b", "q", 80, 83, new Content("YES_NO", 1, "참석합니까?"));
        when(repository.entry(actor, "r", "card")).thenReturn(Optional.of(new Entry(card, answer)));
        assertEquals(answer, service.respond(new Respond("r", "card", "YES")));
        assertEquals(
                ChatException.Code.ANSWER_CONFLICT,
                assertThrows(ChatException.class, () -> service.respond(new Respond("r", "card", "NO")))
                        .code());
        verify(repository, never()).saveAnswer(any(), any(), any());
        verifyNoInteractions(notifier);
    }
}
