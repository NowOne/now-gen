package com.nowone.web.mvc.cm.http.service.abst;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.CmKeyBundle;
import com.nowone.cm.crypto.msg.MsgDecrypt;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultMsgCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.web.mvc.cm.http.service.impl.DefaultHttpDataCryptoService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.security.KeyPair;
import java.security.PublicKey;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import javax.security.auth.DestroyFailedException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class AbstractHttpDataCryptoServiceTest {

    private static final int DATA_KEY_BYTES = 32;
    private static final Map<String, String> REST_PARAMETERS = Map.of("title", "정상 요청", "page", "2");

    private final CryptoService cryptoService = new BouncyCastleCryptoService();
    private final DefaultHttpDataCryptoService defaultHttpDataCryptoService =
            new DefaultHttpDataCryptoService(cryptoService);

    @Test
    void decryptsRestParametersWhenAlgorithmIsOmitted() {
        // 기존 클라이언트가 선택값을 전송하지 않아도 ARIA-GCM으로 암호화한 값이 복원되어야 한다.
        assertRestRoundTrip(CryptoEnum.BLOCK_ARIA_GCM_NOPAD, null);
    }

    @Test
    void decryptsRestParametersWhenAlgorithmIsBlank() {
        // 공백만 전송한 요청도 선택값을 생략한 경우와 동일한 기본값을 사용한다.
        assertRestRoundTrip(CryptoEnum.BLOCK_ARIA_GCM_NOPAD, " \t");
    }

    @Test
    void decryptsRestParametersWhenAriaGcmIsExplicit() {
        // 기본값과 별개로 서버 정책에서 명시적인 ARIA-GCM도 허용한다.
        assertRestRoundTrip(CryptoEnum.BLOCK_ARIA_GCM_NOPAD, CryptoEnum.BLOCK_ARIA_GCM_NOPAD);
    }

    @Test
    void decryptsRestParametersWhenAesGcmIsExplicit() {
        // AES-GCM으로 암호화한 클라이언트는 요청 파라미터에 사용한 알고리즘을 명시한다.
        assertRestRoundTrip(CryptoEnum.BLOCK_AES_GCM_NOPAD, CryptoEnum.BLOCK_AES_GCM_NOPAD);
    }

    @Test
    void rejectsUnsupportedRestAlgorithmBeforeReadingEncryptedParameters() {
        // 실제 암호 요청 없이 정책 검사만 격리해 오류 응답과 조기 종료를 확인한다.
        String unsupportedAlgorithm = "UNSUPPORTED_TEST_MODE";
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameter(CmParam.SYM_KEY_ALGO)).thenReturn(unsupportedAlgorithm);
        CryptoService unusedCryptoService = mock(CryptoService.class);
        DefaultHttpDataCryptoService service = new DefaultHttpDataCryptoService(unusedCryptoService);

        CmException exception = assertThrows(CmException.class, () -> service.decryptParameter(request, null));

        assertThat(exception.getErrorId()).isEqualTo(CmErrorCode.CRYPTO_ERROR.getErrorId());
        assertThat(exception.getMessage()).isNotBlank().doesNotContain(unsupportedAlgorithm);
        assertThat(exception.getMsgArgs()).isNullOrEmpty();
        verify(request).getParameter(CmParam.SYM_KEY_ALGO);
        verifyNoMoreInteractions(request);
        verifyNoInteractions(unusedCryptoService);
    }

    @Test
    void rejectsGcmDataUnderAnIndependentDataKey() {
        String algorithm = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        KeyPair keyPair = cryptoService.generateKeyPair();
        byte[] dataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        byte[] independentDataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> encryptedParameters = encryptRestParameters(keyPair.getPublic(), algorithm, dataKey);
            Map<String, String> independentParameters =
                    encryptRestParameters(keyPair.getPublic(), algorithm, independentDataKey);
            // 본문과 태그는 그대로 두고, 같은 공개키로 감싼 별도의 대칭키로는 인증되지 않는지 확인한다.
            encryptedParameters.put(CmParam.ENC_SYM_KEY, independentParameters.get(CmParam.ENC_SYM_KEY));
            assertRestAuthenticationFailure(
                    keyPair, restRequest(encryptedParameters, algorithm), CmErrorCode.CRYPTO_ERROR);
        } finally {
            Arrays.fill(dataKey, (byte) 0);
            Arrays.fill(independentDataKey, (byte) 0);
        }
    }

    @Test
    void verifiesSeparateMacWhenItIsProvided() {
        String algorithm = CryptoEnum.BLOCK_AES_GCM_NOPAD;
        KeyPair keyPair = cryptoService.generateKeyPair();
        byte[] dataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        byte[] independentDataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> encryptedParameters = encryptRestParameters(keyPair.getPublic(), algorithm, dataKey);
            String encryptedData = encryptedParameters.get(CmParam.ENCRYPT_DATA);

            // 동일한 정상 암호문에 대해 올바른 별도 MAC은 수락하고 독립 키로 계산한 MAC은 거부한다.
            encryptedParameters.put(CmParam.ENCRYPT_DATA_MAC, restMac(encryptedData, dataKey));
            assertRestAccepted(keyPair, restRequest(encryptedParameters, algorithm), algorithm);
            encryptedParameters.put(CmParam.ENCRYPT_DATA_MAC, restMac(encryptedData, independentDataKey));
            assertRestAuthenticationFailure(
                    keyPair, restRequest(encryptedParameters, algorithm), CmErrorCode.VERIFY_MAC_INVALID);
        } finally {
            Arrays.fill(dataKey, (byte) 0);
            Arrays.fill(independentDataKey, (byte) 0);
        }
    }

    @Test
    void roundTripsGraphQlRequestAndResponseWithAesGcm() throws IOException {
        String requestBody = "{\"query\":\"query { greeting }\"}";
        String responseBody = "{\"data\":{\"greeting\":\"안녕하세요\"}}";
        KeyPair keyPair = cryptoService.generateKeyPair();
        byte[] dataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            // 클라이언트의 임시 대칭키로 만든 GraphQL 요청을 Servlet 본문으로 전달한다.
            String encryptedRequest = encryptGraphQlRequest(requestBody, keyPair.getPublic(), dataKey);
            HttpServletRequest request = mock(HttpServletRequest.class);
            when(request.getReader()).thenReturn(new BufferedReader(new StringReader(encryptedRequest)));

            String decryptedRequest = defaultHttpDataCryptoService.decryptGraphQL(request, keyPair.getPrivate());
            CmKeyBundle keyBundle = requestKeyBundle(request);
            try {
                assertThat(decryptedRequest).isEqualTo(requestBody);
                assertThat(keyBundle.getAlgo()).isEqualTo(CryptoEnum.BLOCK_AES_GCM_NOPAD);

                // 서버는 요청에서 복구한 키를 사용하고, 클라이언트는 원래 대칭키로 응답을 복호화한다.
                String encryptedResponse =
                        defaultHttpDataCryptoService.encryptResponseData(keyBundle, responseBody, EncodeType.BASE64);
                MsgDecrypt msgDecrypt = MsgDecrypt.builder(cryptoService)
                        .blockAlgo(CryptoEnum.BLOCK_AES_GCM_NOPAD)
                        .encoding(EncodeType.BASE64)
                        .dataKey(dataKey)
                        .encData(encryptedResponse)
                        .build();
                try {
                    assertThat(msgDecrypt.decryptString()).isEqualTo(responseBody);
                } finally {
                    msgDecrypt.clear();
                }
            } finally {
                keyBundle.destroy();
            }
        } finally {
            Arrays.fill(dataKey, (byte) 0);
        }
    }

    @Test
    void acceptsSdkStyleMacEnvelopeAtExistingRestEntryPoint() {
        KeyPair keyPair = cryptoService.generateKeyPair();
        byte[] dataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> envelope = issueSdkStyleEnvelope(keyPair, dataKey);
            // 모의 Servlet에 알고리즘 선택값과 생성 시각을 추가하지 않아 기존 REST 기본 경로를 검증한다.
            HttpServletRequest request = restRequest(envelope, null);
            try {
                Map<String, String> restored =
                        defaultHttpDataCryptoService.decryptParameter(request, keyPair.getPrivate());
                assertThat(REST_PARAMETERS.equals(restored)).isTrue();
            } finally {
                CmKeyBundle keyBundle = requestKeyBundle(request);
                try {
                    assertThat(CryptoEnum.BLOCK_ARIA_GCM_NOPAD.equals(keyBundle.getAlgo()))
                            .isTrue();
                } finally {
                    keyBundle.destroy();
                }
            }
        } finally {
            Arrays.fill(dataKey, (byte) 0);
            clearSdkFixtureKey(keyPair);
        }
    }

    @Test
    void rejectsSdkStyleEnvelopeWithIncorrectSeparateMacAtExistingRestEntryPoint() {
        KeyPair keyPair = cryptoService.generateKeyPair();
        byte[] dataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> envelope = issueSdkStyleEnvelope(keyPair, dataKey);
            // 정상 RSA 봉투와 GCM 본문을 보존하고, 해석 가능하지만 길이가 다른 별도 MAC만 전달한다.
            envelope.put(CmParam.ENCRYPT_DATA_MAC, "AA");
            HttpServletRequest request = restRequest(envelope, null);
            try {
                CmException error = assertThrows(
                        CmException.class,
                        () -> defaultHttpDataCryptoService.decryptParameter(request, keyPair.getPrivate()));
                assertThat(error.getErrorId()).isEqualTo(CmErrorCode.VERIFY_MAC_INVALID.getErrorId());
            } finally {
                // 기존 REST는 본문 검증 전에 키를 해제한다. 실패 요청에 저장한 테스트 번들도 폐기한다.
                requestKeyBundle(request).destroy();
            }
        } finally {
            Arrays.fill(dataKey, (byte) 0);
            clearSdkFixtureKey(keyPair);
        }
    }

    private Map<String, String> issueSdkStyleEnvelope(KeyPair keyPair, byte[] dataKey) {
        // SDK와 같은 공개 호출을 사용한다. 기본값은 ARIA-GCM, SHA256, BASE64URL이다.
        DefaultMsgCryptoService defaultMsgCryptoService = new DefaultMsgCryptoService(cryptoService);
        MsgEncrypt msgEncrypt =
                defaultMsgCryptoService.msgEncrypt(REST_PARAMETERS, dataKey, keyPair.getPublic(), true, true);
        try {
            Map<String, String> envelope = msgEncrypt.encrypt();
            assertThat(envelope.keySet()
                            .equals(Set.of(CmParam.ENCRYPT_DATA, CmParam.ENC_SYM_KEY, CmParam.ENCRYPT_DATA_MAC)))
                    .isTrue();
            return envelope;
        } finally {
            msgEncrypt.clear();
        }
    }

    private static void clearSdkFixtureKey(KeyPair keyPair) {
        try {
            keyPair.getPrivate().destroy();
        } catch (DestroyFailedException unsupported) {
            // 폐기 연산을 제공하지 않는 임시 RSA 키는 별도 인코딩 사본 없이 로컬 참조만 놓는다.
        }
    }

    private void assertRestRoundTrip(String encryptionAlgorithm, String requestedAlgorithm) {
        // 요청마다 임시 RSA 키 쌍을 만들고, 암호화된 본문과 대칭키만 Servlet 경계에 전달한다.
        KeyPair keyPair = cryptoService.generateKeyPair();
        byte[] dataKey = cryptoService.getRandomByte(DATA_KEY_BYTES);
        try {
            Map<String, String> encryptedParameters =
                    encryptRestParameters(keyPair.getPublic(), encryptionAlgorithm, dataKey);
            assertRestAccepted(keyPair, restRequest(encryptedParameters, requestedAlgorithm), encryptionAlgorithm);
        } finally {
            Arrays.fill(dataKey, (byte) 0);
        }
    }

    private HttpServletRequest restRequest(Map<String, String> encryptedParameters, String requestedAlgorithm) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getParameter(CmParam.ENCRYPT_DATA)).thenReturn(encryptedParameters.get(CmParam.ENCRYPT_DATA));
        when(request.getParameter(CmParam.ENC_SYM_KEY)).thenReturn(encryptedParameters.get(CmParam.ENC_SYM_KEY));
        if (encryptedParameters.containsKey(CmParam.ENCRYPT_DATA_MAC)) {
            when(request.getParameter(CmParam.ENCRYPT_DATA_MAC))
                    .thenReturn(encryptedParameters.get(CmParam.ENCRYPT_DATA_MAC));
        }
        if (requestedAlgorithm != null) {
            when(request.getParameter(CmParam.SYM_KEY_ALGO)).thenReturn(requestedAlgorithm);
        }
        return request;
    }

    private void assertRestAccepted(KeyPair keyPair, HttpServletRequest request, String encryptionAlgorithm) {
        Map<String, String> decryptedParameters =
                defaultHttpDataCryptoService.decryptParameter(request, keyPair.getPrivate());
        CmKeyBundle keyBundle = requestKeyBundle(request);
        try {
            // 원래 파라미터 전체와 요청에 재사용하도록 저장한 키 번들의 모드를 확인한다.
            assertThat(decryptedParameters).isEqualTo(REST_PARAMETERS);
            assertThat(keyBundle.getAlgo()).isEqualTo(encryptionAlgorithm);
        } finally {
            keyBundle.destroy();
        }
    }

    private void assertRestAuthenticationFailure(
            KeyPair keyPair, HttpServletRequest request, CmErrorCode expectedError) {
        CmException exception = assertThrows(
                CmException.class, () -> defaultHttpDataCryptoService.decryptParameter(request, keyPair.getPrivate()));
        // 키를 정상 해제한 뒤 인증 단계에서 실패했는지 확인하고 요청에 저장된 임시 키를 정리한다.
        CmKeyBundle keyBundle = requestKeyBundle(request);
        try {
            assertThat(exception.getErrorId()).isEqualTo(expectedError.getErrorId());
        } finally {
            keyBundle.destroy();
        }
    }

    private CmKeyBundle requestKeyBundle(HttpServletRequest request) {
        ArgumentCaptor<CmKeyBundle> keyBundleCaptor = ArgumentCaptor.forClass(CmKeyBundle.class);
        verify(request).setAttribute(eq(CmParam.SYM_KEY), keyBundleCaptor.capture());
        return keyBundleCaptor.getValue();
    }

    private Map<String, String> encryptRestParameters(PublicKey publicKey, String encryptionAlgorithm, byte[] dataKey) {
        // 테스트 대칭키로 실제 인증 암호문을 만들고, 서버 공개키로 대칭키를 암호화한다.
        MsgEncrypt msgEncrypt = MsgEncrypt.builder(cryptoService)
                .paramStringMap(REST_PARAMETERS)
                .blockAlgo(encryptionAlgorithm)
                .dataKey(dataKey)
                .publicKey(publicKey)
                .build();
        try {
            return msgEncrypt.encrypt();
        } finally {
            msgEncrypt.clear();
        }
    }

    private String encryptGraphQlRequest(String requestBody, PublicKey publicKey, byte[] dataKey) {
        MsgEncrypt msgEncrypt = MsgEncrypt.builder(cryptoService)
                .source(requestBody)
                .blockAlgo(CryptoEnum.BLOCK_AES_GCM_NOPAD)
                .encoding(EncodeType.BASE64)
                .publicKey(publicKey)
                .dataKey(dataKey)
                .build();
        try {
            // GraphQL 클라이언트 계약대로 암호문과 암호화된 대칭키를 variables.encData로 보낸다.
            return JsonUtil.objectToString(Map.of(
                    "operationName", "requestByEncrypt",
                    "query", "query requestByEncrypt{result: requestByEncrypt}",
                    "variables", Map.of("encData", msgEncrypt.encrypt())));
        } finally {
            msgEncrypt.clear();
        }
    }

    private String restMac(String encryptedData, byte[] dataKey) {
        // REST 형식과 동일하게 인코딩된 암호문 전체를 HMAC으로 인증한다.
        CryptoParam cryptoParam = CryptoParam.builder()
                .algo(CryptoEnum.MAC_SHA256)
                .msg(encryptedData)
                .keyBytes(dataKey.clone())
                .build();
        CryptoResult cryptoResult = null;
        try {
            cryptoResult = cryptoService.getMACHash(cryptoParam);
            return cryptoResult.toStr(EncodeType.BASE64URL);
        } finally {
            cryptoParam.clear();
            if (cryptoResult != null) {
                cryptoResult.clear();
            }
        }
    }
}
