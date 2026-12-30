package com.nowone.cm.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import com.nowone.cm.data.search.DataParam;
import com.nowone.cm.dto.GeneralDTO;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CmRepositoryContractTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    private CmRepository<String, String> cmRepository;

    @Test
    void defaultCallByTypeReturnsAnEmptyResultWithoutDispatching() {
        // 타입과 데이터가 있어도 기본 메서드는 다른 저장소 동작으로 위임하지 않는다.
        DataParam dataParam = new DataParam("custom", Map.of("key", "value"));

        GeneralDTO result = cmRepository.callByType(dataParam);

        assertThat(result.getDataMap()).isEmpty();
        verify(cmRepository).callByType(dataParam);
        verifyNoMoreInteractions(cmRepository);
    }
}
