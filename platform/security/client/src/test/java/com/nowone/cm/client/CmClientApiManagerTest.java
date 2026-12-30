package com.nowone.cm.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.crypto.service.CryptoService;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

@Execution(ExecutionMode.SAME_THREAD)
class CmClientApiManagerTest extends ClientApiContractFixture {
    private final CmClientApiManager manager = CmClientApiManager.getInstance();
    private Map<String, ApiConfig> originalConfigs;
    private ClientHttpApi originalClient;
    private boolean originalInitialized;
    private CryptoService originalCryptoService;

    @BeforeEach
    void configureManager() {
        originalConfigs = manager.configMap;
        originalClient = manager.clientHttpApi;
        originalInitialized = manager.initialized;
        originalCryptoService = manager.cryptoService;
        manager.configMap = new HashMap<>();
        manager.initialized = false;
        manager.cryptoService = cryptoService;

        ApiConfig config = config(CLIENT_ID, true);
        config.changeSignKey("test-sign", "PS256", config.getPublicKey());
        manager.setConfig(config);
        manager.setConfig("bootstrap", config(NAMED_ID, false));
        manager.init();
    }

    @AfterEach
    void restoreManager() {
        manager.configMap = originalConfigs;
        manager.clientHttpApi = originalClient;
        manager.initialized = originalInitialized;
        manager.cryptoService = originalCryptoService;
    }

    /** 기본 설정으로 로그인할 때 매니저는 암호화된 비밀번호와 로그인 응답을 전달한다. */
    @Test
    void test_apiLogin() {
        assertPassword(call(LOGIN, RequestParam.builder().userId(USER).pwChars(PASSWORD.toCharArray())));
    }

    /** 매니저를 거쳐도 인증서 유형과 사이트가 유지되며 식별자가 암호화된다. */
    @Test
    void test_apiAlkLogin() {
        assertAlk(call(LOGIN, RequestParam.builder().alk(ALK_ID.toCharArray(), "GPKI", "normal")));
    }

    /** 매니저는 인가 코드를 그대로 보내고 발급 응답을 반환한다. */
    @Test
    void test_tokenByCode() {
        assertThat(call(TOKEN, RequestParam.builder().authCode(CODE))).containsEntry(CmParam.AUTH_CODE, CODE);
    }

    /** 매니저는 검사 대상 토큰을 그대로 보내고 복호화된 유효성 응답을 반환한다. */
    @Test
    void test_checkToken() {
        assertThat(call(CHECK_TOKEN, RequestParam.builder().param(CmParam.TOKEN, TOKEN_VALUE)))
                .containsEntry(CmParam.TOKEN, TOKEN_VALUE);
    }

    /** 키가 없는 명명 설정은 평문 키 조회 후 같은 설정으로 암호화 요청을 보낸다. */
    @Test
    void test_publicKey() {
        RequestParam request = RequestParam.builder()
                .configName("bootstrap")
                .requestUrl(PUBLIC_KEY)
                .build();

        assertThat(manager.call(request)).isEqualTo(publicKeyResponse());
        List<Request> calls = requests();
        assertThat(calls).hasSize(2);
        assertRequest(calls.getFirst(), PUBLIC_KEY, NAMED_ID, false);
        assertRequest(calls.getLast(), PUBLIC_KEY, NAMED_ID, true);
    }

    private Map<String, String> call(String path, RequestParam.Builder request) {
        assertThat(manager.call(request.requestUrl(path).build())).isEqualTo(response(path));
        assertThat(requests()).hasSize(1);
        return assertRequest(requests().getFirst(), path, CLIENT_ID, true);
    }
}
