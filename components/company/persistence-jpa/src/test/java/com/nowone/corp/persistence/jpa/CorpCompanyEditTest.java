package com.nowone.corp.persistence.jpa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.corp.cmm.dto.CorpCompany;
import com.nowone.corp.persistence.jpa.entity.CorpCompanyEntity;
import com.nowone.corp.persistence.jpa.repository.CorpCompanyJPARepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CorpCompanyEditTest {

    private final CorpCompanyJPARepository entities = mock(CorpCompanyJPARepository.class);
    private final CorpCompanyJPAdapterRepository adapter =
            new CorpCompanyJPAdapterRepository(entities, null, null, null);

    /** 조회한 엔티티만 부분 갱신하고 생략된 값은 보존한다. */
    @Test
    void editsManagedEntityOnce() {
        var stored = new CorpCompanyEntity();
        stored.setOid("corp");
        stored.setCompId("identifier");
        stored.setCompName("previous");
        when(entities.findById("corp")).thenReturn(Optional.of(stored));

        var result = adapter.edit(
                CorpCompany.DTO.builder().oid("corp").compName("next").build());

        assertThat(stored.getCompName()).isEqualTo("next");
        assertThat(result.getCompName()).isEqualTo("next");
        assertThat(result.getCompId()).isEqualTo("identifier");
        verify(entities).findById("corp");
        verifyNoMoreInteractions(entities);
    }

    /** 없는 회사는 새로 생성하지 않고 기존 오류 코드를 반환한다. */
    @Test
    void rejectsMissingCompany() {
        var missing = CorpCompany.DTO.builder().oid("missing").build();
        assertThatThrownBy(() -> adapter.edit(missing))
                .isInstanceOfSatisfying(
                        CmException.class,
                        error -> assertThat(error.getErrorId()).isEqualTo(CmErrorCode.DATA_NOT_FOUND.getErrorId()));
        verify(entities).findById("missing");
        verifyNoMoreInteractions(entities);
    }
}
