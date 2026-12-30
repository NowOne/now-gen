package com.nowone.am.inter.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.am.cmm.dto.AmResource;
import com.nowone.am.inter.AmModelInterService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.am.service.AmResourceService;
import com.nowone.cm.constant.CmConst;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultAmAccessCheckerTest {

    private static final String USER_OID = "user-1";
    private static final String REQUEST_PATH = "/adm/test-resource";
    private static final String PERM_HASH_OID = "hash-1";

    @Mock
    private AmModelInterService amModelInterService;

    @Mock
    private AmResourceService amResourceService;

    @Mock
    private AmPermHashService amPermHashService;

    private DefaultAmAccessChecker checker;

    private String clientOid = "client0001";

    @BeforeEach
    void setUp() {
        checker = new DefaultAmAccessChecker(
                amModelInterService, amResourceService, amPermHashService, (user, explicit) -> clientOid);
    }

    @Test
    void check_shouldDeny_whenUserOidIsEmpty() {
        assertFalse(checker.check("", REQUEST_PATH));

        verify(amResourceService, never()).getByResUrl(clientOid, REQUEST_PATH);
    }

    @Test
    void check_shouldDeny_whenRequestPathIsEmpty() {
        assertFalse(checker.check(USER_OID, ""));

        verify(amResourceService, never()).getByResUrl(clientOid, "");
    }

    @Test
    void check_shouldDeny_whenResourceIsMissing() {
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH)).thenReturn(null);

        assertFalse(checker.check(USER_OID, REQUEST_PATH));

        verify(amResourceService).getByResUrl(clientOid, REQUEST_PATH);
        verify(amModelInterService, never()).listPerms(USER_OID);
    }

    @Test
    void check_shouldDeny_whenResourceIsInactive() {
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.DISABLED, PERM_HASH_OID));

        assertFalse(checker.check(USER_OID, REQUEST_PATH));

        verify(amModelInterService, never()).listPerms(USER_OID);
    }

    @Test
    void check_shouldDeny_whenYesFlagIsUsedAsItemStatus() {
        // 권한 해시가 없어도 Y/N 플래그를 리소스 활성 상태로 해석하면 안 된다.
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH)).thenReturn(resource(CmConst.YES, null));

        assertFalse(checker.check(USER_OID, REQUEST_PATH));
        verify(amModelInterService, never()).listPerms(USER_OID);
    }

    @Test
    void check_shouldDeny_whenUserPermsAreEmpty() {
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.ENABLED, PERM_HASH_OID));
        when(amModelInterService.listPerms(USER_OID)).thenReturn(List.of());

        assertFalse(checker.check(USER_OID, REQUEST_PATH));

        verify(amPermHashService, never()).listPerms(PERM_HASH_OID);
    }

    @Test
    void check_shouldDeny_whenResourcePermsAreEmpty() {
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.ENABLED, PERM_HASH_OID));
        when(amModelInterService.listPerms(USER_OID)).thenReturn(List.of("perm-1"));
        when(amPermHashService.listPerms(PERM_HASH_OID)).thenReturn(List.of());

        assertFalse(checker.check(USER_OID, REQUEST_PATH));

        verify(amPermHashService).listPerms(PERM_HASH_OID);
    }

    @Test
    void check_shouldAllow_whenPermissionListsIntersect() {
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.ENABLED, PERM_HASH_OID));
        when(amModelInterService.listPerms(USER_OID)).thenReturn(List.of("perm-1", "perm-2"));
        when(amPermHashService.listPerms(PERM_HASH_OID)).thenReturn(List.of("perm-2", "perm-3"));

        assertTrue(checker.check(USER_OID, REQUEST_PATH));
    }

    @Test
    void check_shouldDeny_whenPermissionListsDoNotIntersect() {
        when(amResourceService.getByResUrl(clientOid, REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.ENABLED, PERM_HASH_OID));
        when(amModelInterService.listPerms(USER_OID)).thenReturn(List.of("perm-1"));
        when(amPermHashService.listPerms(PERM_HASH_OID)).thenReturn(List.of("perm-2"));

        assertFalse(checker.check(USER_OID, REQUEST_PATH));
    }

    private AmResource.DTO resource(String itemStatus, String permHashOid) {
        return AmResource.DTO
                .builder()
                .itemStatus(itemStatus)
                .permHashOid(permHashOid)
                .build();
    }

    /** 동일 화면의 직접 호출은 공개 메뉴 여부와 독립적으로 앱별 자원 권한을 매번 확인한다. */
    @Test
    void samePathAcrossClients() {
        when(amModelInterService.listPerms(USER_OID)).thenReturn(List.of("read"));
        when(amResourceService.getByResUrl("east", REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.ENABLED, "eastHash"));
        when(amResourceService.getByResUrl("west", REQUEST_PATH))
                .thenReturn(resource(CmConst.ItemStatus.ENABLED, "westHash"));
        when(amPermHashService.listPerms("eastHash"))
                .thenReturn(List.of("read"))
                .thenReturn(List.of());
        when(amPermHashService.listPerms("westHash")).thenReturn(List.of("other"));
        clientOid = "east";
        assertTrue(checker.check(USER_OID, REQUEST_PATH));
        clientOid = "west";
        assertFalse(checker.check(USER_OID, REQUEST_PATH));
        clientOid = "east";
        assertFalse(checker.check(USER_OID, REQUEST_PATH));
    }
}
