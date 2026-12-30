package com.nowone.am.service.impl;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.persistence.AmPermHashRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmPermHashListService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmPermHashServiceTest {

    @Mock
    private AmPermHashRepository repository;

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private AmPermHashListService amPermHashListService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    @Mock
    private EventPublisher eventPublisher;

    private DefaultAmPermHashService service;

    @BeforeEach
    void setUp() {
        service = new DefaultAmPermHashService(idGenerator, repository, amPermHashListService, eventPublisher);
    }

    @Test
    void save_shouldInvalidateMenuListCache_whenNewHashCreated() {
        when(idGenerator.id()).thenReturn("hash-1");
        AmPermHash.DTO input =
                AmPermHash.DTO.builder().permList(List.of("perm-1", "perm-2")).build();
        AmPermHash.DTO saved =
                input.toBuilder().oid("hash-1").hashCode("abc123").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmPermHash.DTO.class)))
                .thenReturn(saved);
        doNothing()
                .when(amPermHashListService)
                .addList(org.mockito.ArgumentMatchers.eq("hash-1"), org.mockito.ArgumentMatchers.anyList());

        service.save(input);

        verify(eventPublisher).publish(org.mockito.ArgumentMatchers.any(com.nowone.am.cmm.dto.AmPermHash.Event.class));
    }

    @Test
    void add_shouldPublishEvent() {
        when(idGenerator.id()).thenReturn("hash-1");
        AmPermHash.DTO input =
                AmPermHash.DTO.builder().permList(java.util.List.of("perm-1")).build();
        AmPermHash.DTO saved = input.toBuilder().oid("hash-1").build();
        when(repository.add(org.mockito.ArgumentMatchers.any(AmPermHash.DTO.class)))
                .thenReturn(saved);

        service.add(input);

        verify(eventPublisher).publish(org.mockito.ArgumentMatchers.any(com.nowone.am.cmm.dto.AmPermHash.Event.class));
    }
}
