package com.nowone.common.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.exception.ValidatorErrorCode;
import com.nowone.cm.passwd.IPasswordEncoder;
import com.nowone.cm.passwd.PasswordEncoderFactory;
import com.nowone.cm.passwd.PwEncodeDTO;
import com.nowone.cm.validate.dto.ValidParam;
import com.nowone.common.inter.ConfigInterService;
import com.nowone.common.validator.impl.DefaultPasswordValidator;
import com.nowone.login.cmm.dto.LoginUserInfo;
import com.nowone.login.inter.LoginUserInterService;
import java.util.Arrays;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class DefaultPasswordInterServiceValidationTest {

    private static final String USER_OID = "sample-user";
    private static final String UPDATE_USER = "sample-editor";
    private static final int COMPANY_MIN_LENGTH = 6;

    private final ConfigInterService configInterService = mock(ConfigInterService.class);
    private final CryptoService cryptoService = mock(CryptoService.class);
    private final LoginUserInterService loginUserInterService = mock(LoginUserInterService.class);
    private final PasswordEncoderFactory passwordEncoderFactory = mock(PasswordEncoderFactory.class);
    private final IPasswordEncoder passwordEncoder = mock(IPasswordEncoder.class);
    private final DefaultPasswordValidator defaultPasswordValidator = new DefaultPasswordValidator(configInterService);
    private final DefaultPasswordInterService defaultPasswordInterService = new DefaultPasswordInterService(
            defaultPasswordValidator, cryptoService, configInterService, loginUserInterService, passwordEncoderFactory);

    @BeforeEach
    void configurePolicyAndUser() {
        // 실제 검증기에서 최소 길이 규칙만 활성화하고 salt 생성은 끈다.
        when(configInterService.getInt("password.min.length", 0)).thenReturn(COMPANY_MIN_LENGTH);
        when(configInterService.getBoolean("password.use.salt", true)).thenReturn(false);
        when(loginUserInterService.getUserInfo(USER_OID)).thenReturn(new LoginUserInfo.DTO());
    }

    @Test
    void storesOnlyEncodedValueWhenValidationPasses() {
        char[] sampleText = new char[] {'a', 'B', '2', '!', 'c', 'd', 'e', 'f', 'g', 'h'};
        String encodedPlaceholder = "encoded-placeholder";
        when(passwordEncoderFactory.getPasswordEncoder(any(PwEncodeDTO.class))).thenReturn(passwordEncoder);
        when(passwordEncoder.encode(any(CharSequence.class))).thenAnswer(invocation -> {
            CharSequence input = invocation.getArgument(0);
            assertThat(Arrays.equals(sampleText, input.toString().toCharArray()))
                    .isTrue();
            return encodedPlaceholder;
        });

        defaultPasswordInterService.initPassword(USER_OID, sampleText, UPDATE_USER, true);

        // 인코더는 합성 원문을 받고, 저장 서비스는 인코더가 반환한 값만 한 번 받는다.
        InOrder calls = inOrder(loginUserInterService, passwordEncoderFactory, passwordEncoder);
        calls.verify(loginUserInterService).getUserInfo(USER_OID);
        calls.verify(passwordEncoderFactory).getPasswordEncoder(any(PwEncodeDTO.class));
        calls.verify(passwordEncoder).encode(any(CharSequence.class));
        calls.verify(loginUserInterService).initPassword(USER_OID, encodedPlaceholder, null, UPDATE_USER);
        verifyNoMoreInteractions(loginUserInterService, passwordEncoderFactory, passwordEncoder);
        verifyNoInteractions(cryptoService);
    }

    @Test
    void propagatesLengthViolationWithoutEncodingOrStorage() {
        char[] sampleText = new char[] {'a', 'b', 'c'};

        // 짧은 입력은 최소 길이 오류를 그대로 반환하고 사용자 조회 이후의 작업은 수행하지 않는다.
        CmException exception = assertThrowsExactly(
                CmException.class,
                () -> defaultPasswordInterService.initPassword(USER_OID, sampleText, UPDATE_USER, true));
        ValidatorErrorCode errorCode = ValidatorErrorCode.VALIDATOR_MIN_LENGTH_ERROR;
        assertThat(exception.getErrorId()).isEqualTo(errorCode.getErrorId());
        assertThat(exception.getMsgId()).isEqualTo(errorCode.getMsgId());
        assertThat(exception.getMsgNameId()).isEqualTo("password");
        assertThat(exception.getMsgArgs()).containsExactly("password", "10");
        verify(loginUserInterService).getUserInfo(USER_OID);
        verifyNoMoreInteractions(loginUserInterService);
        verifyNoInteractions(passwordEncoderFactory, passwordEncoder, cryptoService);
    }

    /** 자동 생성값은 최소 길이보다 짧아도 정책 검사를 생략하고 인코딩한 값만 저장한다. */
    @Test
    void storesEncodedGeneratedPasswordWithoutPolicyValidation() {
        char[] sampleText = new char[] {'a', 'b', 'c'};
        when(passwordEncoderFactory.getPasswordEncoder(any(PwEncodeDTO.class))).thenReturn(passwordEncoder);
        when(passwordEncoder.encode(any(CharSequence.class))).thenReturn("encoded-placeholder");

        defaultPasswordInterService.initPassword(USER_OID, sampleText, UPDATE_USER, false);

        verify(loginUserInterService).getUserInfo(USER_OID);
        verify(passwordEncoder).encode(any(CharSequence.class));
        verify(loginUserInterService).initPassword(USER_OID, "encoded-placeholder", null, UPDATE_USER);
        verifyNoMoreInteractions(loginUserInterService);
        verifyNoInteractions(cryptoService);
    }

    /** 회사 최소 길이를 낮춰도 플랫폼 최소 길이보다 짧은 초기화 입력의 저장을 거부한다. */
    @Test
    void companyCannotReducePlatformMinimumLength() {
        char[] candidate = new char[] {'a', 'B', '2', '!', 'c', 'd', 'e', 'f', 'g'};
        when(passwordEncoderFactory.getPasswordEncoder(any(PwEncodeDTO.class))).thenReturn(passwordEncoder);
        when(passwordEncoder.encode(any(CharSequence.class))).thenReturn("encoded-placeholder");
        assertThrowsExactly(
                CmException.class,
                () -> defaultPasswordInterService.initPassword(USER_OID, candidate, UPDATE_USER, true));
        verifyNoInteractions(passwordEncoderFactory, passwordEncoder);
    }

    /** 플랫폼 허용 길이 10과 30의 경계를 모두 확인하고 문자 종류 및 반복 위반을 거부한다. */
    @Test
    void enforcesPlatformBoundariesAndCharacterRules() {
        char[] minimum = candidate(10);
        char[] maximum = candidate(30);
        assertThat(defaultPasswordValidator.check(new ValidParam(minimum))).isTrue();
        assertThat(defaultPasswordValidator.check(new ValidParam(maximum))).isTrue();
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(new ValidParam(candidate(9))));
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(new ValidParam(candidate(31))));
        char[] noSpecial = minimum.clone();
        noSpecial[3] = 'x';
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(new ValidParam(noSpecial)));
        char[] noNumber = minimum.clone();
        noNumber[2] = 'x';
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(new ValidParam(noNumber)));
        char[] noLower = minimum.clone();
        for (int i = 0; i < noLower.length; i++) {
            noLower[i] = Character.toUpperCase(noLower[i]);
        }
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(new ValidParam(noLower)));
        char[] repeated = minimum.clone();
        repeated[4] = repeated[5] = repeated[6] = 'x';
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(new ValidParam(repeated)));
    }

    /** 명시적 추가 정책을 약하게 지정해도 기존 플랫폼 정책의 위반은 거부한다. */
    @Test
    void explicitPolicyCannotReplacePlatformRules() {
        ValidParam explicitPolicy = new ValidParam(null, candidate(9), null, null, Map.of("MIN_LENGTH", "2"));
        assertThrowsExactly(CmException.class, () -> defaultPasswordValidator.check(explicitPolicy));
    }

    /** HR 연결 계정은 회사보다 강한 유형별 최소 길이를 적용하고 기본 계정은 회사 최소 길이를 적용한다. */
    @Test
    void appliesCompanyAndTargetAccountTypePolicies() {
        when(configInterService.getInt("password.min.length", 0)).thenReturn(12);
        when(configInterService.getInt("password.min.length.hr-linked", 0)).thenReturn(14);
        when(loginUserInterService.getUserInfo(USER_OID))
                .thenReturn(LoginUserInfo.DTO
                        .builder()
                        .compOid("company-a")
                        .hrLinkedYn("Y")
                        .build());
        assertThrowsExactly(
                CmException.class,
                () -> defaultPasswordInterService.initPassword(USER_OID, candidate(13), UPDATE_USER, true));
        when(loginUserInterService.getUserInfo(USER_OID))
                .thenReturn(LoginUserInfo.DTO
                        .builder()
                        .compOid("company-a")
                        .hrLinkedYn("N")
                        .build());
        assertThrowsExactly(
                CmException.class,
                () -> defaultPasswordInterService.initPassword(USER_OID, candidate(11), UPDATE_USER, true));
        when(passwordEncoderFactory.getPasswordEncoder(any(PwEncodeDTO.class))).thenReturn(passwordEncoder);
        when(passwordEncoder.encode(any(CharSequence.class))).thenReturn("encoded-placeholder");
        defaultPasswordInterService.initPassword(USER_OID, candidate(12), UPDATE_USER, true);
        verify(loginUserInterService).initPassword(USER_OID, "encoded-placeholder", null, UPDATE_USER);
    }

    /** 사용자 비밀번호 변경도 관리자 초기화와 같은 대상 계정 강화 기준으로 저장을 거부한다. */
    @Test
    void userChangeCannotBypassAccountTypePolicy() {
        when(configInterService.getInt("password.min.length.standalone", 0)).thenReturn(14);
        when(loginUserInterService.getUserInfo(USER_OID))
                .thenReturn(LoginUserInfo.DTO
                        .builder()
                        .userId("test-user")
                        .password("encoded-placeholder")
                        .hrLinkedYn("N")
                        .build());
        when(passwordEncoderFactory.getPasswordEncoder(any(PwEncodeDTO.class))).thenReturn(passwordEncoder);
        when(passwordEncoder.matches(any(CharSequence.class), any(String.class)))
                .thenReturn(true);
        assertThrowsExactly(
                CmException.class,
                () -> defaultPasswordInterService.changePassword(USER_OID, candidate(10), candidate(13)));
        verify(loginUserInterService).getUserInfo(USER_OID);
        verifyNoMoreInteractions(loginUserInterService);
    }

    /** 타 회사 계정이 반환되는 경우 현재 회사의 완화 설정으로 초기화하지 못한다. */
    @Test
    void rejectsOtherCompanyBeforePolicyOrStorage() {
        when(loginUserInterService.getUserInfo(USER_OID))
                .thenReturn(LoginUserInfo.DTO.builder().compOid("company-b").build());
        CmRequestContext request = new CmRequestContext("request", "session", "company-a");
        ScopedValue.where(CmScopedHelper.CTX, request).run(() -> {
            assertThrowsExactly(
                    CmException.class,
                    () -> defaultPasswordInterService.initPassword(USER_OID, candidate(10), UPDATE_USER, true));
            assertThrowsExactly(
                    CmException.class,
                    () -> defaultPasswordInterService.initPassword(USER_OID, candidate(10), UPDATE_USER, false));
        });
        verifyNoInteractions(passwordEncoderFactory, passwordEncoder);
    }

    private char[] candidate(int length) {
        char[] result = new char[length];
        for (int i = 0; i < length; i++) {
            result[i] = (char) ('a' + (i % 26));
        }
        result[1] = 'B';
        result[2] = '2';
        result[3] = '!';
        return result;
    }
}
