package com.nowone.am.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.persistence.AmEntityHashRepository;
import com.nowone.am.service.AmPermHashService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DefaultAmEntityHashServiceTest {

    private final AmEntityHashRepository repository = mock(AmEntityHashRepository.class);
    private final AmPermHashService hashes = mock(AmPermHashService.class);
    private final DefaultAmEntityHashService service =
            new DefaultAmEntityHashService(null, repository, hashes, null, null);
    private final AmEntityHash.DTO entity =
            AmEntityHash.DTO.builder().oid("resource").permHashOid("old").build();

    @Test
    void mergesReadOnlyRequestWithoutChangingOrder() {
        when(repository.get("resource")).thenReturn(entity);
        when(hashes.listPerms("old")).thenReturn(List.of("saved"));
        when(hashes.save(any())).thenReturn(AmPermHash.DTO.builder().oid("new").build());

        service.savePermList(entity, List.of("requested"));

        var captured = ArgumentCaptor.forClass(AmPermHash.DTO.class);
        verify(hashes).save(captured.capture());
        assertThat(captured.getValue().getPermList()).containsExactly("requested", "saved");
    }

    @Test
    void removesLastPermissionFromReadOnlyLookup() {
        when(repository.get("resource")).thenReturn(entity);
        when(hashes.listPerms("old")).thenReturn(List.of("saved"));

        service.removePerm(entity, "saved");

        verify(repository).remove(entity);
    }
}
