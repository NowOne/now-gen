package com.nowone.cms.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.event.EventHistoryService;
import com.nowone.cms.cmm.dto.CmsBoard;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

class CmsHistoryListenerTest {
    @Test
    void recordsOnlySupportedChangesOnce() {
        var history = mock(EventHistoryService.class);
        var listener = new CmsBoardEventListener(history);

        for (String kind : new String[] {"ADD", "EDIT", "REMOVE"}) {
            var event = new CmsBoard.Event(kind);
            listener.on(event);
            verify(history).add(event);
        }
        listener.on(new CmsBoard.Event("OTHER"));
        listener.on(new CmsBoard.Event((String) null));
        assertThatNullPointerException().isThrownBy(() -> listener.on(null));
        verifyNoMoreInteractions(history);
    }

    @Test
    void concreteEventEntryPointKeepsItsTransactionBoundary() throws ReflectiveOperationException {
        var entry = CmsBoardEventListener.class.getMethod("on", CmsBoard.Event.class);
        assertThat(entry.isAnnotationPresent(Async.class)).isTrue();
        assertThat(entry.getAnnotation(Transactional.class).propagation()).isEqualTo(Propagation.REQUIRES_NEW);
        assertThat(entry.getAnnotation(TransactionalEventListener.class).phase())
                .isEqualTo(TransactionPhase.AFTER_COMMIT);
    }
}
