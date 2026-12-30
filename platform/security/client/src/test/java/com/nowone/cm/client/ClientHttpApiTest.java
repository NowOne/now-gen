package com.nowone.cm.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.constant.CmParam;
import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.web.http.client.HttpUrlConnService.Result;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class ClientHttpApiTest extends ClientApiContractFixture {

    /** 명명 설정으로 로그인하면 해당 클라이언트 ID와 암호화된 비밀번호가 전송된다. */
    @Test
    void test_apiLogin() {
        Map<String, String> fields = call(
                LOGIN,
                RequestParam.builder().configName("test").userId(USER).pwChars(PASSWORD.toCharArray()),
                NAMED_ID);
        assertPassword(fields);
    }

    /** 인증서 식별자를 보내면 유형과 사이트를 유지하고 식별자 자체는 암호화한다. */
    @Test
    void test_alkApiLogin() {
        Map<String, String> fields =
                call(LOGIN, RequestParam.builder().alk(ALK_ID.toCharArray(), "GPKI", "normal"), CLIENT_ID);
        assertAlk(fields);
    }

    /** 공백과 더하기 기호를 포함한 인가 코드를 보존하고 발급 응답을 돌려준다. */
    @Test
    void test_tokenByCode() {
        assertThat(call(TOKEN, RequestParam.builder().authCode(CODE), CLIENT_ID))
                .containsEntry(CmParam.AUTH_CODE, CODE);
    }

    /** 검사 대상 토큰을 보존하고 복호화된 유효성 응답을 돌려준다. */
    @Test
    void test_checkToken() {
        assertThat(call(CHECK_TOKEN, RequestParam.builder().param(CmParam.TOKEN, TOKEN_VALUE), CLIENT_ID))
                .containsEntry(CmParam.TOKEN, TOKEN_VALUE);
    }

    /** 본문 또는 IV가 없거나 구분자가 중복된 암호화 응답은 수신 오류로 처리한다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {":nonce", "cipher:", "cipher:nonce:extra"})
    void rejectsMalformedEncryptedResponse(String payload) {
        ClientHttpApi api = ClientHttpApi.builder().cryptoService(cryptoService).build();
        assertThatThrownBy(() ->
                        api.decryptData(payload, new byte[32], CryptoEnum.BLOCK_ARIA_GCM_NOPAD, EncodeType.BASE64URL))
                .isInstanceOfSatisfying(
                        CmException.class,
                        error -> assertThat(error.getErrorId()).isEqualTo(CmErrorCode.CRYPTO_ERROR.getErrorId()));
    }

    private Map<String, String> call(String path, RequestParam.Builder request, String clientId) {
        ClientHttpApi api = ClientHttpApi.builder()
                .cryptoService(cryptoService)
                .config(config(CLIENT_ID, true))
                .config("test", config(NAMED_ID, true))
                .build();
        Result result = api.call(request.requestUrl(path).build());
        assertThat(result.getHttpStatusCode()).isEqualTo(200);
        assertThat(result.getContent()).isEqualTo(response(path));
        assertThat(requests()).hasSize(1);
        return assertRequest(requests().getFirst(), path, clientId, true);
    }
}
