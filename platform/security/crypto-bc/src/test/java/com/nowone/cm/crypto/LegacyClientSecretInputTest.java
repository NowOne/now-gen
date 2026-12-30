package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.nowone.cm.crypto.constant.CryptoEnum.BlockType;
import com.nowone.cm.crypto.key.impl.SecretInitKeyService;
import com.nowone.cm.crypto.service.PortableKeyCryptor;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultPortableKeyCryptor;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.util.Arrays;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** 외부 설정이나 저장 데이터를 읽지 않고 BC의 기존 휴대 입력 계약을 확인한다. */
class LegacyClientSecretInputTest {

    private final BouncyCastleCryptoService bouncyCastleCryptoService = new BouncyCastleCryptoService();

    @Test
    void adminAriaGcmIssueRoundTripsWithEmbeddedOrSeparateIv() {
        // 관리 서버와 같은 조립으로 발급 결과의 구조 및 복원 결과를 확인한다.
        byte[] expected = bouncyCastleCryptoService.getRandomByte(32);
        try {
            PortableKeyCryptor portableKeyCryptor = portableCryptor(BlockType.ARIA_GCM_NOPAD, "configured-test-seed");
            String issued = portableKeyCryptor.encode(expected.clone());
            int ivSeparator = issued.indexOf(':');
            assertTrue(ivSeparator > 0 && issued.indexOf(':', ivSeparator + 1) < 0, "발급 결과는 IV 필드 하나를 포함한다.");
            assertTrue(issued.substring(0, ivSeparator).split("\\.", -1).length == 2, "발급 본문은 두 조각을 포함한다.");
            assertRestored(portableKeyCryptor, issued, null, expected);
            assertRestored(
                    portableKeyCryptor, issued.substring(0, ivSeparator), issued.substring(ivSeparator + 1), expected);
        } catch (RuntimeException e) {
            fail("관리 서버 조립의 합성 발급 또는 복원 실패");
        } finally {
            ClrUtil.clear(expected);
        }
    }

    @Test
    void legacyAriaCbcRetainsConfiguredSeparateAndEmbeddedIvCalls() {
        // 기존 CBC는 짧은 비-16진수 IV 텍스트도 사용한다. 본문·IV의 공백 및 대소문자 처리를 유지한다.
        String iv = "iv-for-test!";
        byte[] expected = bouncyCastleCryptoService.getRandomByte(32);
        try {
            SecretInitKeyService configured =
                    new SecretInitKeyService(bouncyCastleCryptoService, iv, BlockType.ARIA_CBC_PKCS5);
            String body = configured.encrypt(expected.clone(), "01".repeat(16) + "=" + iv);
            String paddedBody = " \t" + body.toUpperCase(Locale.ROOT).replace(".", " \t. \t") + "\t ";
            PortableKeyCryptor portableKeyCryptor =
                    new DefaultPortableKeyCryptor(bouncyCastleCryptoService, configured);
            assertRestored(portableKeyCryptor, paddedBody, null, expected);

            // 명시적 IV는 구성된 기본값 대신 사용한다. SDK의 직접 호출도 두 호출 형태를 유지한다.
            SecretInitKeyService other =
                    new SecretInitKeyService(bouncyCastleCryptoService, "other-test-seed", BlockType.ARIA_CBC_PKCS5);
            PortableKeyCryptor otherPortableKeyCryptor =
                    new DefaultPortableKeyCryptor(bouncyCastleCryptoService, other);
            assertRestored(otherPortableKeyCryptor, paddedBody, " \t" + iv + "\t ", expected);
            assertRestored(otherPortableKeyCryptor, paddedBody + ": \t" + iv + "\t ", null, expected);
            assertBytesMatch(configured.decrypt(paddedBody), expected);
            assertBytesMatch(other.decrypt(paddedBody + ":" + iv), expected);
        } catch (RuntimeException e) {
            fail("레거시 CBC의 합성 발급 또는 복원 실패");
        } finally {
            ClrUtil.clear(expected);
        }
    }

    @Test
    void preservesIvTextThatLegacyHashingTrimsToEmpty() {
        // 구분자 뒤에 문자가 하나도 없는 입력과 달리, 기존 서비스는 공백 IV 텍스트를 해시할 수 있다.
        String iv = " \t ";
        byte[] expected = new byte[16];
        try {
            SecretInitKeyService secretInitKeyService =
                    new SecretInitKeyService(bouncyCastleCryptoService, iv, BlockType.ARIA_CBC_PKCS5);
            String body = secretInitKeyService.encrypt(expected.clone(), "01".repeat(16) + "=" + iv);
            PortableKeyCryptor portableKeyCryptor =
                    new DefaultPortableKeyCryptor(bouncyCastleCryptoService, secretInitKeyService);
            assertRestored(portableKeyCryptor, body, null, expected);
            assertRestored(portableKeyCryptor, body, iv, expected);
            assertRestored(portableKeyCryptor, body + ":" + iv, null, expected);
        } catch (RuntimeException e) {
            fail("공백 IV 텍스트를 사용한 합성 입력 복원 실패");
        } finally {
            ClrUtil.clear(expected);
        }
    }

    @Test
    void rejectsIncompleteOrMalformedLegacyStructureWithoutInputData() {
        try {
            PortableKeyCryptor portableKeyCryptor = portableCryptor(BlockType.ARIA_GCM_NOPAD, "configured-test-seed");
            String issued = portableKeyCryptor.encode(new byte[32]);
            int dot = issued.indexOf('.');
            int colon = issued.indexOf(':');
            String body = issued.substring(0, colon);
            String iv = issued.substring(colon + 1);

            // 필수 조각·구분자·완전한 Hex 바이트가 누락된 입력, 잘못된 문자 및 여분의 필드를 거부한다.
            assertSafeCryptoError(portableKeyCryptor, null, iv);
            assertSafeCryptoError(portableKeyCryptor, " \t", null);
            assertSafeCryptoError(portableKeyCryptor, body.substring(0, dot), iv);
            assertSafeCryptoError(portableKeyCryptor, body.substring(0, dot + 1), iv);
            assertSafeCryptoError(portableKeyCryptor, body.substring(0, 10) + body.substring(dot), iv);
            assertSafeCryptoError(portableKeyCryptor, body.substring(0, dot + 7), iv);
            assertSafeCryptoError(portableKeyCryptor, body.substring(0, body.length() - 1), iv);
            assertSafeCryptoError(portableKeyCryptor, "z" + body.substring(1), iv);
            assertSafeCryptoError(portableKeyCryptor, body + ".", iv);
            assertSafeCryptoError(portableKeyCryptor, body + ":", null);
            assertSafeCryptoError(portableKeyCryptor, body, "");
            assertSafeCryptoError(portableKeyCryptor, issued, iv);
            assertSafeCryptoError(portableKeyCryptor, issued + ":", null);

            // Hex 문법을 충족해도 태그보다 짧은 입력은 BC GCM에서 실패하며 같은 공통 오류를 반환한다.
            assertSafeCryptoError(portableKeyCryptor, body.substring(0, dot + 9), iv);
        } catch (RuntimeException e) {
            fail("형식 오류 검사용 합성 발급에 실패했다.");
        }
    }

    @Test
    void injectedSubclassKeepsItsOwnInputGrammar() {
        // 공개 생성자에 주입된 파생 구현체에 기본 구현체의 Hex 구조를 강제하지 않는다.
        SecretInitKeyService custom = new SecretInitKeyService() {
            @Override
            public byte[] decrypt(String value) {
                return new byte[] {(byte) ("custom format:custom argument".equals(value) ? 1 : 0)};
            }
        };
        PortableKeyCryptor portableKeyCryptor = new DefaultPortableKeyCryptor(bouncyCastleCryptoService, custom);
        assertRestored(portableKeyCryptor, "custom format", "custom argument", new byte[] {1});
    }

    private PortableKeyCryptor portableCryptor(BlockType blockType, String configuredIv) {
        SecretInitKeyService secretInitKeyService =
                new SecretInitKeyService(bouncyCastleCryptoService, configuredIv, blockType);
        return new DefaultPortableKeyCryptor(bouncyCastleCryptoService, secretInitKeyService);
    }

    private static void assertRestored(PortableKeyCryptor portableKeyCryptor, String body, String iv, byte[] expected) {
        assertBytesMatch(portableKeyCryptor.decode(body, iv), expected);
    }

    private static void assertBytesMatch(byte[] actual, byte[] expected) {
        try {
            // 실패 진단에도 합성 원문과 복호 결과를 직접 출력하지 않는다.
            assertTrue(Arrays.equals(actual, expected), "합성 원문과 결과가 일치해야 한다.");
        } finally {
            ClrUtil.clear(actual);
        }
    }

    private static void assertSafeCryptoError(PortableKeyCryptor portableKeyCryptor, String body, String iv) {
        try {
            ClrUtil.clear(portableKeyCryptor.decode(body, iv));
            fail("불완전한 휴대 입력이 허용되었다.");
        } catch (CmException e) {
            assertTrue(CmErrorCode.CRYPTO_ERROR.getErrorId().equals(e.getErrorId()), "공통 암호 오류 코드가 필요하다.");
            assertTrue(CmErrorCode.CRYPTO_ERROR.getMsgId().equals(e.getMsgId()), "공통 암호 메시지 ID가 필요하다.");
            assertTrue(e.getMessage() == null && e.getCause() == null, "원문 메시지나 원인 예외를 전달하면 안 된다.");
            assertTrue(e.getMsgArgs() == null && e.getDataMap().isEmpty(), "입력이 포함될 추가 데이터가 없어야 한다.");
            assertFalse(e.getSuppressed().length > 0, "숨겨진 원인도 전달하면 안 된다.");
        } catch (RuntimeException e) {
            fail("휴대 입력 오류가 공통 암호 오류로 변환되지 않았다.");
        }
    }
}
