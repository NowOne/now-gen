package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.bouncycastle.crypto.BlockCipher;
import org.bouncycastle.crypto.CipherParameters;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.crypto.modes.GCMBlockCipher;
import org.bouncycastle.crypto.modes.GCMModeCipher;
import org.bouncycastle.crypto.params.AEADParameters;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

/**
 * GCM의 임시 출력 소유권을 직접 관측하는 테스트다. 실제 암호 알고리즘의 정당성은 기존
 * AES/ARIA GCM 공개 벡터·변조 거부 계약이 담당하며 이 테스트의 모킹으로 대체하지 않는다.
 */
class BouncyCastleGcmBufferCleanupTest {

    private static final int OUTPUT_SIZE = 8;
    private static final int PROCESS_LENGTH = 3;
    private static final byte PROCESS_BYTE = 0x6d;
    private static final byte FINAL_BYTE = 0x2b;

    /** 인증 실패가 기존 암호 오류로 래핑되며 이미 써진 임시 평문을 지우는지 확인한다. */
    @ParameterizedTest
    @EnumSource(
            value = CryptoEnum.BlockType.class,
            names = {"AES_GCM_NOPAD", "ARIA_GCM_NOPAD"})
    void clearsOutputAfterAuthenticationFailure(CryptoEnum.BlockType blockType) throws Exception {
        verifyScenario(blockType, Scenario.AUTHENTICATION_FAILURE, false);
    }

    /** processBytes가 출력 일부를 쓴 뒤 실패해도 doFinal 없이 임시 배열을 지워야 한다. */
    @ParameterizedTest
    @EnumSource(
            value = CryptoEnum.BlockType.class,
            names = {"AES_GCM_NOPAD", "ARIA_GCM_NOPAD"})
    void clearsOutputAfterIntermediateFailure(CryptoEnum.BlockType blockType) throws Exception {
        verifyScenario(blockType, Scenario.PROCESS_FAILURE, false);
    }

    /** 암호 처리가 성공해도 기존 finally의 reset이 실패하면 반환 없이 출력을 정리해야 한다. */
    @ParameterizedTest
    @EnumSource(
            value = CryptoEnum.BlockType.class,
            names = {"AES_GCM_NOPAD", "ARIA_GCM_NOPAD"})
    void clearsOutputAndPreservesResetFailure(CryptoEnum.BlockType blockType) throws Exception {
        verifyScenario(blockType, Scenario.RESET_FAILURE, false);
    }

    /** 기존 finally의 reset 예외가 인증 예외를 대체하는 경계도 바꾸거나 재래핑하지 않는다. */
    @ParameterizedTest
    @EnumSource(
            value = CryptoEnum.BlockType.class,
            names = {"AES_GCM_NOPAD", "ARIA_GCM_NOPAD"})
    void preservesResetFailureAfterAuthenticationFailure(CryptoEnum.BlockType blockType) throws Exception {
        verifyScenario(blockType, Scenario.AUTHENTICATION_AND_RESET_FAILURE, false);
    }

    /** 암호화·복호화 성공 시에는 같은 출력 배열과 process/final의 합성 데이터가 보존되어야 한다. */
    @ParameterizedTest
    @EnumSource(
            value = CryptoEnum.BlockType.class,
            names = {"AES_GCM_NOPAD", "ARIA_GCM_NOPAD"})
    void retainsTransferredOutputAfterSuccessfulCleanup(CryptoEnum.BlockType blockType) throws Exception {
        verifyScenario(blockType, Scenario.SUCCESS, false);
        verifyScenario(blockType, Scenario.SUCCESS, true);
    }

    /**
     * 모든 입력은 테스트가 정의한 합성 바이트다. 호출자가 보존할 원본과 메서드가 소비할 작업
     * key/IV 사본을 구분하고, KeyParameter 내부 사본까지 기존 정리가 유지되는지 관측한다.
     */
    private void verifyScenario(CryptoEnum.BlockType blockType, Scenario scenario, boolean forEncryption)
            throws Exception {
        byte[] source = new byte[8];
        Arrays.fill(source, (byte) 0x19);
        byte[] sourceBefore = source.clone();
        byte[] callerKey = new byte[16];
        Arrays.fill(callerKey, (byte) 0x35);
        byte[] callerIv = new byte[12];
        Arrays.fill(callerIv, (byte) 0x41);
        byte[] workingKey = callerKey.clone();
        byte[] workingIv = callerIv.clone();
        byte[] expectedOutput = new byte[OUTPUT_SIZE];
        Arrays.fill(expectedOutput, PROCESS_BYTE);
        Arrays.fill(expectedOutput, PROCESS_LENGTH, OUTPUT_SIZE, FINAL_BYTE);
        AtomicReference<byte[]> observedOutput = new AtomicReference<>();
        AtomicReference<byte[]> observedParameterKey = new AtomicReference<>();
        AtomicBoolean wroteNonzeroOutput = new AtomicBoolean();
        InvalidCipherTextException authenticationFailure = new InvalidCipherTextException("합성 인증 실패");
        IllegalStateException processFailure = new IllegalStateException("합성 중간 처리 실패");
        IllegalStateException resetFailure = new IllegalStateException("합성 정리 실패");
        GCMModeCipher cipher = mock(GCMModeCipher.class);
        doAnswer(invocation -> {
                    AEADParameters parameters = invocation.getArgument(1);
                    observedParameterKey.set(parameters.getKey().getKey());
                    return null;
                })
                .when(cipher)
                .init(anyBoolean(), any(CipherParameters.class));
        when(cipher.getOutputSize(source.length)).thenReturn(OUTPUT_SIZE);
        when(cipher.processBytes(any(byte[].class), eq(0), eq(source.length), any(byte[].class), eq(0)))
                .thenAnswer(invocation -> {
                    byte[] output = invocation.getArgument(3);
                    observedOutput.set(output);
                    Arrays.fill(output, PROCESS_BYTE);
                    wroteNonzeroOutput.set(true);
                    if (scenario == Scenario.PROCESS_FAILURE) {
                        throw processFailure;
                    }
                    return PROCESS_LENGTH;
                });
        when(cipher.doFinal(any(byte[].class), anyInt())).thenAnswer(invocation -> {
            if (scenario == Scenario.AUTHENTICATION_FAILURE || scenario == Scenario.AUTHENTICATION_AND_RESET_FAILURE) {
                throw authenticationFailure;
            }
            byte[] output = invocation.getArgument(0);
            int offset = invocation.getArgument(1);
            Arrays.fill(output, offset, output.length, FINAL_BYTE);
            return OUTPUT_SIZE - PROCESS_LENGTH;
        });
        if (scenario == Scenario.RESET_FAILURE || scenario == Scenario.AUTHENTICATION_AND_RESET_FAILURE) {
            doThrow(resetFailure).when(cipher).reset();
        }

        // static mock은 현재 테스트 스레드에만 한정하고 성공·실패 모두에서 자동 해제한다.
        try (MockedStatic<GCMBlockCipher> factory = mockStatic(GCMBlockCipher.class)) {
            factory.when(() -> GCMBlockCipher.newInstance(any(BlockCipher.class)))
                    .thenReturn(cipher);
            ExposedGcmService service = new ExposedGcmService();
            if (scenario == Scenario.SUCCESS) {
                byte[] result = service.run(forEncryption, source, workingKey, workingIv, blockType);
                assertTrue(result == observedOutput.get(), "성공 시 원래 출력 배열의 소유권 이전");
                assertTrue(Arrays.equals(expectedOutput, result), "성공 출력의 합성 데이터 보존");
            } else if (scenario == Scenario.RESET_FAILURE || scenario == Scenario.AUTHENTICATION_AND_RESET_FAILURE) {
                IllegalStateException failure = assertThrowsExactly(
                        IllegalStateException.class,
                        () -> service.run(forEncryption, source, workingKey, workingIv, blockType),
                        "기존 reset 예외 경계 유지");
                assertTrue(failure == resetFailure, "reset 예외를 재래핑하지 않음");
                assertTrue(allBytesEqual(observedOutput.get(), (byte) 0), "reset 실패의 미이전 출력 소거");
            } else {
                CmException failure = assertThrowsExactly(
                        CmException.class,
                        () -> service.run(forEncryption, source, workingKey, workingIv, blockType),
                        "기존 암호 오류 경계 유지");
                assertTrue(CmErrorCode.CRYPTO_ERROR.getErrorId().equals(failure.getErrorId()), "기존 암호 오류 코드 유지");
                Throwable expectedCause = scenario == Scenario.PROCESS_FAILURE ? processFailure : authenticationFailure;
                assertTrue(failure.getCause() == expectedCause, "기존 처리 오류 원인 보존");
                assertTrue(allBytesEqual(observedOutput.get(), (byte) 0), "처리 실패의 미이전 출력 소거");
            }
            assertTrue(wroteNonzeroOutput.get(), "실패 전 실제 비영 출력 기록 관측");
            assertTrue(allBytesEqual(workingKey, (byte) 0), "소비한 작업 키 정리 유지");
            assertTrue(allBytesEqual(workingIv, (byte) 0), "소비한 작업 IV 정리 유지");
            assertTrue(allBytesEqual(observedParameterKey.get(), (byte) 0), "KeyParameter 사본 정리 유지");
            assertTrue(allBytesEqual(callerKey, (byte) 0x35), "호출자가 보존한 원본 키 유지");
            assertTrue(allBytesEqual(callerIv, (byte) 0x41), "호출자가 보존한 원본 IV 유지");
            assertTrue(Arrays.equals(sourceBefore, source), "입력 데이터 소유권 유지");
            verify(cipher).init(eq(forEncryption), any(CipherParameters.class));
            verify(cipher).reset();
            if (scenario == Scenario.PROCESS_FAILURE) {
                verify(cipher, never()).doFinal(any(byte[].class), anyInt());
            } else {
                verify(cipher).doFinal(any(byte[].class), eq(PROCESS_LENGTH));
            }
            factory.verify(() -> GCMBlockCipher.newInstance(any(BlockCipher.class)));
        } finally {
            // 테스트 종료 정리는 관측 단언 이후에만 수행하여 SUT의 누락을 감추지 않는다.
            Arrays.fill(source, (byte) 0);
            Arrays.fill(sourceBefore, (byte) 0);
            Arrays.fill(callerKey, (byte) 0);
            Arrays.fill(callerIv, (byte) 0);
            Arrays.fill(workingKey, (byte) 0);
            Arrays.fill(workingIv, (byte) 0);
            Arrays.fill(expectedOutput, (byte) 0);
            if (observedOutput.get() != null) {
                Arrays.fill(observedOutput.get(), (byte) 0);
            }
            if (observedParameterKey.get() != null) {
                Arrays.fill(observedParameterKey.get(), (byte) 0);
            }
        }
    }

    /** null·빈 배열은 관측 성공으로 인정하지 않으며 값 자체를 단언 진단에 포함하지 않는다. */
    private boolean allBytesEqual(byte[] value, byte expected) {
        if (value == null || value.length == 0) {
            return false;
        }
        for (byte current : value) {
            if (current != expected) {
                return false;
            }
        }
        return true;
    }

    private enum Scenario {
        AUTHENTICATION_FAILURE,
        PROCESS_FAILURE,
        RESET_FAILURE,
        AUTHENTICATION_AND_RESET_FAILURE,
        SUCCESS
    }

    /** 기존 protected 경계만 노출한다. 제품 공개·protected 시그니처는 변경하지 않는다. */
    private static final class ExposedGcmService extends BouncyCastleCryptoService {
        private byte[] run(
                boolean forEncryption, byte[] source, byte[] key, byte[] iv, CryptoEnum.BlockType blockType) {
            return doGCMBlockCipher(forEncryption, source, key, iv, blockType);
        }
    }
}
