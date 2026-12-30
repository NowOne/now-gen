package com.nowone.cm.service.abst;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.persistence.CmRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class AbstractCmServiceTest {

    /** 숫자 키 조회와 두 건의 일괄 등록이 주입된 저장소를 공유하고 각 건의 추가 규칙을 순서대로 적용해야 한다. */
    @Test
    void usesTheInjectedRepositoryAndPreservesPerItemRules() {
        TestRepository testRepository = mock(TestRepository.class);
        TestService service = new TestService(() -> "new-id", testRepository);
        when(testRepository.get(42L)).thenReturn("existing");

        assertEquals("existing", service.get(42L));
        service.addAll(null);
        service.addAll(List.of());
        service.addAll(List.of("one", "two"));

        InOrder calls = inOrder(testRepository);
        calls.verify(testRepository).get(42L);
        calls.verify(testRepository).add("new-id:one");
        calls.verify(testRepository).add("new-id:two");
        verifyNoMoreInteractions(testRepository);
    }

    private interface TestRepository extends CmRepository<String, Long> {}

    private static final class TestService extends AbstractCmService<String, Long, TestRepository> {

        private TestService(IdGenerator idGenerator, TestRepository testRepository) {
            super(idGenerator, testRepository);
        }

        @Override
        public String add(String value) {
            return super.add(newOid() + ":" + value);
        }
    }
}
