package com.nowone.am.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.persistence.AmResourceRepository;
import com.nowone.am.service.AmCacheInvalidationService;
import com.nowone.am.service.AmEntityHashService;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmResourceServiceTest {

    @Mock
    private AmResourceRepository repository;

    @Mock
    private IdGenerator idGenerator;

    @Mock
    private EventPublisher eventPublisher;

    @Mock
    private AmEntityHashService amEntityHashService;

    @Mock
    private AmCacheInvalidationService amCacheInvalidationService;

    private DefaultAmResourceService service;

    @Mock
    private com.nowone.am.service.AmPermService amPermService;
    /** 저장 직전 비활성·다른 클라이언트·누락 행은 묶음 전체를 거부하고 재확인한 대상만 연결한다. */
    @Test
    void grantOnlyEligible() {
        AmResource.DTO resource = AmResource.DTO
                .builder()
                .oid("r")
                .clientOid("A")
                .itemStatus("ENABLED")
                .build();
        when(repository.get("r")).thenReturn(resource);
        com.nowone.am.cmm.dto.AmPerm.DTO active = com.nowone.am.cmm.dto.AmPerm.DTO
                .builder()
                .oid("a")
                .clientOid("A")
                .itemStatus("ENABLED")
                .build();
        when(amPermService.get("a")).thenReturn(active);
        when(amPermService.get("b"))
                .thenReturn(active.toBuilder().oid("b").itemStatus("DISABLED").build());
        when(amPermService.get("c"))
                .thenReturn(active.toBuilder().oid("c").clientOid("B").build());
        for (String id : java.util.List.of("b", "c", "missing", "a"))
            org.junit.jupiter.api.Assertions.assertThrows(
                    com.nowone.cm.exception.CmException.class,
                    () -> service.addPermList("r", java.util.List.of("a", id)));
        org.mockito.Mockito.verifyNoInteractions(amEntityHashService);
        service.addPermList("r", java.util.List.of("a"));
        verify(amEntityHashService).savePermList(any(), org.mockito.ArgumentMatchers.eq(java.util.List.of("a")));
    }

    @BeforeEach
    void setUp() {
        service = new DefaultAmResourceService(
                idGenerator, repository, amEntityHashService, amPermService, eventPublisher);
    }

    /** 루트 노드를 한 단계 아래로 옮기면 저장한 노드 기준으로 하위 경로를 갱신한 후 이벤트를 발행한다. */
    @Test
    void edit_shouldUpdateChildrenPathBeforePublishingParentChange() {
        AmResource.DTO current = AmResource.DTO
                .builder()
                .oid("res-1")
                .fullPath("/res-1")
                .nodeDepth(0)
                .build();
        AmResource.DTO parent = AmResource.DTO
                .builder()
                .oid("parent-1")
                .fullPath("/parent-1")
                .nodeDepth(0)
                .build();
        when(repository.get("res-1")).thenReturn(current);
        when(repository.get("parent-1")).thenReturn(parent);
        when(repository.edit(any(AmResource.DTO.class))).thenAnswer(call -> call.getArgument(0));

        AmResource.DTO moved =
                service.edit(current.toBuilder().parentOid("parent-1").build());

        assertThat(moved.getFullPath()).isEqualTo("/parent-1/res-1");
        assertThat(moved.getNodeDepth()).isEqualTo(1);
        InOrder order = inOrder(repository, eventPublisher);
        order.verify(repository).edit(any(AmResource.DTO.class));
        order.verify(repository).updateChildrenPath("res-1", 1);
        order.verify(eventPublisher).publish(any(AmResource.Event.class));
    }

    @Test
    void add_shouldInvalidateAllAuthorityCaches() {
        when(idGenerator.id()).thenReturn("res-1");
        AmResource.DTO input =
                AmResource.DTO.builder().resType("MENU").resName("Menu 1").build();
        AmResource.DTO saved = input.toBuilder().oid("res-1").build();
        when(repository.add(any(AmResource.DTO.class))).thenReturn(saved);

        service.add(input);

        verify(eventPublisher).publish(any(AmResource.Event.class));
    }

    /** REQ-089.1 권한을 아직 연결하지 않은 신규 메뉴가 공개 목록에 바로 표시되면 안 된다. */
    @Test
    void newMenuStartsHidden() {
        when(idGenerator.id()).thenReturn("res-1");
        when(repository.add(any(AmResource.DTO.class))).thenAnswer(call -> call.getArgument(0));
        AmResource.DTO input = AmResource.DTO
                .builder()
                .resType("MENU")
                .resName("Menu 1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        assertThat(service.add(input).getItemStatus()).isEqualTo(CmConst.ItemStatus.DISABLED);
    }

    /** 동일 URL의 두 메뉴로부터 호출 권한을 임의 선택하지 않고 독립 화면 자원만 사용한다. */
    @Test
    void sameScreenRequiresUnambiguousTarget() {
        AmResource.DTO menu = AmResource.DTO
                .builder()
                .oid("first")
                .resType("MENU")
                .resUrl("/same")
                .clientOid("east")
                .build();
        AmResource.DTO other = menu.toBuilder().oid("second").build();
        AmResource.DTO screen = menu.toBuilder().oid("screen").resType("SCREEN").build();
        when(repository.list(any()))
                .thenReturn(java.util.List.of(menu, other))
                .thenReturn(java.util.List.of(other, screen, menu));
        assertThat(service.getByResUrl("east", "/same")).isNull();
        assertThat(service.getByResUrl("east", "/same")).isEqualTo(screen);
    }
}
