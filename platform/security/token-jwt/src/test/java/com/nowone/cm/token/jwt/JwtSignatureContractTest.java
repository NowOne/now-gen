package com.nowone.cm.token.jwt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.constant.CryptoEnum.SignType;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.token.jwt.dto.JwtToken;
import com.nowone.cm.token.jwt.impl.DefaultJwtTokenGenerator;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class JwtSignatureContractTest {

    private static final String BC_CLASS = "com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService";
    private static KeyPair signingKey;
    private static KeyPair otherKey;

    /** 서비스·운영 키 없이 합성 RSA2048 키 두 개만 만들며 키 소거·destroy 소유권은 변경하지 않는다. */
    @BeforeAll
    static void generateKeys() throws GeneralSecurityException {
        KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
        keyPairGenerator.initialize(2048);
        signingKey = keyPairGenerator.generateKeyPair();
        otherKey = keyPairGenerator.generateKeyPair();
    }

    /** 지원 RS/PS 여섯 타입과 네 실제 제공자 조합을 독립 JUnit 사례 24개로 남긴다. */
    static Stream<Arguments> signatureCases() {
        List<Arguments> cases = new ArrayList<>();
        for (SignType type : List.of(
                SignType.RS256, SignType.RS384, SignType.RS512, SignType.PS256, SignType.PS384, SignType.PS512)) {
            for (String signer : List.of("JDK", "BC")) {
                for (String verifier : List.of("JDK", "BC")) {
                    cases.add(Arguments.of(type, signer, verifier));
                }
            }
        }
        return cases.stream();
    }

    /**
     * JDK/BC 실제 서명·검증 및 교차 호환을 검사한다. 같은 키로 두 번 발급·검증하여 기존 정리 계약의
     * 반복 사용도 확인한다. 잘못된 키와 길이가 같은 서명 변조는 양 오류 모드에서 거부한다.
     * 매개변수 이름에는 알고리즘·제공자만 표시하고 키나 토큰 원문을 출력하지 않는다.
     */
    @ParameterizedTest(name = "{0}: {1} -> {2}")
    @MethodSource("signatureCases")
    void supportsRealProviderInteroperability(SignType type, String signerName, String verifierName)
            throws ReflectiveOperationException {
        JwtTokenGenerator signer = new DefaultJwtTokenGenerator(provider(signerName));
        JwtTokenGenerator verifier = new DefaultJwtTokenGenerator(provider(verifierName));
        JwtToken.Sign configuration = sign(type, signingKey);
        for (int iteration = 0; iteration < 2; iteration++) {
            String token = signer.generate(JwtToken.Token.builder()
                    .sign(configuration)
                    .payload(Map.of("exp", Long.MAX_VALUE, "sub", "synthetic", "iteration", iteration))
                    .build());
            assertEquals(type.name(), verifier.getHeader(token).get("alg"));
            assertTrue(verifier.validate(check(token, configuration, false)));
            assertTrue(verifier.validate(check(token, configuration, true)));
            assertInvalid(verifier, token, sign(type, otherKey));

            int delimiter = token.lastIndexOf('.');
            byte[] signature = Base64.getUrlDecoder().decode(token.substring(delimiter + 1));
            signature[signature.length - 1] ^= 1;
            String tampered = token.substring(0, delimiter + 1)
                    + Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
            assertInvalid(verifier, tampered, configuration);
        }
    }

    /**
     * BC는 runtimeOnly이므로 리플렉션으로 기본 생성자만 호출한다. 전역 provider 등록 생성자는 사용하지 않는다.
     * 클래스 로딩·생성 실패는 skip하지 않으며 실제 클래스명을 확인해 이름만 BC인 대역을 배제한다.
     */
    private static CryptoService provider(String name) throws ReflectiveOperationException {
        if ("JDK".equals(name)) {
            return new DefaultCryptoService();
        }
        CryptoService cryptoService =
                (CryptoService) Class.forName(BC_CLASS).getDeclaredConstructor().newInstance();
        assertEquals(BC_CLASS, cryptoService.getClass().getName());
        return cryptoService;
    }

    private static void assertInvalid(JwtTokenGenerator verifier, String token, JwtToken.Sign configuration) {
        assertFalse(verifier.validate(check(token, configuration, false)));
        CmException error = assertThrows(CmException.class, () -> verifier.validate(check(token, configuration, true)));
        assertEquals(CmErrorCode.TOKEN_INVALID.getErrorId(), error.getErrorId());
    }

    private static JwtToken.Sign sign(SignType type, KeyPair keyPair) {
        return JwtToken.Sign.builder().signType(type).keyPair(keyPair).build();
    }

    private static JwtToken.Check check(String token, JwtToken.Sign configuration, boolean throwError) {
        return JwtToken.Check.builder()
                .token(token)
                .sign(configuration)
                .throwError(throwError)
                .build();
    }
}
