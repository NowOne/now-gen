package com.nowone.cm.data.jpa.persistence.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

class AbstractJPAAdapterEditTest {
    @SuppressWarnings("unchecked")
    private final AbstractJPAAdapter<String, StringBuilder, Long> adapter =
            mock(AbstractJPAAdapter.class, CALLS_REAL_METHODS);

    @Test
    void loadsOnceAndConvertsTheManagedEntityAfterApplyingThePatch() {
        StringBuilder entity = new StringBuilder("old");
        doReturn(entity).when(adapter).getEntity(42L);
        doAnswer(call -> entity.toString()).when(adapter).convertToDTO(entity);

        assertThat(adapter.editExisting(42L, "+new", StringBuilder::append)).isEqualTo("old+new");
        verify(adapter).getEntity(42L);
        verify(adapter).convertToDTO(entity);
    }

    @Test
    void missingRowKeepsTheDomainErrorAndSkipsThePatch() {
        doReturn(null).when(adapter).getEntity(42L);
        @SuppressWarnings("unchecked")
        BiConsumer<StringBuilder, String> patch = mock(BiConsumer.class);

        assertThatThrownBy(() -> adapter.editExisting(42L, "lost", patch))
                .isInstanceOfSatisfying(
                        CmException.class,
                        ex -> assertThat(ex.getErrorId()).isEqualTo(CmErrorCode.DATA_NOT_FOUND.getErrorId()));
        verifyNoInteractions(patch);
        verify(adapter, never()).convertToDTO(any());
    }

    @Test
    void patchFailureIsPropagatedBeforeConversion() {
        StringBuilder entity = new StringBuilder();
        doReturn(entity).when(adapter).getEntity(42L);
        var failure = new IllegalStateException("reject");

        assertThatThrownBy(() -> adapter.editExisting(42L, "bad", (target, value) -> {
                    throw failure;
                }))
                .isSameAs(failure);
        verify(adapter, never()).convertToDTO(any());
    }
}
