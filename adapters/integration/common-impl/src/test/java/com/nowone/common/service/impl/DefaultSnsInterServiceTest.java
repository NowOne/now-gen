package com.nowone.common.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.sns.service.SnsUserInfo;
import com.nowone.common.inter.UserInfoInterService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** 가입/로그인 후 연결의 공개 소비자 경계를 검증한다. 대역 테스트를 실제 DB 원자성/롤백 증거로 취급하지 않는다. */
class DefaultSnsInterServiceTest {
    private UserInfoInterService userInfoInterService;
    private LoginUserInterService loginUserInterService;
    private CryptoService cryptoService;
    private DefaultSnsInterService defaultSnsInterService;

    @BeforeEach
    void prepareDomainBoundaries() {
        userInfoInterService = mock(UserInfoInterService.class);
        loginUserInterService = mock(LoginUserInterService.class);
        cryptoService = mock(CryptoService.class);
        defaultSnsInterService = new DefaultSnsInterService(userInfoInterService, loginUserInterService, cryptoService);
        when(cryptoService.digestMsg(any(HashCryptoParam.class))).thenAnswer(invocation -> {
            HashCryptoParam hashCryptoParam = invocation.getArgument(0, HashCryptoParam.class);
            assertEquals("external-subject", new String(hashCryptoParam.getMsgBytes(), StandardCharsets.UTF_8));
            // 독립적인 알려진 digest fixture: BASE64URL 결과는 AQID이다. 실제 암호화 구현을 재계산하지 않는다.
            return new CryptoResult(new byte[] {1, 2, 3});
        });
    }

    @Test
    void signsUpThroughCreateOnlyApiPreservingExistingIdentityAndOptionalFields() {
        // email이 없어도 기존 hash(subject) userId 정책과 회사 상수/site 대소문자를 바꾸지 않는다.
        CmUserInfo created = user("new-owner");
        when(userInfoInterService.add(any(HrUser.DTO.class))).thenReturn(created);
        when(loginUserInterService.registerAlkIfAbsent(any(LoginAlk.DTO.class))).thenReturn(login("new-owner"));
        assertSame(created, defaultSnsInterService.newSnsUser(null, profile()));
        ArgumentCaptor<HrUser.DTO> hrUser = ArgumentCaptor.forClass(HrUser.DTO.class);
        verify(userInfoInterService).add(hrUser.capture());
        assertEquals("AQID", hrUser.getValue().getUserId());
        assertNull(hrUser.getValue().getUserEmail());
        assertEquals("noname", hrUser.getValue().getUserName());
        assertEquals("EXTERNAL", hrUser.getValue().getDivision());
        assertEquals("ACTIVE", hrUser.getValue().getUserStatus());
        ArgumentCaptor<LoginAlk.DTO> loginAlk = ArgumentCaptor.forClass(LoginAlk.DTO.class);
        verify(loginUserInterService).registerAlkIfAbsent(loginAlk.capture());
        assertEquals("SNS", loginAlk.getValue().getAlkType());
        assertEquals("LinkedIn", loginAlk.getValue().getAlkSite());
        assertEquals("AQID", loginAlk.getValue().getAlkId());
        assertEquals("corpcompany0001", loginAlk.getValue().getCompOid());
        assertEquals("new-owner", loginAlk.getValue().getUserOid());
        verify(loginUserInterService).registerLoginInfo(any(LoginUserInfo.DTO.class));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
        verify(userInfoInterService, never()).getById(anyString());
    }

    @Test
    void linksToExistingLoggedInUserWithoutCreatingHrOrLoginProfile() {
        // 로그인 후 연결은 이미 존재하는 내부 사용자만 사용하고 신규 프로필 생성으로 보완하지 않는다.
        CmUserInfo current = user("owner-1");
        when(userInfoInterService.get("owner-1")).thenReturn(current);
        when(loginUserInterService.registerAlkIfAbsent(any(LoginAlk.DTO.class))).thenReturn(login("owner-1"));
        assertSame(current, defaultSnsInterService.newSnsUser("owner-1", profile()));
        verify(userInfoInterService, never()).add(any(HrUser.DTO.class));
        verify(loginUserInterService, never()).registerLoginInfo(any(LoginUserInfo.DTO.class));
        verify(loginUserInterService).registerAlkIfAbsent(any(LoginAlk.DTO.class));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
    }

    @Test
    void permitsSameOwnerExistingLinkOnlyThroughCreateOnlyContract() {
        // 소비자의 사전 조회는 소유자 대조용이고 최종 등록은 경쟁에 안전한 신규 계약을 반드시 다시 거친다.
        when(loginUserInterService.getAlk("SNS", "LinkedIn", "AQID")).thenReturn(connection("owner-1"));
        CmUserInfo current = user("owner-1");
        when(userInfoInterService.get("owner-1")).thenReturn(current);
        when(loginUserInterService.registerAlkIfAbsent(any(LoginAlk.DTO.class))).thenReturn(login("owner-1"));
        assertSame(current, defaultSnsInterService.newSnsUser("owner-1", profile()));
        verify(loginUserInterService).registerAlkIfAbsent(any(LoginAlk.DTO.class));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
        verify(userInfoInterService, never()).add(any(HrUser.DTO.class));
    }

    @Test
    void rejectsAnotherOwnerBeforeProfileLookupOrRegistration() {
        // 다른 소유자의 연결을 현재 로그인 사용자에게 재할당하거나 프로필로 덮어쓰지 않는다.
        when(loginUserInterService.getAlk("SNS", "LinkedIn", "AQID")).thenReturn(connection("other-owner"));
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser("owner-1", profile()));
        verifyNoInteractions(userInfoInterService);
        verify(loginUserInterService, never()).registerAlkIfAbsent(any(LoginAlk.DTO.class));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
    }

    @Test
    void rejectsAnonymousSignupForExistingLinkBeforeCreatingProfile() {
        // 기존 연결은 정상 로그인 분기가 처리한다. 신규 가입 경계에서 중복 프로필을 미리 만들지 않는다.
        when(loginUserInterService.getAlk("SNS", "LinkedIn", "AQID")).thenReturn(connection("owner-1"));
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser(null, profile()));
        verifyNoInteractions(userInfoInterService);
        verify(loginUserInterService, never()).registerLoginInfo(any(LoginUserInfo.DTO.class));
        verify(loginUserInterService, never()).registerAlkIfAbsent(any(LoginAlk.DTO.class));
    }

    @Test
    void rejectsMissingLoggedInProfileWithoutSignupFallback() {
        // 로그인 사용자 OID가 있어도 실제 프로필이 없으면 신규 생성/가짜 OID로 대체하지 않는다.
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser("missing-owner", profile()));
        verify(userInfoInterService).get("missing-owner");
        verify(userInfoInterService, never()).add(any(HrUser.DTO.class));
        verify(loginUserInterService, never()).registerLoginInfo(any(LoginUserInfo.DTO.class));
        verify(loginUserInterService, never()).registerAlkIfAbsent(any(LoginAlk.DTO.class));
    }

    @Test
    void rejectsProfileOidDifferentFromLoggedInOwner() {
        // 교체된 조회 구현체가 다른 사용자를 돌려주어도 로그인 컨텍스트와의 소유자 비교를 생략하지 않는다.
        when(userInfoInterService.get("owner-1")).thenReturn(user("other-owner"));
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser("owner-1", profile()));
        verify(loginUserInterService, never()).registerAlkIfAbsent(any(LoginAlk.DTO.class));
        verify(userInfoInterService, never()).add(any(HrUser.DTO.class));
    }

    @Test
    void rejectsBlankSubjectOrSiteBeforeHashOrDomainCalls() {
        // 검증되지 않은 빈 식별자가 hash나 연결 키로 변환되어 인증에 사용되지 않게 한다.
        List<SnsUserInfo> invalid = Arrays.asList(
                null,
                new SnsUserInfo("LinkedIn", Map.of(), null),
                new SnsUserInfo("LinkedIn", Map.of(), " "),
                new SnsUserInfo("", Map.of(), "external-subject"),
                new SnsUserInfo(" ", Map.of(), "external-subject"));
        for (SnsUserInfo snsUserInfo : invalid) {
            assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser("owner-1", snsUserInfo));
        }
        verifyNoInteractions(cryptoService, userInfoInterService, loginUserInterService);
    }

    @Test
    void rejectsWhitespaceLoggedInOwnerWithoutCreatingProfile() {
        // 공백 사용자 OID는 익명 가입이나 정상 연결의 식별자로 보완하지 않는다.
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser("  ", profile()));
        verify(userInfoInterService, never()).add(any(HrUser.DTO.class));
        verify(loginUserInterService, never()).registerAlkIfAbsent(any(LoginAlk.DTO.class));
    }

    @Test
    void rejectsMissingNewProfileOidBeforeLoginAndConnectionWrites() {
        // HR 경계가 실패한 식별자를 반환하면 후속 로그인·연결 쓰기를 시작하지 않는다.
        when(userInfoInterService.add(any(HrUser.DTO.class))).thenReturn(user(" "));
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser(null, profile()));
        verify(loginUserInterService, never()).registerLoginInfo(any(LoginUserInfo.DTO.class));
        verify(loginUserInterService, never()).registerAlkIfAbsent(any(LoginAlk.DTO.class));
    }

    @Test
    void rejectsUnexpectedOwnerReturnedByCreateOnlyRegistration() {
        // 등록 어댑터가 잘못된 소유자를 반환해도 현재 프로필의 연결 성공으로 처리하지 않는다.
        when(userInfoInterService.get("owner-1")).thenReturn(user("owner-1"));
        when(loginUserInterService.registerAlkIfAbsent(any(LoginAlk.DTO.class))).thenReturn(login("other-owner"));
        assertThrows(CmException.class, () -> defaultSnsInterService.newSnsUser("owner-1", profile()));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
    }

    @Test
    void propagatesUnsupportedContractWithoutLegacyFallback() {
        // 신규 계약 미지원 오류를 잡아 옛 upsert를 실행하면 안 된다.
        when(userInfoInterService.get("owner-1")).thenReturn(user("owner-1"));
        when(loginUserInterService.registerAlkIfAbsent(any(LoginAlk.DTO.class))).thenCallRealMethod();
        assertThrows(
                UnsupportedOperationException.class, () -> defaultSnsInterService.newSnsUser("owner-1", profile()));
        verify(loginUserInterService, never()).registerAlk(any(LoginAlk.DTO.class));
        verify(userInfoInterService, never()).add(any(HrUser.DTO.class));
    }

    @Test
    void keepsExistingLoginLookupOnProviderAndHashedSubject() {
        // 로그인 조회도 email이 아니라 기존 site/hash(subject) 키를 그대로 사용한다.
        when(loginUserInterService.getAlk("SNS", "LinkedIn", "AQID")).thenReturn(connection("owner-1"));
        assertEquals("owner-1", defaultSnsInterService.getUserOid(profile()));
        verify(loginUserInterService).getAlk("SNS", "LinkedIn", "AQID");
        verifyNoInteractions(userInfoInterService);
    }

    private SnsUserInfo profile() {
        return new SnsUserInfo("LinkedIn", Map.of(), "external-subject", null, null);
    }

    private CmUserInfo user(String oid) {
        return CmUserInfo.builder()
                .oid(oid)
                .userId("AQID")
                .userName("Existing Name")
                .build();
    }

    private LoginUserInfo.DTO login(String oid) {
        return LoginUserInfo.DTO.builder().oid(oid).userId("AQID").build();
    }

    private LoginAlk.DTO connection(String owner) {
        return LoginAlk.DTO
                .builder()
                .oid("existing-connection")
                .alkType("SNS")
                .alkSite("LinkedIn")
                .alkId("AQID")
                .userOid(owner)
                .build();
    }
}
