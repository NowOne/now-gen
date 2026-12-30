package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.AEADBadTagException;
import org.junit.jupiter.api.Test;

class DefaultSelfTestContractTest {

    private static final int TAG_REJECTION_CALL = 7;
    private static final String TAMPERED_GCM = "0388dace60b6a392f328c2b971b2fe78ab6e47d42cec13bdf53a67b21257bdde";

    @Test
    void realJdkSelfTestCanRunRepeatedly() {
        // 초기화나 전역 제공자 설정 없이 같은 인스턴스에서 공개 벡터 검사를 반복한다.
        DefaultCryptoService defaultCryptoService = new DefaultCryptoService();
        assertThat(defaultCryptoService.selfTest()).isTrue();
        assertThat(defaultCryptoService.selfTest()).isTrue();
    }

    @Test
    void dispatchesAllKnownAnswersAndTagRejectionToTheCurrentInstance() {
        // 실제 JDK에 위임하면서 호출의 방향·파라미터를 기록하며 selfTest 자체는 대체하지 않는다.
        RecordingCryptoService recordingCryptoService = new RecordingCryptoService(Fault.NONE, 0);
        assertThat(recordingCryptoService.selfTest()).isTrue();
        List<Call> calls = recordingCryptoService.calls;
        assertThat(calls.stream()
                        .map(call -> (call.encrypting() ? "암호화 " : "복호화 ")
                                + call.cryptoParam().getAlgo()))
                .containsExactly(
                        "암호화 AES_CBC_NOPAD",
                        "복호화 AES_CBC_NOPAD",
                        "암호화 AES_CBC_PKCS5",
                        "복호화 AES_CBC_PKCS5",
                        "암호화 AES_GCM_NOPAD",
                        "복호화 AES_GCM_NOPAD",
                        "복호화 AES_GCM_NOPAD");
        assertThat(calls.stream().map(Call::cryptoParam)).doesNotHaveDuplicates();
        for (Call call : calls) {
            CryptoParam cryptoParam = call.cryptoParam();
            assertThat(cryptoParam.getKeyLength()).isEqualTo(16);
            assertThat(cryptoParam.getIvLength())
                    .isEqualTo(cryptoParam.getAlgo().equals("AES_GCM_NOPAD") ? 12 : 16);
            assertThat(cryptoParam.getUseIvFromKey()).isFalse();
        }
        assertThat(recordingCryptoService.sawExpectedTagMutation).isTrue();
    }

    @Test
    void runtimeExceptionInAnyNormalCallReturnsFalse() {
        // 여섯 정상 단계 각각에서 예외가 나면 성공으로 처리하거나 다음 호출을 실행하면 안 된다.
        for (int call = 1; call < TAG_REJECTION_CALL; call++) {
            RecordingCryptoService recordingCryptoService = new RecordingCryptoService(Fault.RUNTIME, call);
            assertThat(recordingCryptoService.selfTest()).isFalse();
            assertThat(recordingCryptoService.calls).hasSize(call);
        }
    }

    @Test
    void mismatchedResultInAnyNormalCallReturnsFalse() {
        // 실제 연산 결과 한 비트가 다르면 왕복 여부와 관계없이 불일치로 판정한다.
        for (int call = 1; call < TAG_REJECTION_CALL; call++) {
            RecordingCryptoService recordingCryptoService = new RecordingCryptoService(Fault.MISMATCH, call);
            assertThat(recordingCryptoService.selfTest()).isFalse();
            assertThat(recordingCryptoService.calls).hasSize(call);
        }
    }

    @Test
    void identityOperationDoesNotPassAsCryptography() {
        // 암복호 경계에서 받은 입력을 그대로 반환하는 구현은 기지값 대조를 통과하지 않는다.
        RecordingCryptoService recordingCryptoService = new RecordingCryptoService(Fault.IDENTITY, 1);
        assertThat(recordingCryptoService.selfTest()).isFalse();
        assertThat(recordingCryptoService.calls).hasSize(1);
    }

    @Test
    void tamperedInputRequiresExactAuthenticationFailure() {
        // 결과 반환, 무관 예외, 오류 ID 또는 직접 원인 불일치를 모두 별도로 거부한다.
        for (Fault fault : List.of(Fault.PLAINTEXT_RETURNED, Fault.RUNTIME, Fault.WRONG_ERROR_ID, Fault.WRONG_CAUSE)) {
            RecordingCryptoService recordingCryptoService = new RecordingCryptoService(fault, TAG_REJECTION_CALL);
            assertThat(recordingCryptoService.selfTest()).isFalse();
            assertThat(recordingCryptoService.calls).hasSize(TAG_REJECTION_CALL);
            assertThat(recordingCryptoService.sawExpectedTagMutation).isTrue();
        }
    }

    @Test
    void doesNotSwallowErrorFromNormalOrTagRejectionCalls() {
        // JVM Error는 정상 및 추가 인증 경로 모두에서 호출자에게 동일한 객체로 전파된다.
        for (int call : new int[] {1, TAG_REJECTION_CALL}) {
            RecordingCryptoService recordingCryptoService = new RecordingCryptoService(Fault.ERROR, call);
            AssertionError error = assertThrows(AssertionError.class, recordingCryptoService::selfTest);
            assertThat(error).isSameAs(recordingCryptoService.failure);
        }
    }

    @Test
    void clearsParameterAndResultBuffersAfterSuccessAndFailure() {
        // 성공, 비교 실패, 서비스 예외, 변조 후 결과 반환에서 보관한 참조의 정리를 확인한다.
        RecordingCryptoService successful = new RecordingCryptoService(Fault.NONE, 0);
        assertThat(successful.selfTest()).isTrue();
        assertCleared(successful, 7, 6);

        RecordingCryptoService mismatched = new RecordingCryptoService(Fault.MISMATCH, 2);
        assertThat(mismatched.selfTest()).isFalse();
        assertCleared(mismatched, 2, 2);

        RecordingCryptoService exceptional = new RecordingCryptoService(Fault.RUNTIME, 4);
        assertThat(exceptional.selfTest()).isFalse();
        assertCleared(exceptional, 4, 3);

        RecordingCryptoService returned = new RecordingCryptoService(Fault.PLAINTEXT_RETURNED, TAG_REJECTION_CALL);
        assertThat(returned.selfTest()).isFalse();
        assertCleared(returned, 7, 7);
    }

    private static void assertCleared(RecordingCryptoService recordingCryptoService, int callCount, int resultCount) {
        assertThat(recordingCryptoService.calls).hasSize(callCount);
        assertThat(recordingCryptoService.results).hasSize(resultCount);
        for (Call call : recordingCryptoService.calls) {
            CryptoParam cryptoParam = call.cryptoParam();
            // 반환 사본은 검사 뒤 별도로 정리하고, 실패 진단에도 배열 값 자체를 넣지 않는다.
            assertClearedCopy(cryptoParam.getKeyBytes());
            assertClearedCopy(cryptoParam.getIvBytes());
            assertClearedCopy(call.encrypting() ? cryptoParam.getMsgBytes() : cryptoParam.getEncMsgBytes());
        }
        for (CryptoResult cryptoResult : recordingCryptoService.results) {
            assertThat(isZeroed(cryptoResult.getResult(false))).isTrue();
        }
    }

    private static void assertClearedCopy(byte[] bytes) {
        try {
            assertThat(isZeroed(bytes)).isTrue();
        } finally {
            ClrUtil.clear(bytes);
        }
    }

    private static boolean isZeroed(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return false;
        }
        for (byte value : bytes) {
            if (value != 0) {
                return false;
            }
        }
        return true;
    }

    private enum Fault {
        NONE,
        RUNTIME,
        MISMATCH,
        IDENTITY,
        PLAINTEXT_RETURNED,
        WRONG_ERROR_ID,
        WRONG_CAUSE,
        ERROR
    }

    private record Call(boolean encrypting, CryptoParam cryptoParam) {}

    private static final class RecordingCryptoService extends DefaultCryptoService {
        private final List<Call> calls = new ArrayList<>();
        private final List<CryptoResult> results = new ArrayList<>();
        private final Fault fault;
        private final int faultCall;
        private final AssertionError failure = new AssertionError("합성 검사 중 JVM 오류");
        private boolean sawExpectedTagMutation;

        private RecordingCryptoService(Fault fault, int faultCall) {
            this.fault = fault;
            this.faultCall = faultCall;
        }

        @Override
        public CryptoResult encrypt(CryptoParam param) {
            return recordAndDispatch(param, true);
        }

        @Override
        public CryptoResult decrypt(CryptoParam param) {
            return recordAndDispatch(param, false);
        }

        private CryptoResult recordAndDispatch(CryptoParam cryptoParam, boolean encrypting) {
            calls.add(new Call(encrypting, cryptoParam));
            if (calls.size() == TAG_REJECTION_CALL && !encrypting) {
                byte[] input = null;
                byte[] expected = null;
                try {
                    input = cryptoParam.getEncMsgBytes();
                    expected = HexFormat.of().parseHex(TAMPERED_GCM);
                    sawExpectedTagMutation = MessageDigest.isEqual(input, expected);
                } finally {
                    ClrUtil.clear(input);
                    ClrUtil.clear(expected);
                }
            }
            Fault active = calls.size() == faultCall ? fault : Fault.NONE;
            CryptoResult cryptoResult = switch (active) {
                case NONE, MISMATCH -> encrypting ? super.encrypt(cryptoParam) : super.decrypt(cryptoParam);
                case RUNTIME -> throw new IllegalStateException("합성 경계 예외");
                case IDENTITY ->
                    new CryptoResult(encrypting ? cryptoParam.getMsgBytes() : cryptoParam.getEncMsgBytes());
                case PLAINTEXT_RETURNED -> new CryptoResult(new byte[16]);
                case WRONG_ERROR_ID ->
                    throw new CmException(CmErrorCode.COMMON_ERROR, new AEADBadTagException("합성 태그 오류"));
                case WRONG_CAUSE ->
                    throw new CmException(
                            CmErrorCode.CRYPTO_ERROR,
                            new IllegalStateException("합성 직접 원인", new AEADBadTagException("합성 간접 원인")));
                case ERROR -> throw failure;
            };
            results.add(cryptoResult);
            if (active == Fault.MISMATCH) {
                cryptoResult.getResult(false)[0] ^= 1;
            }
            return cryptoResult;
        }
    }
}
