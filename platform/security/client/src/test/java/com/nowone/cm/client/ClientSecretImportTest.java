package com.nowone.cm.client;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.Base64Util;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 실제 SDK 설정 적용 경계만 검사한다. HTTP 초기화나 운영 설정은 사용하지 않는다. */
class ClientSecretImportTest {

    private static final String CONFIG_NAME = "synthetic-config";
    private static final String CONFIGURED_IV = "synthetic configured IV";
    private static final String DIRECT_SECRET = "synthetic explicit direct value";

    @TempDir
    Path tempDirectory;

    @Test
    void installsDirectSecretWithoutAttemptingImport() {
        // 보호 입력이 선택되지 않았다면 기존의 명시적 평문 설정을 그대로 사용한다.
        AbstractClientApiManager clientApiManager = new AbstractClientApiManager() {
            @Override
            protected String decryptoSecret(String yeksthash, String bdskisv) {
                return fail("평문 설정에서 보호 입력을 복호화하면 안 된다.");
            }
        };
        ApiConfig directConfig = directConfig();
        clientApiManager.setConfig(CONFIG_NAME, directConfig);
        assertTrue(clientApiManager.configMap.get(CONFIG_NAME) == directConfig, "명시적 평문 설정을 유지해야 한다.");
    }

    @Test
    void installsInlineCbcUsingConfiguredIv() {
        // 설정된 IV를 기존 CBC 복호화에 전달하며, 복호화가 끝난 뒤에만 설정을 교체한다.
        AbstractClientApiManager clientApiManager = managerWithExistingConfig();
        byte[] expected = new byte[] {1, 2, 3};
        String body = legacyCbcBody(clientApiManager, expected, CONFIGURED_IV);
        installAndAssertSecret(
                clientApiManager, protectedConfig(body, CONFIGURED_IV).build(), expected);
    }

    @Test
    void prefersSelectedFileAndItsEmbeddedIv() throws IOException {
        // 두 입력 모두 유효하더라도 파일이 우선하며, 파일 본문에 포함된 IV가 설정값보다 우선한다.
        AbstractClientApiManager clientApiManager = managerWithExistingConfig();
        byte[] expected = new byte[] {4, 5, 6};
        String embeddedIv = "synthetic embedded IV";
        String fromFile = legacyCbcBody(clientApiManager, expected, embeddedIv) + ":" + embeddedIv;
        String inline = legacyCbcBody(clientApiManager, new byte[] {7, 8, 9}, CONFIGURED_IV);
        Path selectedFile = writeFile("selected.properties", ApiConfigConst.YEKST_HASH + "=" + fromFile);
        ApiConfig imported = protectedConfig(inline, CONFIGURED_IV)
                .prop(ApiConfigConst.CLIENT_INFO_PATH, selectedFile.toString())
                .build();
        installAndAssertSecret(clientApiManager, imported, expected);
    }

    @Test
    void failedSelectedFileDoesNotFallBackToValidInlineOrDirectSecret() throws IOException {
        // 읽기 실패, 필수 항목 누락·공백, 깨진 Properties 문법 모두 기존 설정을 보존해야 한다.
        AbstractClientApiManager clientApiManager = managerWithExistingConfig();
        String inline = legacyCbcBody(clientApiManager, new byte[] {1}, CONFIGURED_IV);
        Path missing = tempDirectory.resolve("absent.properties");
        Path noValue = writeFile("no-value.properties", "other.property=synthetic");
        Path blank = writeFile("blank.properties", ApiConfigConst.YEKST_HASH + "= \t");
        Path malformed = writeFile("malformed.properties", ApiConfigConst.YEKST_HASH + "=\\uZZZZ");
        Path undecodable = writeFile("undecodable.properties", ApiConfigConst.YEKST_HASH + "=broken");
        for (Path path : new Path[] {missing, noValue, blank, malformed, undecodable}) {
            ApiConfig imported = protectedConfig(inline, CONFIGURED_IV)
                    .prop(ApiConfigConst.CLIENT_INFO_PATH, path.toString())
                    .build();
            assertRejectedWithoutReplacingConfig(clientApiManager, imported);
        }
    }

    @Test
    void failedInlineDoesNotFallBackToDirectSecret() {
        // 정상 본문이더라도 필요한 옵션이 누락되거나, 본문 구조가 깨진 경우 가져오기를 중단한다.
        AbstractClientApiManager clientApiManager = managerWithExistingConfig();
        String body = legacyCbcBody(clientApiManager, new byte[] {1}, CONFIGURED_IV);
        assertRejectedWithoutReplacingConfig(
                clientApiManager, protectedConfig(body, null).build());
        assertRejectedWithoutReplacingConfig(
                clientApiManager,
                protectedConfig(body + ":" + CONFIGURED_IV, null).build());
        assertRejectedWithoutReplacingConfig(
                clientApiManager, protectedConfig(body + ":", CONFIGURED_IV).build());
        assertRejectedWithoutReplacingConfig(
                clientApiManager, protectedConfig(body + ".", CONFIGURED_IV).build());
        assertRejectedWithoutReplacingConfig(
                clientApiManager,
                protectedConfig(body.substring(0, body.length() - 1), CONFIGURED_IV)
                        .build());
    }

    @Test
    void stripsDecoderFailureDiagnosticsAndKeepsExistingConfig() {
        // 대역이 민감 데이터가 든 예외를 반환해도 경계에는 코드와 메시지 ID만 남긴다.
        AbstractClientApiManager clientApiManager = new AbstractClientApiManager() {
            @Override
            protected String decryptoSecret(String yeksthash, String bdskisv) {
                CmException exception = CmException.builder()
                        .errorCode(CmErrorCode.CRYPTO_ERROR)
                        .message(yeksthash)
                        .msgArgs(new String[] {bdskisv})
                        .data("secret", DIRECT_SECRET)
                        .cause(new IllegalArgumentException(bdskisv))
                        .build();
                exception.addSuppressed(new IllegalStateException(DIRECT_SECRET));
                throw exception;
            }
        };
        clientApiManager.setConfig(CONFIG_NAME, directConfig());
        assertRejectedWithoutReplacingConfig(
                clientApiManager,
                protectedConfig("synthetic protected input", CONFIGURED_IV).build());
    }

    @Test
    void emptyDecodeResultCannotInstallDirectSecret() {
        // ApiConfig.Builder가 빈 복원 결과를 무시해 평문이 선택되는 것을 막는다.
        AbstractClientApiManager clientApiManager = new AbstractClientApiManager() {
            @Override
            protected String decryptoSecret(String yeksthash, String bdskisv) {
                return "";
            }
        };
        clientApiManager.setConfig(CONFIG_NAME, directConfig());
        assertRejectedWithoutReplacingConfig(
                clientApiManager,
                protectedConfig("synthetic protected input", CONFIGURED_IV).build());
    }

    private Path writeFile(String name, String content) throws IOException {
        return Files.writeString(tempDirectory.resolve(name), content);
    }

    private static String legacyCbcBody(AbstractClientApiManager clientApiManager, byte[] plaintext, String iv) {
        try {
            SecretInitKeyService secretInitKeyService =
                    new SecretInitKeyService(clientApiManager.getCryptoService(), iv, BlockType.ARIA_CBC_PKCS5);
            return secretInitKeyService.encrypt(plaintext.clone(), "01".repeat(16) + "=" + iv);
        } catch (RuntimeException e) {
            return fail("합성 레거시 CBC 입력을 만들 수 없다.");
        }
    }

    private static AbstractClientApiManager managerWithExistingConfig() {
        AbstractClientApiManager clientApiManager = new AbstractClientApiManager() {};
        clientApiManager.setConfig(CONFIG_NAME, directConfig());
        return clientApiManager;
    }

    private static ApiConfig directConfig() {
        return ApiConfig.builder()
                .prop(ApiConfigConst.CLIENT_SECRET, DIRECT_SECRET)
                .build();
    }

    private static ApiConfig.Builder protectedConfig(String inline, String iv) {
        return ApiConfig.builder()
                .prop(ApiConfigConst.CLIENT_SECRET, DIRECT_SECRET)
                .prop(ApiConfigConst.CLIENT_ENC_SECRET, inline)
                .prop(ApiConfigConst.CLIENT_SN_BDSKISV, iv);
    }

    private static void installAndAssertSecret(
            AbstractClientApiManager clientApiManager, ApiConfig config, byte[] expected) {
        try {
            clientApiManager.setConfig(CONFIG_NAME, config);
        } catch (RuntimeException e) {
            fail("정상 합성 보호 입력의 설정 적용 실패");
        }
        ApiConfig installed = clientApiManager.configMap.get(CONFIG_NAME);
        assertTrue(Base64Util.toBase64(expected).equals(installed.getClientSecret()), "복원된 합성 결과를 적용해야 한다.");
    }

    private static void assertRejectedWithoutReplacingConfig(
            AbstractClientApiManager clientApiManager, ApiConfig config) {
        ApiConfig previous = clientApiManager.configMap.get(CONFIG_NAME);
        try {
            clientApiManager.setConfig(CONFIG_NAME, config);
            fail("불완전한 보호 입력을 적용하면 안 된다.");
        } catch (CmException e) {
            // 실패 출력에 합성 값도 나타나지 않도록 실제 진단 값 대신 조건만 단언한다.
            assertTrue(CmErrorCode.CRYPTO_ERROR.getErrorId().equals(e.getErrorId()), "공통 암호 오류 코드가 필요하다.");
            assertTrue(CmErrorCode.CRYPTO_ERROR.getMsgId().equals(e.getMsgId()), "공통 암호 메시지 ID가 필요하다.");
            assertTrue(
                    e.getMessage() == null && e.getCause() == null && e.getSuppressed().length == 0,
                    "메시지와 원인 예외를 전달하면 안 된다.");
            assertTrue(
                    e.getMsgArgs() == null
                            && e.getMsgNameId() == null
                            && e.getDataMap().isEmpty(),
                    "진단 인자를 노출하면 안 된다.");
        } catch (RuntimeException e) {
            fail("보호 입력 오류가 공통 암호 오류로 변환되지 않았다.");
        }
        assertTrue(clientApiManager.configMap.get(CONFIG_NAME) == previous, "실패 전에 설치된 설정을 유지해야 한다.");
    }
}
