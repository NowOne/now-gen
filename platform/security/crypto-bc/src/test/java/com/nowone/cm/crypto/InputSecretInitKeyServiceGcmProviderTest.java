package com.nowone.cm.crypto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.key.InputKeyHolder;
import com.nowone.cm.crypto.key.impl.InputSecretInitKeyService;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.util.ClrUtil;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import org.bouncycastle.crypto.InvalidCipherTextException;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

class InputSecretInitKeyServiceGcmProviderTest {

    private static final HexFormat HEX = HexFormat.of();
    private static final int IV_BYTES = 12;
    private static final int SALT_BYTES = 16;
    private static final int TAG_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 600_000;
    private static final int KEY_BITS = 256;

    @ParameterizedTest
    @EnumSource(Profile.class)
    void authenticatesNewRecordsAndAcceptsOnlyMatchingLegacyIv(Profile profile) throws GeneralSecurityException {
        char[] password = {'t', 'e', 's', 't', '-', 'o', 'n', 'l', 'y'};
        byte[] plaintext = {21, 34, 55, 89};
        List<char[]> holderCopies = new ArrayList<>();

        try {
            InputKeyHolder inputKeyHolder = mock(InputKeyHolder.class);
            when(inputKeyHolder.getPassword()).thenAnswer(invocation -> {
                char[] copy = password.clone();
                holderCopies.add(copy);
                return copy;
            });

            // 같은 테스트 스레드의 싱글턴 조회만 대체한다. 실제 키·salt 파생과 직렬화는 그대로 실행한다.
            try (MockedStatic<InputKeyHolder> holderLookup = mockStatic(InputKeyHolder.class)) {
                holderLookup.when(InputKeyHolder::getInstance).thenReturn(inputKeyHolder);
                verifyNewRecord(profile, password, plaintext);
                verifyLegacyRecords(profile, password, plaintext);
            }
        } finally {
            holderCopies.forEach(ClrUtil::clear);
            ClrUtil.clear(password);
            ClrUtil.clear(plaintext);
        }
    }

    private static void verifyNewRecord(Profile profile, char[] password, byte[] plaintext)
            throws GeneralSecurityException {
        InputSecretInitKeyService writer = new InputSecretInitKeyService(profile.newCryptoService(), profile.algorithm);
        byte[] writerInput = plaintext.clone();
        byte[] independentlyDecrypted = null;
        try {
            String stored = writer.encrypt(writerInput, null);
            // 작성 인스턴스의 파생 키 캐시를 재사용하지 않고 저장된 salt를 새 인스턴스가 읽는다.
            assertServiceRead(profile, stored, plaintext);
            try (StoredRecord record = parse(stored)) {
                independentlyDecrypted =
                        runJca(profile, Cipher.DECRYPT_MODE, password, record.salt(), record.iv(), record.ciphertext());
                assertTrue(Arrays.equals(plaintext, independentlyDecrypted), "독립 JCA 인증·복호화 결과가 일치해야 한다.");
            }
        } finally {
            writer.clear();
            ClrUtil.clear(writerInput);
            ClrUtil.clear(independentlyDecrypted);
        }
    }

    private static void verifyLegacyRecords(Profile profile, char[] password, byte[] plaintext)
            throws GeneralSecurityException {
        byte[] salt = new byte[SALT_BYTES];
        Arrays.fill(salt, (byte) 13);
        byte[] iv = new byte[IV_BYTES];
        Arrays.fill(iv, (byte) 17);
        byte[] otherIv = iv.clone();
        otherIv[0] ^= 1;
        byte[] ciphertext = null;
        try {
            // 서비스가 아닌 JCA로 정상 레코드를 만들고, 거부 사례에는 저장 IV 필드만 바꾼다.
            ciphertext = runJca(profile, Cipher.ENCRYPT_MODE, password, salt, iv, plaintext);
            assertServiceRead(profile, encode(ciphertext, iv, salt), plaintext);
            assertAuthenticationFailure(profile, encode(ciphertext, otherIv, salt));
        } finally {
            ClrUtil.clear(ciphertext);
            ClrUtil.clear(otherIv);
            ClrUtil.clear(iv);
            ClrUtil.clear(salt);
        }
    }

    private static void assertServiceRead(Profile profile, String stored, byte[] plaintext) {
        InputSecretInitKeyService reader = new InputSecretInitKeyService(profile.newCryptoService(), profile.algorithm);
        byte[] decrypted = null;
        try {
            decrypted = reader.decrypt(stored);
            assertTrue(Arrays.equals(plaintext, decrypted), "새 읽기 인스턴스의 복호화 결과가 일치해야 한다.");
        } finally {
            reader.clear();
            ClrUtil.clear(decrypted);
        }
    }

    private static void assertAuthenticationFailure(Profile profile, String stored) {
        CountingDecrypt countingDecrypt = profile == Profile.JDK_AES ? new CountingJdk() : new CountingBc();
        InputSecretInitKeyService reader =
                new InputSecretInitKeyService(countingDecrypt.cryptoService(), profile.algorithm);
        try {
            // 실제 제공자 호출에 위임하며 인증 실패 이후 다른 IV나 모드로 재시도하지 않는지 센다.
            CmException failure = assertThrowsExactly(CmException.class, () -> ClrUtil.clear(reader.decrypt(stored)));
            assertTrue(profile.authenticationFailure.isInstance(failure.getCause()), "제공자의 인증 실패가 전달되어야 한다.");
            assertEquals(1, countingDecrypt.decryptCalls(), "인증 실패 후 재시도하지 않아야 한다.");
        } finally {
            reader.clear();
        }
    }

    private static byte[] runJca(Profile profile, int mode, char[] password, byte[] salt, byte[] iv, byte[] input)
            throws GeneralSecurityException {
        char[] passwordCopy = password.clone();
        PBEKeySpec pbeKeySpec = new PBEKeySpec(passwordCopy, salt, PBKDF2_ITERATIONS, KEY_BITS);
        byte[] key = null;
        try {
            // 서비스 파생 키를 참조하지 않고 저장 salt로 키를 구한다. ARIA만 로컬 BC 인스턴스를 지정한다.
            key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(pbeKeySpec)
                    .getEncoded();
            Cipher cipher = profile == Profile.BC_ARIA
                    ? Cipher.getInstance("ARIA/GCM/NoPadding", new BouncyCastleProvider())
                    : Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(key, profile.keyAlgorithm), new GCMParameterSpec(TAG_BITS, iv));
            return cipher.doFinal(input);
        } finally {
            pbeKeySpec.clearPassword();
            ClrUtil.clear(passwordCopy);
            ClrUtil.clear(key);
        }
    }

    private static StoredRecord parse(String stored) {
        String[] fields = stored.split("\\.", -1);
        assertEquals(3, fields.length);
        assertTrue(
                Arrays.stream(fields).allMatch(field -> field.matches("(?:[0-9a-fA-F]{2})+")),
                "저장 필드는 비어 있지 않은 HEX여야 한다.");
        assertEquals(IV_BYTES * 2, fields[1].length());
        assertEquals(SALT_BYTES * 2, fields[2].length());
        return new StoredRecord(HEX.parseHex(fields[0]), HEX.parseHex(fields[1]), HEX.parseHex(fields[2]));
    }

    private static String encode(byte[] ciphertext, byte[] iv, byte[] salt) {
        return HEX.formatHex(ciphertext) + "." + HEX.formatHex(iv) + "." + HEX.formatHex(salt);
    }

    private record StoredRecord(byte[] ciphertext, byte[] iv, byte[] salt) implements AutoCloseable {
        @Override
        public void close() {
            ClrUtil.clear(ciphertext);
            ClrUtil.clear(iv);
            ClrUtil.clear(salt);
        }
    }

    private enum Profile {
        JDK_AES(CryptoEnum.BLOCK_AES_GCM_NOPAD, "AES", AEADBadTagException.class),
        BC_AES(CryptoEnum.BLOCK_AES_GCM_NOPAD, "AES", InvalidCipherTextException.class),
        BC_ARIA(CryptoEnum.BLOCK_ARIA_GCM_NOPAD, "ARIA", InvalidCipherTextException.class);

        private final String algorithm;
        private final String keyAlgorithm;
        private final Class<? extends Throwable> authenticationFailure;

        Profile(String algorithm, String keyAlgorithm, Class<? extends Throwable> authenticationFailure) {
            this.algorithm = algorithm;
            this.keyAlgorithm = keyAlgorithm;
            this.authenticationFailure = authenticationFailure;
        }

        private CryptoService newCryptoService() {
            return this == JDK_AES ? new DefaultCryptoService() : new BouncyCastleCryptoService();
        }
    }

    private interface CountingDecrypt {
        /** 호출을 세면서 실제 제공자 구현에 위임하는 서비스를 반환한다. */
        CryptoService cryptoService();

        /** 현재 테스트의 복호화 호출 수를 반환한다. */
        int decryptCalls();
    }

    private static final class CountingJdk extends DefaultCryptoService implements CountingDecrypt {
        private int decryptCalls;

        @Override
        public CryptoResult decrypt(CryptoParam cryptoParam) {
            decryptCalls++;
            return super.decrypt(cryptoParam);
        }

        @Override
        public CryptoService cryptoService() {
            return this;
        }

        @Override
        public int decryptCalls() {
            return decryptCalls;
        }
    }

    private static final class CountingBc extends BouncyCastleCryptoService implements CountingDecrypt {
        private int decryptCalls;

        @Override
        public CryptoResult decrypt(CryptoParam cryptoParam) {
            decryptCalls++;
            return super.decrypt(cryptoParam);
        }

        @Override
        public CryptoService cryptoService() {
            return this;
        }

        @Override
        public int decryptCalls() {
            return decryptCalls;
        }
    }
}
