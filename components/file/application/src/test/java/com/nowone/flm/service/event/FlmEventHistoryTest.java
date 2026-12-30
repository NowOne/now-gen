package com.nowone.flm.service.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileAsset;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.ShareEventHistoryInterService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

class FlmEventHistoryTest {

    private final ShareEventHistoryInterService history = mock(ShareEventHistoryInterService.class);

    /** 다섯 이벤트는 타입별 진입점에서 커밋 뒤 별도 트랜잭션으로 처리한다. */
    @Test
    void keepsTypedSpringListeners() throws ReflectiveOperationException {
        checkListener(FlmAttachEventListener.class, FlmAttach.Event.class);
        checkListener(FlmFileEventListener.class, FlmFile.Event.class);
        checkListener(FlmFileAssetEventListener.class, FlmFileAsset.Event.class);
        checkListener(FlmFileFolderEventListener.class, FlmFileFolder.Event.class);
        checkListener(FlmFileItemEventListener.class, FlmFileItem.Event.class);
    }

    private void checkListener(Class<?> listener, Class<?> event) throws ReflectiveOperationException {
        var method = listener.getDeclaredMethod("on", event);
        assertThat(method.isAnnotationPresent(Async.class)).isTrue();
        assertThat(method.getAnnotation(Transactional.class).propagation()).isEqualTo(Propagation.REQUIRES_NEW);
        assertThat(method.getAnnotation(TransactionalEventListener.class).phase())
                .isEqualTo(TransactionPhase.AFTER_COMMIT);
    }

    /** 등록에는 이전 값이 없고 회사 OID는 파일 항목 이력에서만 복사한다. */
    @Test
    void preservesHistoryFields() {
        var before = FlmFile.DTO.builder().oid("id").fileName("old").build();
        var saved = before.toBuilder().compOid("company").fileName("new").build();
        var item = FlmFileItem.DTO.builder().oid("v1").compOid("company").build();
        when(history.getNextTargetVersion("FlmFile", "id")).thenReturn(7);
        var files = new FlmFileEventListener(history);
        ScopedValue.where(CmScopedHelper.CTX, new CmRequestContext("request", "session", "company"))
                .run(() -> {
                    files.on(new FlmFile.Event("ADD", saved, before));
                    files.on(new FlmFile.Event("EDIT", saved, before));
                    new FlmFileItemEventListener(history).on(new FlmFileItem.Event("REMOVE", item));
                });

        var capture = ArgumentCaptor.forClass(ShareHistory.DTO.class);
        verify(history, times(3)).addEvent(capture.capture());
        var entries = capture.getAllValues();
        assertThat(entries).extracting(ShareHistory.DTO::getActionType).containsExactly("ADD", "EDIT", "REMOVE");
        assertThat(entries.getFirst().getHistBefore()).isNull();
        assertThat(entries.getFirst().getCompOid()).isNull();
        var edit = entries.get(1);
        assertThat(edit.getSessionId()).isEqualTo("session");
        assertThat(edit.getRequestId()).isEqualTo("request");
        assertThat(edit.getRequestSeq()).isOne();
        assertThat(edit.getTargetType()).isEqualTo("FlmFile");
        assertThat(edit.getTargetOid()).isEqualTo("id");
        assertThat(edit.getTargetVersion()).isEqualTo(7);
        assertThat(edit.getHistBefore()).isEqualTo(JsonUtil.objectToString(before));
        assertThat(edit.getHistAfter()).isEqualTo(JsonUtil.objectToString(saved));
        assertThat(entries.getLast().getCompOid()).isEqualTo("company");
        assertThat(entries.getLast().getHistAfter()).isEqualTo(JsonUtil.objectToString(item));
    }

    /** 지원하지 않는 유형은 건너뛰고 이력 서비스 예외는 호출자에게 전파한다. */
    @Test
    void preservesFailureBehavior() {
        var listener = new FlmFileEventListener(history);
        listener.on(new FlmFile.Event("UNKNOWN"));
        verifyNoInteractions(history);
        var failure = new IllegalStateException();
        when(history.getNextTargetVersion("FlmFile", "id")).thenThrow(failure);
        var event = new FlmFile.Event("ADD", FlmFile.DTO.builder().oid("id").build());
        assertThatThrownBy(() -> listener.on(event)).isSameAs(failure);
    }
}
