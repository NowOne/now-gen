package com.nowone.hr.inter.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.cache.CmCache;
import com.nowone.cm.cache.CmSolidCache;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.cmm.dto.HrUserMeta;
import com.nowone.hr.service.HrUserMetaService;
import com.nowone.hr.service.HrUserService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultHrUserInfoInterServiceTest {

    @Mock
    private HrUserService hrUserService;

    @Mock
    private HrUserMetaService hrUserMetaService;

    @Mock
    private CmSolidCache<HrUser.DTO> hrUserCache;

    @Mock
    private CmCache<String> idToOidCache;

    @Mock
    private StaticKeyCryptor staticKeyEncryptor;

    private DefaultHrUserInfoInterService service;

    @BeforeEach
    void setUp() {
        service = new DefaultHrUserInfoInterService(
                hrUserService, hrUserMetaService, hrUserCache, idToOidCache, staticKeyEncryptor);
    }

    /** 암호화된 사용자와 함께 현재 메타만 반환하고 비활성 행은 캐시에 남기지 않는다. */
    @Test
    void get_shouldAttachMetaListAndCacheEncryptedUserOnCacheMiss() {
        HrUser.DTO user = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("user-1")
                .userName("홍길동")
                .userEmail("h***@example.com")
                .userEmailEnc("enc-user-email")
                .handPhone("010-****-5678")
                .handPhoneEnc("enc-hand-phone")
                .personalEmail("p***@example.com")
                .personalEmailEnc("enc-personal-email")
                .homePhone("02-****-5678")
                .homePhoneEnc("enc-home-phone")
                .build();
        HrUserMeta.DTO active = HrUserMeta.DTO
                .builder()
                .oid("meta-1")
                .userOid("user-oid-1")
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
        HrUserMeta.DTO disabled = active.toBuilder()
                .oid("meta-2")
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        when(hrUserCache.get("user-oid-1")).thenReturn(Optional.empty());
        when(hrUserService.get("user-oid-1")).thenReturn(user);
        when(hrUserMetaService.listUser("user-oid-1")).thenReturn(List.of(active, disabled));

        HrUser.DTO result = service.get("user-oid-1");

        assertEquals("user-1", result.getUserId());
        assertEquals("홍길동", result.getUserName());
        assertEquals("h***@example.com", result.getUserEmail());
        assertEquals("enc-user-email", result.getUserEmailEnc());
        assertEquals("010-****-5678", result.getHandPhone());
        assertEquals("enc-hand-phone", result.getHandPhoneEnc());
        assertEquals("p***@example.com", result.getPersonalEmail());
        assertEquals("enc-personal-email", result.getPersonalEmailEnc());
        assertEquals("02-****-5678", result.getHomePhone());
        assertEquals("enc-home-phone", result.getHomePhoneEnc());
        assertEquals(List.of(active), result.getMetaList());
        ArgumentCaptor<HrUser.DTO> stored = ArgumentCaptor.forClass(HrUser.DTO.class);
        verify(hrUserCache).put(eq("user-oid-1"), stored.capture());
        assertEquals(result, stored.getValue());
        assertEquals(List.of(active), stored.getValue().getMetaList());
        verify(hrUserService).get("user-oid-1");
    }

    @Test
    void get_shouldReturnCachedEncryptedUserWithoutReloadingServices() {
        List<HrUserMeta.DTO> metaList = List.of(
                HrUserMeta.DTO.builder().oid("meta-1").userOid("user-oid-1").build());
        HrUser.DTO cachedUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("user-1")
                .userEmail("h***@example.com")
                .userEmailEnc("enc-user-email")
                .handPhone("010-****-5678")
                .handPhoneEnc("enc-hand-phone")
                .personalEmail("p***@example.com")
                .personalEmailEnc("enc-personal-email")
                .homePhone("02-****-5678")
                .homePhoneEnc("enc-home-phone")
                .metaList(metaList)
                .build();

        when(hrUserCache.get("user-oid-1")).thenReturn(Optional.of(cachedUser));

        HrUser.DTO result = service.get("user-oid-1");

        assertEquals("h***@example.com", result.getUserEmail());
        assertEquals("enc-user-email", result.getUserEmailEnc());
        assertEquals("010-****-5678", result.getHandPhone());
        assertEquals("enc-hand-phone", result.getHandPhoneEnc());
        assertEquals("p***@example.com", result.getPersonalEmail());
        assertEquals("enc-personal-email", result.getPersonalEmailEnc());
        assertEquals("02-****-5678", result.getHomePhone());
        assertEquals("enc-home-phone", result.getHomePhoneEnc());
        assertEquals(metaList, result.getMetaList());
        verify(hrUserService, never()).get("user-oid-1");
        verify(hrUserService, never()).get("user-oid-1", true);
        verify(hrUserMetaService, never()).listUser("user-oid-1");
    }

    @Test
    void getWithOrigin_shouldDecryptCachedEncryptedColumnsWithoutReloadingServices() {
        List<HrUserMeta.DTO> metaList = List.of(
                HrUserMeta.DTO.builder().oid("meta-1").userOid("user-oid-1").build());
        HrUser.DTO cachedUser = HrUser.DTO
                .builder()
                .oid("user-oid-1")
                .userId("user-1")
                .userEmail("h***@example.com")
                .userEmailEnc("enc-user-email")
                .handPhone("010-****-5678")
                .handPhoneEnc("enc-hand-phone")
                .personalEmail("p***@example.com")
                .personalEmailEnc("enc-personal-email")
                .homePhone("02-****-5678")
                .homePhoneEnc("enc-home-phone")
                .metaList(metaList)
                .build();

        when(hrUserCache.get("user-oid-1")).thenReturn(Optional.of(cachedUser));
        when(staticKeyEncryptor.decrypt("enc-user-email", EncodeType.BASE64URL))
                .thenReturn("hong@example.com".getBytes(StandardCharsets.UTF_8));
        when(staticKeyEncryptor.decrypt("enc-hand-phone", EncodeType.BASE64URL))
                .thenReturn("01012345678".getBytes(StandardCharsets.UTF_8));
        when(staticKeyEncryptor.decrypt("enc-personal-email", EncodeType.BASE64URL))
                .thenReturn("personal@example.com".getBytes(StandardCharsets.UTF_8));
        when(staticKeyEncryptor.decrypt("enc-home-phone", EncodeType.BASE64URL))
                .thenReturn("0212345678".getBytes(StandardCharsets.UTF_8));

        HrUser.DTO result = service.get("user-oid-1", true);

        assertEquals("hong@example.com", result.getUserEmail());
        assertEquals("01012345678", result.getHandPhone());
        assertEquals("personal@example.com", result.getPersonalEmail());
        assertEquals("0212345678", result.getHomePhone());
        assertEquals(metaList, result.getMetaList());
        verify(hrUserService, never()).get("user-oid-1");
        verify(hrUserService, never()).get("user-oid-1", true);
        verify(hrUserMetaService, never()).listUser("user-oid-1");
    }

    @Test
    void get_shouldReturnNullAndNotLoadMetaWhenUserDoesNotExist() {
        when(hrUserCache.get("missing-user")).thenReturn(Optional.empty());
        when(hrUserService.get("missing-user")).thenReturn(null);

        HrUser.DTO result = service.get("missing-user");

        assertNull(result);
        verify(hrUserMetaService, never()).listUser("missing-user");
    }

    @Test
    void getByUserId_shouldResolveOidCacheAndDelegateToMetaEnrichedGet() {
        HrUser.DTO user =
                HrUser.DTO.builder().oid("user-oid-1").userId("user-1").build();
        List<HrUserMeta.DTO> metaList = List.of(
                HrUserMeta.DTO.builder().oid("meta-1").userOid("user-oid-1").build());

        when(idToOidCache.get("USER:user-1")).thenReturn(Optional.empty());
        when(hrUserService.getOid("user-1")).thenReturn("user-oid-1");
        when(hrUserCache.get("user-oid-1")).thenReturn(Optional.empty());
        when(hrUserService.get("user-oid-1")).thenReturn(user);
        when(hrUserMetaService.listUser("user-oid-1")).thenReturn(metaList);

        HrUser.DTO result = service.getByUserId("user-1");

        assertEquals("user-1", result.getUserId());
        assertEquals(metaList, result.getMetaList());
        verify(idToOidCache).put("USER:user-1", "user-oid-1");
    }

    @Test
    void getByUserId_shouldUseCachedOidAndSkipOidLookup() {
        HrUser.DTO user =
                HrUser.DTO.builder().oid("user-oid-1").userId("user-1").build();
        List<HrUserMeta.DTO> metaList = List.of(
                HrUserMeta.DTO.builder().oid("meta-1").userOid("user-oid-1").build());

        when(idToOidCache.get("USER:user-1")).thenReturn(Optional.of("user-oid-1"));
        when(hrUserCache.get("user-oid-1")).thenReturn(Optional.empty());
        when(hrUserService.get("user-oid-1")).thenReturn(user);
        when(hrUserMetaService.listUser("user-oid-1")).thenReturn(metaList);

        HrUser.DTO result = service.getByUserId("user-1");

        assertEquals("user-1", result.getUserId());
        assertEquals(metaList, result.getMetaList());
        verify(hrUserService, never()).getOid("user-1");
    }
}
