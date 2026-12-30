package com.nowone.cm.crypto.jaspyt;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.jaspyt.JaspytLegacyCompatibilityTest.SyntheticStaticKey;
import com.nowone.cm.crypto.jasypt.impl.JasyptStringEncryptor;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import java.util.Arrays;
import java.util.HexFormat;
import org.jasypt.encryption.StringEncryptor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.opentest4j.AssertionFailedError;

/** 운영 자료 없이 기존 공개 어댑터의 왕복 및 관찰 가능한 정리 경로만 검증한다. */
class JaspytStringEncryptorTest {

    /** 한글과 보조 평면 문자를 실제 BC의 ARIA-CBC 경로로 왕복해 UTF-8 손실을 확인한다. */
    @Test
    void roundTripsSyntheticUnicode() {
        assertRoundTrip("합성 설정 표본 🔐 / 줄바꿈\n두 번째 줄");
    }

    /** 빈 평문도 CBC 패딩 블록으로 암호화되고 정확히 빈 문자열로 복원되어야 한다. */
    @Test
    void roundTripsEmptyPlaintext() {
        assertRoundTrip("");
    }

    /** 잘못된 HEX를 실제 연결 경로에서 거부하는지만 확인하며 CBC 변조 인증을 주장하지 않는다. */
    @Test
    void rejectsMalformedHex() {
        SyntheticStaticKey syntheticStaticKey = new SyntheticStaticKey(CryptoEnum.BLOCK_ARIA_CBC_PKCS5);
        try {
            StringEncryptor stringEncryptor =
                    new JasyptStringEncryptor(new BouncyCastleCryptoService(), syntheticStaticKey);
            assertThrows(RuntimeException.class, () -> stringEncryptor.decrypt("not-hex!"));
        } finally {
            syntheticStaticKey.clear();
        }
    }

    /**
     * 서비스가 정상 반환한 뒤 공개 파라미터와 결과의 바이트가 지워지는지 암복호 양쪽에서 확인한다.
     * 대역은 정리 seam 전용이며 암호 정확성의 근거로 사용하지 않는다.
     */
    @Test
    void clearsAccessibleParametersAndResultsAfterSuccess() {
        assertCleanup(true, false);
        assertCleanup(false, false);
    }

    /** 서비스 RuntimeException을 그대로 전달해도 finally가 공개 파라미터를 정리하는지 확인한다. */
    @Test
    void clearsAccessibleParametersAfterServiceFailure() {
        assertCleanup(true, true);
        assertCleanup(false, true);
    }

    /** 잘못된 기대값 assertion이 실제 실패함을 정상 assertThrows 안에서 검증하는 대조군이다. */
    @Test
    void detectsWrongExpectedPlaintext() {
        SyntheticStaticKey syntheticStaticKey = new SyntheticStaticKey(CryptoEnum.BLOCK_ARIA_CBC_PKCS5);
        try {
            StringEncryptor stringEncryptor =
                    new JasyptStringEncryptor(new BouncyCastleCryptoService(), syntheticStaticKey);
            String encrypted = stringEncryptor.encrypt("합성 대조군 🔎");
            String decrypted = stringEncryptor.decrypt(encrypted);
            assertThrows(AssertionFailedError.class, () -> assertEquals("의도적으로 다른 합성 기대값", decrypted));
        } finally {
            syntheticStaticKey.clear();
        }
    }

    /** 고정 합성 키의 수명을 테스트로 한정하며 결과를 출력하지 않고 원문과 직접 대조한다. */
    private void assertRoundTrip(String plaintext) {
        SyntheticStaticKey syntheticStaticKey = new SyntheticStaticKey(CryptoEnum.BLOCK_ARIA_CBC_PKCS5);
        try {
            StringEncryptor stringEncryptor =
                    new JasyptStringEncryptor(new BouncyCastleCryptoService(), syntheticStaticKey);
            String encrypted = stringEncryptor.encrypt(plaintext);
            assertNotNull(encrypted);
            JaspytLegacyCompatibilityTest.assertCbcRecord(encrypted);
            assertEquals(plaintext, stringEncryptor.decrypt(encrypted));
        } finally {
            syntheticStaticKey.clear();
        }
    }

    /** 공개 서비스 인자로 받은 객체만 관찰한다. getter 사본과 테스트 소유 결과도 직접 정리한다. */
    private void assertCleanup(boolean encrypt, boolean fail) {
        SyntheticStaticKey syntheticStaticKey = new SyntheticStaticKey(CryptoEnum.BLOCK_AES_CBC_PKCS5);
        CryptoService cryptoService = mock(CryptoService.class);
        // 등록 IV와 별개의 테스트 소유 쓰기 IV다. 제품 finally가 소거하기 전에 기대 HEX를 확정한다.
        byte[] writeIV = new byte[16];
        for (int index = 0; index < writeIV.length; index++) {
            writeIV[index] = (byte) (0x20 + index);
        }
        String expectedIvHex = HexFormat.of().formatHex(writeIV);
        String record = "4142:" + expectedIvHex;
        // 2바이트 결과는 정리 seam 전용이다. 암호 정확성은 독립 JCA 및 실제 BC 왕복 검증이 담당한다.
        byte[] resultBytes = new byte[] {0x41, 0x42};
        CryptoResult cryptoResult = new CryptoResult(resultBytes);
        RuntimeException runtimeException = new IllegalStateException("합성 서비스 오류");
        try {
            if (encrypt) {
                when(cryptoService.getRandomByte(16)).thenReturn(writeIV);
                if (fail) {
                    when(cryptoService.encrypt(any(CryptoParam.class))).thenThrow(runtimeException);
                } else {
                    when(cryptoService.encrypt(any(CryptoParam.class))).thenReturn(cryptoResult);
                }
            } else if (fail) {
                when(cryptoService.decrypt(any(CryptoParam.class))).thenThrow(runtimeException);
            } else {
                when(cryptoService.decrypt(any(CryptoParam.class))).thenReturn(cryptoResult);
            }
            StringEncryptor stringEncryptor = new JasyptStringEncryptor(cryptoService, syntheticStaticKey);
            if (fail) {
                RuntimeException thrown = assertThrows(RuntimeException.class, () -> {
                    if (encrypt) {
                        stringEncryptor.encrypt("합성 정리 표본");
                    } else {
                        stringEncryptor.decrypt(record);
                    }
                });
                assertSame(runtimeException, thrown);
            } else if (encrypt) {
                assertEquals(record, stringEncryptor.encrypt("합성 정리 표본"));
            } else {
                assertEquals("AB", stringEncryptor.decrypt(record));
            }

            ArgumentCaptor<CryptoParam> cryptoParamCaptor = ArgumentCaptor.forClass(CryptoParam.class);
            if (encrypt) {
                verify(cryptoService).encrypt(cryptoParamCaptor.capture());
            } else {
                verify(cryptoService).decrypt(cryptoParamCaptor.capture());
            }
            CryptoParam cryptoParam = cryptoParamCaptor.getValue();
            assertCleared(cryptoParam.getKeyBytes(), 32);
            assertCleared(cryptoParam.getIvBytes(), 16);
            if (encrypt) {
                assertCleared(writeIV, 16);
            }
            byte[] messageBytes = encrypt ? cryptoParam.getMsgBytes() : cryptoParam.getEncMsgBytes();
            assertNotNull(messageBytes);
            assertCleared(messageBytes, messageBytes.length);
            if (!fail) {
                assertCleared(cryptoResult.getResult(), resultBytes.length);
            }
        } finally {
            cryptoResult.clear();
            Arrays.fill(resultBytes, (byte) 0);
            Arrays.fill(writeIV, (byte) 0);
            syntheticStaticKey.clear();
        }
    }

    /** 정리 확인용 getter 사본도 성공·assertion 실패와 관계없이 소거한다. */
    private void assertCleared(byte[] bytes, int length) {
        try {
            assertArrayEquals(new byte[length], bytes);
        } finally {
            if (bytes != null) {
                Arrays.fill(bytes, (byte) 0);
            }
        }
    }
}
