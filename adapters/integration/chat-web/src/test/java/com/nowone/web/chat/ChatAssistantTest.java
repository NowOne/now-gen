package com.nowone.web.chat;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.chat.cmm.Chat.*;
import com.nowone.chat.service.ChatService;
import java.util.List;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class ChatAssistantTest {
    private History page(String type) {
        Message m = new Message("m", "r", "a", "req", 1, 1, new Content(type, 1, "자료를 준비해 주세요"));
        return new History(new Room("r", 1, 1), List.of(new Entry(m, null)));
    }

    /** 모델 미설치와 고장, 응답 직전 삭제·타사 전환을 분리하고 원문 외에는 모델에 전달하지 않는다. */
    @Test
    void rejectMissingBrokenAndStaleResults() {
        ChatSession session = mock(ChatSession.class);
        ChatService service = mock(ChatService.class);
        Actor actor = new Actor("PUBLIC", "a");
        when(session.current()).thenReturn(actor);
        when(session.inCompany(any()))
                .thenAnswer(call -> call.getArgument(0, Supplier.class).get());
        var query = new ChatAssistant.Query("r", 1, 1, null);
        ChatAssistantModel model = mock(ChatAssistantModel.class);
        when(model.name()).thenReturn("test");
        var web = new ChatWeb();
        var off = web.assistantPolicy(List.of(model), "");
        ChatAssistant disabled = new ChatAssistant(session, service, off);
        assertTrue(off.selectFor(actor).isEmpty());
        assertEquals(403, disabled.suggest(query).getStatusCode().value());
        verifyNoInteractions(service);
        verify(model, never()).select(anyList());
        ChatAssistant enabled = new ChatAssistant(session, service, web.assistantPolicy(List.of(model), "PUBLIC/test"));
        when(service.history("r", 2L, 1)).thenReturn(page("TEXT"), page("TEXT"), page("DELETED"), page("TEXT"));
        when(model.select(List.of("자료를 준비해 주세요")))
                .thenThrow(new IllegalStateException("offline"))
                .thenReturn(
                        new ChatAssistantModel.Selection(List.of(0), List.of(0), ChatAssistantModel.Reply.CHECK_TASK));
        assertNull(enabled.suggest(query).getBody());
        assertNull(enabled.suggest(query).getBody());
        when(session.current()).thenReturn(actor, new Actor("ZETA", "a"));
        assertNull(enabled.suggest(query).getBody());
        verify(model, times(3)).select(List.of("자료를 준비해 주세요"));
        verify(service, never()).send(any());
        verify(service, never()).createWork(any());
    }
}
