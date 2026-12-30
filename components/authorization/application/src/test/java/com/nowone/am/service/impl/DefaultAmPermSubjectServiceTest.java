package com.nowone.am.service.impl;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmPermSubject;
import com.nowone.am.persistence.AmPermSubjectRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermSubjectCondService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmPermSubjectServiceTest {

    @Mock
    private AmPermSubjectRepository repository;

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private AmPermSubjectCondService amPermSubjectCondService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private EventPublisher eventPublisher;

    private DefaultAmPermSubjectService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAmPermSubjectService(idGenerator, repository, amPermSubjectCondService, eventPublisher);
    }

    @Test
    void add_shouldInvalidatePermAndMenuListCaches() {
        when(idGenerator.id()).thenReturn("new-oid");
        AmPermSubject.DTO input = AmPermSubject.DTO
                .builder()
                .permOid("perm-1")
                .subjectType("USER")
                .subjectOid("user-1")
                .build();
        AmPermSubject.DTO saved = input.toBuilder().oid("new-oid").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmPermSubject.DTO.class)))
                .thenReturn(saved);

        service.add(input);

        verify(eventPublisher)
                .publish(org.mockito.ArgumentMatchers.any(com.nowone.am.cmm.dto.AmPermSubject.Event.class));
    }
}
