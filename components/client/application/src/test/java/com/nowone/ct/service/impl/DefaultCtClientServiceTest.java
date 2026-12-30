package com.nowone.ct.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.persistence.CtClientRepository;
import org.junit.jupiter.api.Test;

class DefaultCtClientServiceTest {
    /** 관리자 폼은 비밀값을 입력받지 않으므로 등록 시 서버가 생성한 값을 저장하고 기존 명시값은 보존한다. */
    @Test
    void issuesMissingClientSecretOnlyOnRegistration() {
        CtClientRepository repository = mock(CtClientRepository.class);
        when(repository.add(any(CtClient.DTO.class))).thenAnswer(call -> call.getArgument(0));
        IdGenerator ids = mock(IdGenerator.class);
        when(ids.id()).thenReturn("client1");
        DefaultCtClientService service =
                new DefaultCtClientService(ids, repository, mock(EventPublisher.class), null, null, null) {
                    @Override
                    protected String generateSecret() {
                        return "generated-test-value";
                    }
                };

        CtClient.DTO registered =
                service.add(CtClient.DTO.builder().clientId("test").build());
        assertEquals("client1", registered.getOid());
        assertEquals("generated-test-value", registered.getClientSecret());

        CtClient.DTO supplied = CtClient.DTO
                .builder()
                .oid("client2")
                .clientId("existing")
                .clientSecret("provided-test-value")
                .build();
        assertEquals("provided-test-value", service.add(supplied).getClientSecret());
    }
}
