package com.nowone.share.graphql.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareGroup;
import com.nowone.share.graphql.service.ShareGroupVisibility.Mode;
import com.nowone.share.service.ShareGroupService;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShareGroupVisibilityTest {
    private final ShareGroupService groups = mock(ShareGroupService.class);
    private final DefaultShareGroupGqlService api = new DefaultShareGroupGqlService(groups);
    private final ShareGroup.DTO hidden = ShareGroup.DTO
            .builder()
            .oid("secret")
            .parentOid("root")
            .fullPath("/root/secret")
            .nodeDepth(1)
            .groupName("비공개 상세")
            .build();
    private final ShareGroup.DTO child = ShareGroup.DTO
            .builder()
            .oid("child")
            .parentOid("secret")
            .fullPath("/root/secret/child")
            .nodeDepth(2)
            .groupName("공개")
            .build();

    /** 비공개 조상은 검색·직접 조회·변경·목록 건수에서 노출되지 않으며 페이징은 접근 판정 이후 적용한다. */
    @Test
    void protectsEveryRead() {
        when(groups.get("secret")).thenReturn(hidden);
        when(groups.get("child")).thenReturn(child);
        when(groups.list(any())).thenReturn(List.of(hidden, child));
        api.setVisibility(oid -> "secret".equals(oid) ? Mode.PROMOTE : Mode.SHOW);
        SearchParam search = SearchParam.builder()
                .addColumn("groupType", "ORG")
                .needPage(true)
                .size(1)
                .page(0)
                .build();
        assertNull(api.get("secret"));
        assertEquals("/root/child", api.get("child").getFullPath());
        assertEquals("root", api.get("child").getParentOid());
        assertEquals(1L, api.count(search));
        assertEquals(1L, api.countAll());
        PageResult<ShareGroup.DTO> page = api.listWithPage(search);
        assertEquals(1L, page.getTotalCount());
        assertEquals("/root/child", page.getList().getFirst().getFullPath());
        assertTrue(
                api.listWithPage(search.toBuilder().page(1).build()).getList().isEmpty());
        assertThrows(CmException.class, () -> api.remove(hidden));
        verify(groups, never()).remove(any());
        api.setVisibility(oid -> "secret".equals(oid) ? Mode.LIMIT_PATH : Mode.SHOW);
        ShareGroup.DTO limited = api.list(search).getFirst();
        assertNull(limited.getParentOid());
        assertEquals("/child", limited.getFullPath());
        assertEquals(0, limited.getNodeDepth());
        api.setVisibility(oid -> "secret".equals(oid) ? Mode.HIDE_SUBTREE : Mode.SHOW);
        assertTrue(api.list(search).isEmpty());
        assertNull(api.get("child"));
        api.setVisibility(oid -> oid.startsWith("sec") ? null : Mode.SHOW);
        assertNull(api.get("child"));
        assertEquals("/root/secret/child", child.getFullPath());
    }
}
