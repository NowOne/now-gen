package com.nowone.cm.passwd;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoder;
import com.nowone.cm.passwd.impl.DefaultPasswordEncoderFactory;
import com.nowone.cm.passwd.impl.PBKDF2PasswordEncoder;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.util.Base64;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordEncoderTest {

    private static final String PBKDF2_PASSWORD = "user_input_here";
    private static final String PBKDF2_SALT = "tUgzQIAeUEOBXBZSLW2x0g";
    private static final String PBKDF2_HASH = "9SBZZEU6RMTGagtmUR7-nM4ymImsigGDbEs8q-YWGyU";
    private static final String SHA512_PASSWORD = "stage2-fixture-password";
    private static final String SHA512_HASH = "99fefb636330278eb7b648e67571e1039ed901553104d9e23acc4b0f1e57a9cb3b"
            + "510c13391f18c713b8b606df95dee804c71c128473aeca05e35adb8115ce58";

    @Test
    void encodesAndMatchesKnownPbkdf2Hash() {
        IPasswordEncoder passwordEncoder = createPbkdf2Encoder();

        // 고정 합성 입력의 Base64URL 기준값을 인코딩과 검증에 각각 사용한다.
        assertThat(passwordEncoder.encode(CharBuffer.wrap(PBKDF2_PASSWORD.toCharArray()), PBKDF2_SALT))
                .isEqualTo(PBKDF2_HASH);
        assertThat(passwordEncoder.matches(CharBuffer.wrap(PBKDF2_PASSWORD.toCharArray()), PBKDF2_SALT, PBKDF2_HASH))
                .isTrue();
    }

    @Test
    void rejectsWrongPbkdf2Password() {
        IPasswordEncoder passwordEncoder = createPbkdf2Encoder();

        // 저장된 해시와 salt는 유지하고 입력 비밀번호만 바꿔 불일치를 검증한다.
        assertThat(passwordEncoder.matches("wrong-fixture-password", PBKDF2_SALT, PBKDF2_HASH))
                .isFalse();
    }

    @Test
    void encodesAndMatchesKnownSha512Hash() {
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder();

        // 합성 입력의 UTF-8 바이트에서 독립 계산한 SHA-512 소문자 HEX 기준값을 검증한다.
        assertThat(passwordEncoder.encode(SHA512_PASSWORD)).isEqualTo(SHA512_HASH);
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, SHA512_HASH)).isTrue();
    }

    @Test
    void returnsSoleDefaultEncoderRegardlessOfKey() {
        IPasswordEncoder defaultPasswordEncoder = new DefaultPasswordEncoder();
        PasswordEncoderFactory passwordEncoderFactory = new DefaultPasswordEncoderFactory(defaultPasswordEncoder);

        // 단일 인코더 생성자는 기본 키로 등록하며 다른 키도 동일한 기본 인코더로 처리한다.
        assertThat(passwordEncoderFactory.getPasswordEncoder(new PwEncodeDTO(PasswdConst.DEFAULT_PASSWD_ENCODER)))
                .isSameAs(defaultPasswordEncoder);
        assertThat(passwordEncoderFactory.getPasswordEncoder(new PwEncodeDTO("unregistered")))
                .isSameAs(defaultPasswordEncoder);
    }

    @Test
    void keepsFactoryRegistrationWhenInputMapChanges() {
        IPasswordEncoder defaultPasswordEncoder = new DefaultPasswordEncoder();
        Map<String, IPasswordEncoder> encoderMap = new HashMap<>();
        encoderMap.put(PasswdConst.USER_PASSWD_ENCODER, defaultPasswordEncoder);
        PasswordEncoderFactory passwordEncoderFactory = new DefaultPasswordEncoderFactory(encoderMap);

        // 생성 후 원본 맵의 매핑을 바꿔도 팩토리는 생성 당시의 인코더를 반환한다.
        encoderMap.put(PasswdConst.USER_PASSWD_ENCODER, new DefaultPasswordEncoder());
        assertThat(passwordEncoderFactory.getPasswordEncoder(new PwEncodeDTO(PasswdConst.USER_PASSWD_ENCODER)))
                .isSameAs(defaultPasswordEncoder);
    }

    @Test
    void rejectsUnknownFactoryKeyWhenMultipleEncodersAreRegistered() {
        PasswordEncoderFactory passwordEncoderFactory = new DefaultPasswordEncoderFactory(Map.of(
                PasswdConst.DEFAULT_PASSWD_ENCODER,
                new DefaultPasswordEncoder(),
                PasswdConst.USER_PASSWD_ENCODER,
                createPbkdf2Encoder()));
        PwEncodeDTO unregisteredKey = new PwEncodeDTO("unregistered");

        // 인코더가 여럿이면 기본 키가 등록돼 있어도 미등록 키는 예외로 거부한다.
        assertThatIllegalArgumentException()
                .isThrownBy(() -> passwordEncoderFactory.getPasswordEncoder(unregisteredKey));
    }

    @ParameterizedTest
    @EnumSource(BufferKind.class)
    void hashesOnlyTheLogicalBufferRange(BufferKind kind) {
        BufferFixture fixture = bufferFixture(kind, SHA512_PASSWORD);
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder(new DefaultCryptoService());

        // 실제 서비스 주입 경로도 동일한 기준값을 내고 쓰기 가능한 논리 범위만 지워야 한다.
        assertThat(passwordEncoder.encode(fixture.input())).isEqualTo(SHA512_HASH);
        assertBufferAfterUse(fixture, !fixture.input().isReadOnly());
    }

    @ParameterizedTest
    @EnumSource(BufferKind.class)
    void verifiesOnlyTheLogicalBufferRangeWithLegacySalt(BufferKind kind) {
        String salt = "fixture-salt:";
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder();
        BufferFixture fixture = bufferFixture(kind, SHA512_PASSWORD);

        // 문자열 salt는 접두사이며 버퍼의 논리 범위 밖 문자는 접두사 조합에도 들어가지 않는다.
        String stored = passwordEncoder.encode(salt + SHA512_PASSWORD);
        assertThat(passwordEncoder.matches(fixture.input(), salt, stored)).isTrue();
        assertBufferAfterUse(fixture, !fixture.input().isReadOnly());

        BufferFixture encodeFixture = bufferFixture(kind, SHA512_PASSWORD);
        assertThat(passwordEncoder.encode(encodeFixture.input(), salt)).isEqualTo(stored);
        assertBufferAfterUse(encodeFixture, !encodeFixture.input().isReadOnly());
    }

    @ParameterizedTest
    @EnumSource(BufferKind.class)
    void pbkdf2PreservesTheLogicalBufferAndItsContents(BufferKind kind) {
        IPasswordEncoder passwordEncoder = createPbkdf2Encoder();
        BufferFixture fixture = bufferFixture(kind, PBKDF2_PASSWORD);

        // 같은 원본을 다시 검증할 수 있도록 모든 버퍼 표현의 커서와 전체 내용을 보존한다.
        assertThat(passwordEncoder.encode(fixture.input(), PBKDF2_SALT)).isEqualTo(PBKDF2_HASH);
        assertBufferAfterUse(fixture, false);
        assertThat(passwordEncoder.matches(fixture.input(), PBKDF2_SALT, PBKDF2_HASH))
                .isTrue();
        assertBufferAfterUse(fixture, false);
    }

    @Test
    void preservesTheLegacySaltCombinationHelper() {
        BufferFixture ordinary = bufferFixture(BufferKind.SLICE, SHA512_PASSWORD);
        BufferFixture pbkdf2 = bufferFixture(BufferKind.SLICE, SHA512_PASSWORD);
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder();
        IPasswordEncoder pbkdf2PasswordEncoder = createPbkdf2Encoder();

        // 레거시 헬퍼의 결과는 같은 접두사 조합이지만 PBKDF2는 직접 호출로도 원본을 지우지 않는다.
        assertThat(passwordEncoder.getSaltPassword(ordinary.input(), "salt:").toString())
                .isEqualTo("salt:" + SHA512_PASSWORD);
        assertThat(pbkdf2PasswordEncoder
                        .getSaltPassword(pbkdf2.input(), "salt:")
                        .toString())
                .isEqualTo("salt:" + SHA512_PASSWORD);
        assertBufferAfterUse(ordinary, true);
        assertBufferAfterUse(pbkdf2, false);
    }

    @ParameterizedTest
    @ValueSource(strings = {PasswdConst.HEX, PasswdConst.BASE64, PasswdConst.BASE64URL})
    void verifiesTheExactStoredFormatExceptForHexCase(String format) {
        byte[] digest = HexFormat.of().parseHex(SHA512_HASH);
        String stored = switch (format) {
            case PasswdConst.BASE64 -> Base64.getEncoder().encodeToString(digest);
            case PasswdConst.BASE64URL ->
                Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
            default -> SHA512_HASH;
        };
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder(null, PasswdConst.SHA_512, format, false);

        // 독립 기준값을 각 형식으로 변환하고 HEX에서만 대소문자 차이를 허용하는지 확인한다.
        assertThat(passwordEncoder.encode(SHA512_PASSWORD)).isEqualTo(stored);
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, stored)).isTrue();
        String changedCase = stored.toUpperCase(Locale.ROOT);
        assertThat(changedCase).isNotEqualTo(stored);
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, changedCase)).isEqualTo(PasswdConst.HEX.equals(format));
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, stored + "=")).isFalse();
    }

    @Test
    void preservesNoneAsAnExactNonDigestComparison() {
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder(null, PasswdConst.NONE);
        BufferFixture fixture = bufferFixture(BufferKind.SLICE, "MixedCase");

        // NONE의 salt 없는 경로는 원문을 그대로 쓰며 버퍼를 지우거나 HEX 비교를 적용하지 않는다.
        assertThat(passwordEncoder.encode(fixture.input())).isEqualTo("MixedCase");
        assertThat(passwordEncoder.matches(fixture.input(), "MixedCase")).isTrue();
        assertThat(passwordEncoder.matches(fixture.input(), "mixedcase")).isFalse();
        assertBufferAfterUse(fixture, false);

        // salt가 있으면 레거시 접두사 조합은 유지되며 비교는 여전히 정확히 일치해야 한다.
        assertThat(passwordEncoder.matches(fixture.input(), "salt:", "salt:MixedCase"))
                .isTrue();
        assertThat(passwordEncoder.matches("MixedCase", "salt:", "SALT:MixedCase"))
                .isFalse();
        assertBufferAfterUse(fixture, true);
    }

    @Test
    void ordinaryEncoderRejectsMissingOrMalformedVerificationInputs() {
        IPasswordEncoder passwordEncoder = new DefaultPasswordEncoder();

        // 조회된 원본 또는 저장 표현이 없으면 salt 유무와 관계없이 일치하지 않는다.
        assertThat(passwordEncoder.matches(null, SHA512_HASH)).isFalse();
        assertThat(passwordEncoder.matches(null, "salt:", SHA512_HASH)).isFalse();
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, null)).isFalse();
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, "salt:", "")).isFalse();
        assertThat(passwordEncoder.matches(SHA512_PASSWORD, "g" + SHA512_HASH.substring(1)))
                .isFalse();
        assertThat(passwordEncoder.encode(SHA512_PASSWORD, null)).isEqualTo(SHA512_HASH);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"*", "="})
    void pbkdf2RejectsMissingOrMalformedSalt(String salt) {
        IPasswordEncoder passwordEncoder = createPbkdf2Encoder();

        // 검증은 false로 거부하고, 인코딩은 호출자의 인자 오류를 알린다.
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, salt, PBKDF2_HASH)).isFalse();
        assertThatIllegalArgumentException().isThrownBy(() -> passwordEncoder.encode(PBKDF2_PASSWORD, salt));
    }

    @Test
    void pbkdf2ChecksTheCanonicalStoredRepresentation() {
        IPasswordEncoder passwordEncoder = createPbkdf2Encoder();

        // salt의 기존 패딩 형태는 사용할 수 있지만 저장 해시는 패딩 없는 정규 표현만 허용한다.
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT + "==", PBKDF2_HASH))
                .isTrue();
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT, PBKDF2_HASH + "="))
                .isFalse();
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT, "*" + PBKDF2_HASH.substring(1)))
                .isFalse();
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT, PBKDF2_HASH.toUpperCase(Locale.ROOT)))
                .isFalse();
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT, null)).isFalse();
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT, "")).isFalse();
        assertThat(passwordEncoder.matches(null, PBKDF2_SALT, PBKDF2_HASH)).isFalse();
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_HASH)).isFalse();
        assertThatThrownBy(() -> passwordEncoder.encode(PBKDF2_PASSWORD))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatIllegalArgumentException().isThrownBy(() -> passwordEncoder.encode(null, PBKDF2_SALT));
    }

    @Test
    void pbkdf2PropagatesBackendFailureAndClearsOwnedInputs() {
        // 유효한 입력으로 의도적인 서비스 예외를 내고 예외와 인코더가 소유한 배열의 정리를 확인한다.
        FailingCryptoService cryptoService = new FailingCryptoService();
        IPasswordEncoder passwordEncoder = new PBKDF2PasswordEncoder(cryptoService, "PBKDF2WithHmacSHA256", 256, 1);
        BufferFixture fixture = bufferFixture(BufferKind.WRAP, PBKDF2_PASSWORD);

        assertThatThrownBy(() -> passwordEncoder.matches(fixture.input(), PBKDF2_SALT, PBKDF2_HASH))
                .isSameAs(cryptoService.failure);
        assertThat(cryptoService.password).containsOnly('\0');
        assertThat(cryptoService.salt).containsOnly((byte) 0);
        assertBufferAfterUse(fixture, false);
    }

    @Test
    void rejectsUnsupportedSettingsAtConstruction() {
        DefaultCryptoService cryptoService = new DefaultCryptoService();

        // 미지원 이름이나 양수가 아닌 KDF 설정은 계산을 시도하기 전에 거부한다.
        assertThatIllegalArgumentException().isThrownBy(() -> new DefaultPasswordEncoder(null, "unsupported"));
        assertThatIllegalArgumentException().isThrownBy(() -> new DefaultPasswordEncoder(null, null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new DefaultPasswordEncoder(null, PasswdConst.SHA_512, "unsupported"));
        assertThatIllegalArgumentException().isThrownBy(() -> new PBKDF2PasswordEncoder(null));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PBKDF2PasswordEncoder(cryptoService, "unsupported", 256, 1));
        assertThatIllegalArgumentException().isThrownBy(() -> new PBKDF2PasswordEncoder(cryptoService, null, 256, 1));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PBKDF2PasswordEncoder(cryptoService, "PBKDF2WithHmacSHA256", 0, 1));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PBKDF2PasswordEncoder(cryptoService, "PBKDF2WithHmacSHA256", 255, 1));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new PBKDF2PasswordEncoder(cryptoService, "PBKDF2WithHmacSHA256", 256, 0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PBKDF2WithHmacSHA1", "pbkdf2withhmacsha256", "PBKDF2WithHmacSHA512"})
    void acceptsTheCryptoServicePbkdf2Mappings(String algorithm) {
        // 지원 매핑은 실제 서비스에서 계산 가능하며 비트 길이는 결과 바이트 길이로 적용된다.
        IPasswordEncoder passwordEncoder = new PBKDF2PasswordEncoder(new DefaultCryptoService(), algorithm, 128, 1);
        String encoded = passwordEncoder.encode(PBKDF2_PASSWORD, PBKDF2_SALT);
        assertThat(Base64.getUrlDecoder().decode(encoded)).hasSize(16);
        assertThat(passwordEncoder.matches(PBKDF2_PASSWORD, PBKDF2_SALT, encoded))
                .isTrue();
    }

    @Test
    void reportsTheDefaultPbkdf2Algorithm() {
        // 보호된 조회 메서드가 상위 인코더의 SHA-512가 아닌 PBKDF2 기본값을 반환해야 한다.
        InspectablePbkdf2PasswordEncoder passwordEncoder =
                new InspectablePbkdf2PasswordEncoder(new DefaultCryptoService());
        assertThat(passwordEncoder.configuredAlgorithm()).isEqualTo("PBKDF2WithHmacSHA512");
    }

    @Test
    void reportsTheConfiguredPbkdf2Algorithm() {
        // 조회 결과에는 생성자가 선택한 PBKDF2 알고리즘이 반영되어야 한다.
        String algorithm = "PBKDF2WithHmacSHA256";
        InspectablePbkdf2PasswordEncoder passwordEncoder =
                new InspectablePbkdf2PasswordEncoder(new DefaultCryptoService(), algorithm);
        assertThat(passwordEncoder.configuredAlgorithm()).isEqualTo(algorithm);
    }

    private static BufferFixture bufferFixture(BufferKind kind, String password) {
        // 수용 범위의 양옆에 표식 문자를 두어 슬라이스 바깥까지 보존되는지 확인한다.
        String content = kind == BufferKind.FULL ? password : "<[" + password + "]>";
        int offset = kind == BufferKind.FULL ? 0 : 2;
        CharBuffer storage = kind == BufferKind.DIRECT
                ? ByteBuffer.allocateDirect(content.length() * Character.BYTES).asCharBuffer()
                : CharBuffer.allocate(content.length());
        storage.put(content).clear();

        CharBuffer input = switch (kind) {
            case WRAP -> CharBuffer.wrap(storage.array(), offset, password.length());
            case SLICE -> storage.slice(1, content.length() - 2);
            case READ_ONLY -> storage.asReadOnlyBuffer();
            default -> storage.duplicate();
        };
        int start = kind == BufferKind.SLICE ? 1 : offset;
        int mark = Math.max(0, start - 1);
        input.limit(start + password.length()).position(mark).mark().position(start);
        return new BufferFixture(input, storage, content, offset, start, input.limit(), mark);
    }

    private static void assertBufferAfterUse(BufferFixture fixture, boolean erased) {
        CharBuffer input = fixture.input();
        assertThat(input.position()).isEqualTo(fixture.position());
        assertThat(input.limit()).isEqualTo(fixture.limit());
        assertThat(input.duplicate().reset().position()).isEqualTo(fixture.mark());
        String original = fixture.original();
        int length = fixture.limit() - fixture.position();
        int end = fixture.offset() + length;
        String expected = erased
                ? original.substring(0, fixture.offset()) + "\0".repeat(length) + original.substring(end)
                : original;
        assertThat(fixture.storage().toString()).isEqualTo(expected);
    }

    private static IPasswordEncoder createPbkdf2Encoder() {
        // 기존 기준값의 알고리즘, 비트 길이, 반복 횟수를 그대로 사용한다.
        return new PBKDF2PasswordEncoder(new DefaultCryptoService(), "PBKDF2WithHmacSHA256", 256, 600000);
    }

    private enum BufferKind {
        FULL,
        WRAP,
        SLICE,
        READ_ONLY,
        DIRECT
    }

    private record BufferFixture(
            CharBuffer input, CharBuffer storage, String original, int offset, int position, int limit, int mark) {}

    private static final class InspectablePbkdf2PasswordEncoder extends PBKDF2PasswordEncoder {
        private InspectablePbkdf2PasswordEncoder(DefaultCryptoService cryptoService) {
            super(cryptoService);
        }

        private InspectablePbkdf2PasswordEncoder(DefaultCryptoService cryptoService, String algorithm) {
            super(cryptoService, algorithm, 256, 1);
        }

        private String configuredAlgorithm() {
            return getAlgorithm();
        }
    }

    private static final class FailingCryptoService extends DefaultCryptoService {
        private final IllegalArgumentException failure = new IllegalArgumentException("fixture backend failure");
        private char[] password;
        private byte[] salt;

        @Override
        public CryptoResult hashPBKDF2(String algorithm, char[] password, byte[] salt, int keyLength, int repeatCount) {
            this.password = password;
            this.salt = salt;
            throw failure;
        }
    }
}
