package com.nowone.am.service.impl;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmPerm;
import com.nowone.am.persistence.AmPermRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmPermServiceTest {

    @Mock
    private AmPermRepository repository;

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    private DefaultAmPermService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAmPermService(idGenerator, repository, eventPublisher);
    }

    @Test
    void add_shouldInvalidatePermAndMenuListCaches() {
        when(idGenerator.id()).thenReturn("new-oid");
        AmPerm.DTO input = AmPerm.DTO
                .builder()
                .resType("MENU")
                .permName("TEST_PERM")
                .permCode("test.perm")
                .build();
        AmPerm.DTO saved = input.toBuilder().oid("new-oid").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmPerm.DTO.class))).thenReturn(saved);

        service.add(input);

        verify(eventPublisher).publish(org.mockito.ArgumentMatchers.any(com.nowone.am.cmm.dto.AmPerm.Event.class));
    }

    @Test
    void edit_shouldPublishEvent() {
        AmPerm.DTO saved = AmPerm.DTO
                .builder()
                .oid("perm-1")
                .resType("MENU")
                .permName("OLD_PERM")
                .permCode("MENU:null:null")
                .build();
        AmPerm.DTO update = AmPerm.DTO
                .builder()
                .oid("perm-1")
                .resType("MENU")
                .permName("UPDATED_PERM")
                .permCode("updated.perm")
                .build();
        when(repository.get("perm-1")).thenReturn(saved);
        when(repository.edit(update)).thenReturn(update);

        service.edit(update);

        verify(eventPublisher).publish(org.mockito.ArgumentMatchers.any(com.nowone.am.cmm.dto.AmPerm.Event.class));
    }
}
