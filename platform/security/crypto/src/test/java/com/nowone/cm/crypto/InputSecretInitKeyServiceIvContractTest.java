package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.crypto.key.impl.InputSecretInitKeyService;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import java.util.Arrays;
import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class InputSecretInitKeyServiceIvContractTest {

    private static final HexFormat HEX = HexFormat.of();
    private static final int IV_LENGTH = 12;
    private static final int KEY_LENGTH = 32;
    private static final int SALT_LENGTH = 16;

    @Test
    void encryptsAndSerializesTheSameIvOncePerRecord() {
        RecordingCryptoService recordingCryptoService = new RecordingCryptoService();
        DeterministicKeyService keyService = new DeterministicKeyService(recordingCryptoService);
        byte[] previousIv = null;
        byte[] previousUsedIv = null;

        // 두 레코드를 연속 기록하여 생성 횟수와 연산 경계·저장 필드의 일치를 각각 확인한다.
        for (int record = 1; record <= 2; record++) {
            byte[] plaintext = {1, 2, 3};
            String saved = keyService.encrypt(plaintext, null);
            assertEquals(record, keyService.ivCalls, "레코드마다 IV를 한 번만 생성해야 한다.");
            assertEquals(record, recordingCryptoService.encryptCalls);
            assertEquals(record, keyService.saveCalls);
            assertTrue(keyService.generatedIv != previousIv, "레코드마다 새 IV 배열을 생성해야 한다.");
            assertTrue(keyService.savedIv == keyService.generatedIv, "직렬화는 생성한 IV 배열을 사용해야 한다.");

            // 비교의 판정값만 진단에 남기며 평문·IV·번들의 실제 값은 출력하지 않는다.
            String[] fields = saved.split("\\.", -1);
            assertEquals(3, fields.length);
            assertTrue(
                    Arrays.stream(fields).allMatch(field -> field.matches("(?:[0-9a-fA-F]{2})+")),
                    "암호문·IV·salt는 각각 비어 있지 않은 HEX 필드여야 한다.");
            assertTrue(
                    Arrays.equals(recordingCryptoService.usedIv, HEX.parseHex(fields[1])),
                    "연산 경계에서 읽은 IV와 저장 IV가 일치해야 한다.");
            assertTrue(!Arrays.equals(recordingCryptoService.usedIv, previousUsedIv), "대역은 레코드마다 다른 결정적 IV를 제공해야 한다.");

            // 연산 시점의 사본과 별도로 원래 IV·평문·결과 배열의 정리를 확인한다.
            assertCleared(keyService.generatedIv, "IV");
            assertCleared(plaintext, "평문");
            assertCleared(recordingCryptoService.resultBuffer, "결과");
            previousIv = keyService.generatedIv;
            previousUsedIv = recordingCryptoService.usedIv;
        }
    }

    @Test
    void clearsOwnedBuffersWhenKeyAcquisitionFailsBeforeParamExists() {
        RecordingCryptoService recordingCryptoService = new RecordingCryptoService();
        DeterministicKeyService keyService = new DeterministicKeyService(recordingCryptoService);
        IllegalStateException failure = new IllegalStateException("합성 키 획득 실패");
        keyService.keyFailure = failure;
        byte[] plaintext = {1, 2, 3};

        // IV 생성 후 키 획득을 실패시켜 파라미터 정리에 의존할 수 없는 경계를 검증한다.
        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> keyService.encrypt(plaintext, null));
        assertTrue(thrown == failure, "원래 실패가 그대로 전달되어야 한다.");
        assertEquals(1, keyService.ivCalls);
        assertEquals(0, recordingCryptoService.encryptCalls);
        assertEquals(0, keyService.saveCalls);
        assertCleared(keyService.generatedIv, "IV");
        assertCleared(plaintext, "평문");
    }

    @Test
    void clearsOwnedBuffersWhenEncryptionFailsAfterParamExists() {
        RecordingCryptoService recordingCryptoService = new RecordingCryptoService();
        DeterministicKeyService keyService = new DeterministicKeyService(recordingCryptoService);
        IllegalStateException failure = new IllegalStateException("합성 암호화 실패");
        recordingCryptoService.encryptFailure = failure;
        byte[] plaintext = {1, 2, 3};

        // 파라미터를 전달받은 암호 서비스만 실패시켜 직렬화가 시작되지 않는지 확인한다.
        IllegalStateException thrown =
                assertThrows(IllegalStateException.class, () -> keyService.encrypt(plaintext, null));
        assertTrue(thrown == failure, "원래 실패가 그대로 전달되어야 한다.");
        assertEquals(1, keyService.ivCalls);
        assertEquals(1, recordingCryptoService.encryptCalls);
        assertEquals(0, keyService.saveCalls);
        assertCleared(keyService.generatedIv, "IV");
        assertCleared(plaintext, "평문");
        assertCleared(keyService.lastKeyCopy, "파라미터 키 사본");
    }

    private static void assertCleared(byte[] buffer, String label) {
        assertTrue(buffer != null && buffer.length > 0, label + " 버퍼가 있어야 한다.");
        assertTrue(Arrays.equals(buffer, new byte[buffer.length]), label + " 버퍼가 정리되어야 한다.");
    }

    private static final class DeterministicKeyService extends InputSecretInitKeyService {
        private final byte[] salt = new byte[SALT_LENGTH];
        private int ivCalls;
        private int saveCalls;
        private byte[] generatedIv;
        private byte[] savedIv;
        private byte[] lastKeyCopy;
        private IllegalStateException keyFailure;

        private DeterministicKeyService(RecordingCryptoService recordingCryptoService) {
            super(recordingCryptoService);
        }

        @Override
        protected byte[] getIvBytes() {
            // 매 호출마다 다른 비영(非零) 값과 새 배열을 사용해 중복 생성을 확률 없이 검출한다.
            generatedIv = new byte[IV_LENGTH];
            Arrays.fill(generatedIv, (byte) ++ivCalls);
            return generatedIv;
        }

        @Override
        protected byte[] getKeyBytes() {
            // 전역 입력 키와 PBKDF2를 사용하지 않고 이 연산이 소유할 새 키 배열을 반환한다.
            if (keyFailure != null) {
                throw keyFailure;
            }
            lastKeyCopy = new byte[KEY_LENGTH];
            Arrays.fill(lastKeyCopy, (byte) 7);
            return lastKeyCopy;
        }

        @Override
        protected byte[] getSaltBytes() {
            return salt;
        }

        @Override
        protected String getSaveString(byte[] encBytes, byte[] ivBytes) {
            saveCalls++;
            savedIv = ivBytes;
            return super.getSaveString(encBytes, ivBytes);
        }
    }

    private static final class RecordingCryptoService extends DefaultCryptoService {
        private int encryptCalls;
        private byte[] usedIv;
        private byte[] resultBuffer;
        private IllegalStateException encryptFailure;

        @Override
        public CryptoResult encrypt(CryptoParam cryptoParam) {
            encryptCalls++;
            // getIvBytes()는 연산 시점의 사본이다. 이 사본을 소거 확인용 참조로 사용하지 않는다.
            usedIv = cryptoParam.getIvBytes();
            if (encryptFailure != null) {
                throw encryptFailure;
            }
            resultBuffer = new byte[] {4, 5, 6};
            return new CryptoResult(resultBuffer);
        }
    }
}
