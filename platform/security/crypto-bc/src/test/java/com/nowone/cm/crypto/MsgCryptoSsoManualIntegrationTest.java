package com.nowone.cm.crypto;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.Strictness;
import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.key.impl.PropertyStaticKey;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.msg.MsgEncrypt;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultKeyPairCryptor;
import com.nowone.cm.crypto.service.impl.DefaultMsgCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.HttpHeaderUtil;
import com.nowone.cm.util.json.JsonUtil;
import com.nowone.cm.web.http.client.ClientRequest;
import com.nowone.cm.web.http.client.HttpUrlConnService;
import com.nowone.cm.web.http.client.HttpUrlConnService.Result;
import java.io.IOException;
import java.security.KeyPair;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

/**
 * 별도 승인된 검증 환경 전용 SSO 검사. 일반 test에서는 클래스 파일 자체를 제외한다.
 * 리포지터리 키·자격증명을 사용하지 않으며 환경 설정 누락은 skip이 아닌 실패다.
 */
class MsgCryptoSsoManualIntegrationTest {

    private static final String FAILURE = "수동 SSO 검증 실패";
    private static final Gson STRICT_JSON =
            new GsonBuilder().setStrictness(Strictness.STRICT).create();
    private static final String[] COMMON_SETTINGS = {
        "NOW_CRYPTO_SSO_BASE_URL",
        "NOW_CRYPTO_SSO_CLIENT_ID",
        "NOW_CRYPTO_SSO_CLIENT_SECRET",
        "NOW_CRYPTO_SSO_INIT_KEY",
        "NOW_CRYPTO_SSO_ENCRYPTED_STATIC_KEY",
        "NOW_CRYPTO_SSO_ENCRYPTED_PRIVATE_KEY",
        "NOW_CRYPTO_SSO_PUBLIC_KEY"
    };
    private static final String[] TOKEN_SETTINGS = {"NOW_CRYPTO_SSO_AUTH_CODE", "NOW_CRYPTO_SSO_CORP_ID"};

    /** 실제 클라이언트 대신 네트워크 없는 응답 대역을 주입하기 위한 테스트 전용 계약이다. */
    @FunctionalInterface
    interface SsoTransport {
        /**
         * 준비된 요청을 한 번 전달하고 HTTP 결과를 반환한다.
         * @param request 검증된 설정으로 준비한 요청
         * @return 상태와 응답 본문
         * @throws IOException 통신 실패; 상위 검증 경계에서 원문과 cause를 제거한다
         */
        Result call(ClientRequest request) throws IOException;
    }

    /** 설정 확인은 transport 호출보다 항상 먼저 수행한다. 응답 값은 진단에 넣지 않는다. */
    static void exchange(
            Map<String, String> settings,
            String[] required,
            ClientRequest request,
            SsoTransport ssoTransport,
            Predicate<String> decryptedResponseMatches) {
        requireSettings(settings, required);
        try {
            Result result = ssoTransport.call(request);
            if (result == null
                    || result.getHttpStatusCode() < 200
                    || result.getHttpStatusCode() >= 300
                    || result.getContent() == null
                    || result.getContent().isBlank()) {
                throw new IllegalStateException(FAILURE);
            }
            Map<String, String> response = JsonUtil.toStringMap(result.getContent());
            String encrypted = response == null ? null : response.get("enc_d_a");
            if (encrypted == null || encrypted.isBlank() || !decryptedResponseMatches.test(encrypted)) {
                throw new IllegalStateException(FAILURE);
            }
        } catch (IOException | RuntimeException ignored) {
            // URL·본문·암호 예외의 cause까지 보고서에 남기지 않는 의도적인 중앙 경계다.
            throw new IllegalStateException(FAILURE);
        }
    }

    /** 동의 및 각 경로의 필수 환경을 검사한다. 기본값이나 fixture 폴백은 없다. */
    private static void requireSettings(Map<String, String> settings, String[] required) {
        if (!"true".equals(settings.get("NOW_CRYPTO_SSO_OPT_IN"))) {
            throw new IllegalStateException(FAILURE);
        }
        for (String name : required) {
            String value = settings.get(name);
            if (value == null || value.isBlank()) {
                throw new IllegalStateException(FAILURE);
            }
        }
    }

    /**
     * 사전 정의한 일회성 통제 fixture 전체와 복호 JSON 전체를 비교하는 검증기를 만든다.
     * 동적 응답의 기대 fixture가 없으면 실행하지 않으며 서버의 성공 필드를 추정하지 않는다.
     * 기대 자료의 존재·문법·객체 형태는 검증기 생성 시 확인하므로 통신보다 먼저 실패한다.
     */
    static Predicate<String> expectedResponseValidator(Map<String, String> settings, String expectedSetting) {
        requireSettings(settings, new String[] {expectedSetting});
        JsonObject expected = parseResponseObject(settings.get(expectedSetting));
        return actual -> expected.equals(parseResponseObject(actual));
    }

    /** 엄격한 JSON 문법의 비어 있지 않은 단일 객체만 허용하며 파싱 원문·cause는 전파하지 않는다. */
    private static JsonObject parseResponseObject(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(FAILURE);
        }
        try {
            // String 입력의 fromJson은 문서 전체 소비도 확인하므로 후행 토큰을 허용하지 않는다.
            JsonElement parsed = STRICT_JSON.fromJson(value, JsonElement.class);
            if (parsed == null
                    || !parsed.isJsonObject()
                    || parsed.getAsJsonObject().size() == 0) {
                throw new IllegalStateException(FAILURE);
            }
            return parsed.getAsJsonObject();
        } catch (RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        }
    }

    /** 사용자 ID와 비밀번호도 별도로 발급받아 암호화 로그인 요청을 검사한다. */
    @Test
    void test_apiLogin() {
        runManual(
                "login",
                new String[] {"NOW_CRYPTO_SSO_USER_ID", "NOW_CRYPTO_SSO_USER_PW"},
                "NOW_CRYPTO_SSO_EXPECTED_LOGIN_JSON");
    }

    /** 일회성 인증 코드는 환경에서만 받는다. */
    @Test
    void test_tokenByCode() {
        runManual("token", TOKEN_SETTINGS, "NOW_CRYPTO_SSO_EXPECTED_TOKEN_JSON");
    }

    /**
     * 암호화 완료 후 outer map에 회사 식별자를 추가하는 기존 token 프로토콜을 보존한다.
     * 회사 식별자는 client_id와 별개이며 기본값 없이 token 경로에서만 요구한다.
     * 일반 검사는 동일 요청 생성 경로에 fake transport를 전달한다.
     */
    static void exchangeToken(
            Map<String, String> settings,
            Map<String, String> encrypted,
            SsoTransport ssoTransport,
            Predicate<String> decryptedResponseMatches) {
        requireSettings(settings, COMMON_SETTINGS);
        requireSettings(settings, TOKEN_SETTINGS);
        expectedResponseValidator(settings, "NOW_CRYPTO_SSO_EXPECTED_TOKEN_JSON");
        try {
            encrypted.put(CmParam.CORP_ID, settings.get("NOW_CRYPTO_SSO_CORP_ID"));
            String baseUrl = settings.get("NOW_CRYPTO_SSO_BASE_URL").replaceAll("/+$", "");
            ClientRequest request = ClientRequest.builder()
                    .url(baseUrl + "/api/sso/token")
                    .method("POST")
                    .contentType("application/x-www-form-urlencoded")
                    .paramMap(encrypted)
                    .build();
            exchange(settings, TOKEN_SETTINGS, request, ssoTransport, decryptedResponseMatches);
        } catch (RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        }
    }

    /** 별도 검증 환경에서 발급한 토큰으로만 확인한다. */
    @Test
    void test_checkToken() {
        runManual("checktoken", new String[] {"NOW_CRYPTO_SSO_TOKEN"}, "NOW_CRYPTO_SSO_EXPECTED_CHECKTOKEN_JSON");
    }

    /** 설정 검증 후에만 키 준비와 실제 HTTP 어댑터 생성을 허용한다. */
    private void runManual(String operation, String[] operationSettings, String expectedSetting) {
        Map<String, String> settings = System.getenv();
        requireSettings(settings, COMMON_SETTINGS);
        requireSettings(settings, operationSettings);
        Predicate<String> expectedResponseMatches = expectedResponseValidator(settings, expectedSetting);
        byte[] dataKey = null;
        try {
            BouncyCastleCryptoService bouncyCastleCryptoService = new BouncyCastleCryptoService();
            StaticKey staticKey = new PropertyStaticKey(
                    CryptoEnum.BLOCK_ARIA_CBC_PKCS5,
                    new SecretInitKeyService(
                                    bouncyCastleCryptoService,
                                    settings.get("NOW_CRYPTO_SSO_INIT_KEY"),
                                    CryptoEnum.BlockType.ARIA_CBC_PKCS5)
                            .decrypt(settings.get("NOW_CRYPTO_SSO_ENCRYPTED_STATIC_KEY")));
            KeyPair keyPair = new DefaultKeyPairCryptor(
                            new DefaultStaticKeyCryptor(bouncyCastleCryptoService, staticKey))
                    .toKeyPair(
                            settings.get("NOW_CRYPTO_SSO_PUBLIC_KEY"),
                            settings.get("NOW_CRYPTO_SSO_ENCRYPTED_PRIVATE_KEY"));
            CryptoResult keyResult = bouncyCastleCryptoService.getEncryptKey();
            try {
                // getResult()는 getResult(true)를 통해 소유 사본을 반환하므로 clear와 별개다.
                dataKey = keyResult.getResult();
            } finally {
                keyResult.clear();
            }
            Map<String, String> data = new HashMap<>();
            Map<String, String> headers = new HashMap<>();
            if ("login".equals(operation)) {
                data.put("user_id", settings.get("NOW_CRYPTO_SSO_USER_ID"));
                CryptoParam passwordParam = CryptoParam.builder()
                        .algo(CryptoEnum.BLOCK_AES_CBC_PKCS5)
                        .msg(settings.get("NOW_CRYPTO_SSO_USER_PW"))
                        .msgEncode(EncodeType.NONE)
                        .keyBytes(dataKey.clone())
                        .useIvFromKey(true)
                        .build();
                CryptoResult passwordResult = null;
                try {
                    passwordResult = bouncyCastleCryptoService.encrypt(passwordParam);
                    data.put("pw_enc", passwordResult.toStr(EncodeType.BASE64URL));
                } finally {
                    passwordParam.clear();
                    if (passwordResult != null) passwordResult.clear();
                }
                headers.put(
                        "Authorization",
                        "Basic "
                                + HttpHeaderUtil.toAuthBasic(
                                        settings.get("NOW_CRYPTO_SSO_CLIENT_ID"),
                                        settings.get("NOW_CRYPTO_SSO_CLIENT_SECRET")));
            } else {
                data.put("client_id", settings.get("NOW_CRYPTO_SSO_CLIENT_ID"));
                data.put("client_secret", settings.get("NOW_CRYPTO_SSO_CLIENT_SECRET"));
                data.put(
                        "token".equals(operation) ? "code" : "token",
                        settings.get("token".equals(operation) ? "NOW_CRYPTO_SSO_AUTH_CODE" : "NOW_CRYPTO_SSO_TOKEN"));
            }
            Map<String, String> encrypted;
            MsgEncrypt msgEncrypt = new DefaultMsgCryptoService(bouncyCastleCryptoService)
                    .msgEncrypt(data, dataKey.clone(), keyPair.getPublic(), true, true);
            try {
                encrypted = msgEncrypt.encrypt();
            } finally {
                msgEncrypt.clear();
            }
            byte[] responseKey = dataKey;
            Predicate<String> decryptedResponseMatches = value -> {
                CryptoParam responseParam = CryptoParam.builder()
                        .algo(CryptoEnum.BLOCK_ARIA_CBC_PKCS5)
                        .encMsg(value)
                        .encMsgEncode(EncodeType.BASE64URL)
                        .keyBytes(responseKey.clone())
                        .useIvFromKey("checktoken".equals(operation))
                        .build();
                CryptoResult responseResult = null;
                try {
                    responseResult = bouncyCastleCryptoService.decrypt(responseParam);
                    return expectedResponseMatches.test(responseResult.toStr(EncodeType.NONE));
                } finally {
                    responseParam.clear();
                    if (responseResult != null) responseResult.clear();
                }
            };
            if ("token".equals(operation)) {
                exchangeToken(settings, encrypted, new HttpUrlConnService()::call, decryptedResponseMatches);
            } else {
                String baseUrl = settings.get("NOW_CRYPTO_SSO_BASE_URL").replaceAll("/+$", "");
                ClientRequest request = ClientRequest.builder()
                        .url(baseUrl + "/api/sso/" + operation)
                        .method("POST")
                        .contentType("application/x-www-form-urlencoded")
                        .paramMap(encrypted)
                        .headerMap(headers)
                        .build();
                exchange(settings, COMMON_SETTINGS, request, new HttpUrlConnService()::call, decryptedResponseMatches);
            }
        } catch (RuntimeException ignored) {
            throw new IllegalStateException(FAILURE);
        } finally {
            if (dataKey != null) {
                Arrays.fill(dataKey, (byte) 0);
            }
        }
    }
}
