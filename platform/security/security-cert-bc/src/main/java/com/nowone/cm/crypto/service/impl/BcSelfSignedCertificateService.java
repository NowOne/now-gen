package com.nowone.cm.crypto.service.impl;

import com.nowone.cm.crypto.service.abst.AbstractSelfSignedCertificateService;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import java.io.IOException;
import java.math.BigInteger;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.Provider;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.AlgorithmIdentifier;
import org.bouncycastle.asn1.x509.AuthorityKeyIdentifier;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.asn1.x509.SubjectKeyIdentifier;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.cert.X509ExtensionUtils;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.DigestCalculator;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.bc.BcDigestCalculatorProvider;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;

/**
 * Bouncy Castle을 이용한 X.509 v3 자체 서명 인증서 생성 서비스 구현체.
 *
 * <p>전달받은 공개키와 개인키 쌍 및 서명 알고리즘을 이용하여
 * 인증 기관(CA) 인증서 또는 최종 엔티티 인증서를 생성한다.</p>
 *
 * <p>생성되는 인증서에는 다음 확장 필드가 포함된다.</p>
 *
 * <ul>
 *     <li>Subject Key Identifier(SKI): 주체 키 식별자</li>
 *     <li>Authority Key Identifier(AKI): 발급자 키 식별자</li>
 *     <li>Basic Constraints: 인증 기관 여부 및 기본 제약 조건</li>
 *     <li>Key Usage: 공개키의 사용 용도</li>
 * </ul>
 *
 * <p>인증서 생성 후 전달받은 공개키를 이용하여 서명의
 * 유효성을 검증한 뒤 인증서를 반환한다.</p>
 *
 * @see AbstractSelfSignedCertificateService
 * @see X509Certificate
 * @see BouncyCastleProvider
 */
public class BcSelfSignedCertificateService extends AbstractSelfSignedCertificateService {

    /**
     * 인증서 서명, 변환 및 서명 검증에 사용하는
     * Bouncy Castle 보안 프로바이더.
     */
    private static final Provider BC_PROVIDER = new BouncyCastleProvider();

    /**
     * 인증서 일련번호 생성에 사용하는 암호학적으로 안전한 난수 생성기.
     */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    /**
     * 인증서 일련번호의 비트 길이.
     *
     * <p>양의 정수에 대한 부호 비트를 고려하여 ASN.1 DER 정수의
     * 값 부분이 최대 20바이트를 초과하지 않도록 159비트로 설정한다.</p>
     */
    private static final int SERIAL_NUMBER_BITS = 159;

    /**
     * 주체 키 식별자(SKI) 및 발급자 키 식별자(AKI)
     * 생성에 사용하는 SHA-256 해시 알고리즘.
     *
     * <p>인증서 서명에 사용하는 알고리즘과는 독립적으로 동작한다.</p>
     */
    private static final AlgorithmIdentifier KEY_ID_DIGEST_ALGORITHM =
            new AlgorithmIdentifier(NISTObjectIdentifiers.id_sha256);

    /**
     * 자체 서명된 최종 엔티티 X.509 v3 인증서를 생성한다.
     *
     * <p>인증 기관 여부를 별도로 지정하지 않으면
     * 기본적으로 CA가 아닌 인증서를 생성하며,
     * 공개키의 사용 용도를 디지털 서명으로 설정한다.</p>
     *
     * @param dn 인증서 주체 및 발급자의 고유 이름(Distinguished Name)
     * @param keyPair 인증서 생성에 사용하는 공개키와 개인키 쌍
     * @param days 인증서 유효기간(일 단위, 양수)
     * @param algorithm 인증서 서명 알고리즘
     * @return 생성 및 서명 검증이 완료된 자체 서명 인증서
     * @throws IllegalArgumentException 입력값이 유효하지 않은 경우
     * @throws NullPointerException 키 쌍, 공개키 또는 개인키가 null인 경우
     * @throws CmException 인증서 생성 또는 서명 검증 과정에서
     *         처리 대상 암호화 관련 예외가 발생한 경우
     */
    @Override
    public X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm) {

        return generate(dn, keyPair, days, algorithm, false);
    }

    /**
     * 인증 기관 여부를 지정하여 자체 서명된 X.509 v3 인증서를 생성한다.
     *
     * <p>자체 서명 인증서는 주체와 발급자의 고유 이름이 동일하며,
     * 전달받은 개인키를 이용하여 서명하고 공개키를 이용하여 검증한다.</p>
     *
     * <p>인증서의 유효기간은 생성 시점부터 지정된 일수까지 설정한다.
     * 1일은 24시간을 기준으로 계산한다.</p>
     *
     * @param dn 인증서 주체 및 발급자의 고유 이름(Distinguished Name)
     * @param keyPair 인증서 생성에 사용하는 공개키와 개인키 쌍
     * @param days 인증서 유효기간(일 단위, 양수)
     * @param algorithm 인증서 서명 알고리즘
     *        (예: SHA256withRSA, SHA256withECDSA)
     * @param isCA 인증 기관 여부.
     *        {@code true}이면 CA 인증서,
     *        {@code false}이면 최종 엔티티 인증서를 생성한다.
     * @return 생성 및 서명 검증이 완료된 자체 서명 인증서
     * @throws IllegalArgumentException 입력값이 유효하지 않은 경우
     * @throws NullPointerException 키 쌍, 공개키 또는 개인키가 null인 경우
     * @throws CmException 인증서 생성 또는 서명 검증 과정에서
     *         처리 대상 암호화 관련 예외가 발생한 경우
     */
    @Override
    public X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm, boolean isCA) {

        validateArguments(dn, keyPair, days, algorithm);

        final X500Name subject = new X500Name(dn);

        final Instant now = Instant.now();
        final Date notBefore = Date.from(now);
        final Date notAfter = Date.from(now.plus(Duration.ofDays(days)));

        try {
            final ContentSigner contentSigner = new JcaContentSignerBuilder(algorithm)
                    .setProvider(BC_PROVIDER)
                    .build(keyPair.getPrivate());

            final X509v3CertificateBuilder certificateBuilder = new JcaX509v3CertificateBuilder(
                    subject, generateSerialNumber(), notBefore, notAfter, subject, keyPair.getPublic());

            addExtensions(certificateBuilder, keyPair.getPublic(), isCA);

            final X509Certificate certificate = new JcaX509CertificateConverter()
                    .setProvider(BC_PROVIDER)
                    .getCertificate(certificateBuilder.build(contentSigner));

            certificate.verify(keyPair.getPublic(), BC_PROVIDER);

            return certificate;

        } catch (GeneralSecurityException | OperatorCreationException | IOException e) {

            throw new CmException(CmErrorCode.CRYPTO_ERROR, e);
        }
    }

    /**
     * 인증서 빌더에 X.509 v3 확장 필드를 추가한다.
     *
     * <p>자체 서명 인증서는 주체와 발급자의 공개키가 동일하므로
     * 주체 키 식별자(SKI)를 생성한 후 해당 값을
     * 발급자 키 식별자(AKI) 생성에 재사용한다.</p>
     *
     * <p>추가되는 확장 필드와 중요도는 다음과 같다.</p>
     *
     * <ul>
     *     <li>Subject Key Identifier: 비필수 확장 필드(non-critical)</li>
     *     <li>Authority Key Identifier: 비필수 확장 필드(non-critical)</li>
     *     <li>Basic Constraints: 중요 확장 필드(critical)</li>
     *     <li>Key Usage: 중요 확장 필드(critical)</li>
     * </ul>
     *
     * @param builder 확장 필드를 추가할 인증서 빌더
     * @param publicKey 키 식별자 생성에 사용하는 공개키
     * @param isCA 인증 기관 여부.
     *        {@code true}이면 CA 인증서,
     *        {@code false}이면 최종 엔티티 인증서
     * @throws OperatorCreationException 해시 계산기를 생성할 수 없는 경우
     * @throws IOException 확장 필드 인코딩 과정에서 오류가 발생한 경우
     */
    private static void addExtensions(X509v3CertificateBuilder builder, PublicKey publicKey, boolean isCA)
            throws OperatorCreationException, IOException {

        final SubjectPublicKeyInfo publicKeyInfo = SubjectPublicKeyInfo.getInstance(publicKey.getEncoded());

        final X509ExtensionUtils extensionUtils = createExtensionUtils();

        final SubjectKeyIdentifier subjectKeyIdentifier = extensionUtils.createSubjectKeyIdentifier(publicKeyInfo);

        final AuthorityKeyIdentifier authorityKeyIdentifier =
                new AuthorityKeyIdentifier(subjectKeyIdentifier.getKeyIdentifier());

        builder.addExtension(Extension.subjectKeyIdentifier, false, subjectKeyIdentifier);

        builder.addExtension(Extension.authorityKeyIdentifier, false, authorityKeyIdentifier);

        builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(isCA));

        builder.addExtension(Extension.keyUsage, true, createKeyUsage(isCA));
    }

    /**
     * 인증 기관 여부에 따라 공개키의 사용 용도를 설정한다.
     *
     * <p>인증서 유형에 따른 공개키의 사용 용도는 다음과 같다.</p>
     *
     * <ul>
     *     <li>CA 인증서: 인증서 서명(keyCertSign),
     *         인증서 폐기 목록 서명(cRLSign)</li>
     *     <li>최종 엔티티 인증서: 디지털 서명(digitalSignature)</li>
     * </ul>
     *
     * <p>최종 엔티티 인증서의 키 암호화, 키 합의 등
     * 추가적인 사용 용도는 설정하지 않는다.</p>
     *
     * @param isCA 인증 기관 여부.
     *        {@code true}이면 CA 인증서,
     *        {@code false}이면 최종 엔티티 인증서
     * @return 인증서 유형에 따라 설정된 Key Usage 확장 필드 값
     * @see KeyUsage
     */
    private static KeyUsage createKeyUsage(boolean isCA) {

        if (isCA) {
            return new KeyUsage(KeyUsage.keyCertSign | KeyUsage.cRLSign);
        }

        return new KeyUsage(KeyUsage.digitalSignature);
    }

    /**
     * SHA-256 해시 알고리즘을 사용하는 X.509 확장 필드
     * 생성 유틸리티를 생성한다.
     *
     * <p>주체 키 식별자(SKI) 및 발급자 키 식별자(AKI)
     * 생성에 사용한다.</p>
     *
     * <p>해시 계산기의 가변 상태가 여러 스레드에서 공유되는 것을
     * 방지하기 위해 호출할 때마다 새로운 인스턴스를 생성한다.</p>
     *
     * @return SHA-256 해시 계산기가 설정된 X.509 확장 필드 생성 유틸리티
     * @throws OperatorCreationException 해시 계산기를 생성할 수 없는 경우
     */
    private static X509ExtensionUtils createExtensionUtils() throws OperatorCreationException {

        final DigestCalculator digestCalculator = new BcDigestCalculatorProvider().get(KEY_ID_DIGEST_ALGORITHM);

        return new X509ExtensionUtils(digestCalculator);
    }

    /**
     * 암호학적으로 안전한 난수를 이용하여 인증서 일련번호를 생성한다.
     *
     * <p>최상위 비트를 1로 설정하여 항상 양수인
     * 159비트 길이의 일련번호를 생성한다.
     * 나머지 158비트는 암호학적으로 안전한 난수로 구성된다.</p>
     *
     * <p>일련번호의 충돌 가능성은 매우 낮지만,
     * 기존에 발급된 인증서와의 일련번호 중복 여부를
     * 별도로 검증하지는 않는다.</p>
     *
     * @return 양의 159비트 인증서 일련번호
     * @see SecureRandom
     */
    private static BigInteger generateSerialNumber() {

        return new BigInteger(SERIAL_NUMBER_BITS, SECURE_RANDOM).setBit(SERIAL_NUMBER_BITS - 1);
    }

    /**
     * 자체 서명 인증서 생성에 필요한 입력값의 유효성을 검증한다.
     *
     * <p>다음 항목에 대해 기본적인 유효성 검증을 수행한다.</p>
     *
     * <ul>
     *     <li>고유 이름(DN)이 null 또는 공백인지 여부</li>
     *     <li>키 쌍이 null인지 여부</li>
     *     <li>공개키 및 개인키가 null인지 여부</li>
     *     <li>공개키의 인코딩 가능 여부</li>
     *     <li>인증서 유효기간이 양수인지 여부</li>
     *     <li>서명 알고리즘이 null 또는 공백인지 여부</li>
     * </ul>
     *
     * <p>키의 암호학적 강도, 서명 알고리즘의 보안 적합성,
     * 고유 이름의 구문 및 공개키와 개인키의 일치 여부는
     * 이 메서드에서 검증하지 않는다.</p>
     *
     * @param dn 검증할 인증서의 고유 이름
     * @param keyPair 검증할 공개키와 개인키 쌍
     * @param days 검증할 인증서 유효기간
     * @param algorithm 검증할 인증서 서명 알고리즘
     * @throws IllegalArgumentException 고유 이름 또는 서명 알고리즘이
     *         null이나 공백인 경우, 유효기간이 양수가 아닌 경우,
     *         또는 공개키의 인코딩 값을 얻을 수 없는 경우
     * @throws NullPointerException 키 쌍, 공개키 또는 개인키가 null인 경우
     */
    private static void validateArguments(String dn, KeyPair keyPair, int days, String algorithm) {

        if (dn == null || dn.trim().isEmpty()) {
            throw new IllegalArgumentException("Distinguished name must not be empty.");
        }

        Objects.requireNonNull(keyPair, "KeyPair must not be null.");

        Objects.requireNonNull(keyPair.getPublic(), "Public key must not be null.");

        Objects.requireNonNull(keyPair.getPrivate(), "Private key must not be null.");

        if (keyPair.getPublic().getEncoded() == null) {
            throw new IllegalArgumentException("Public key must support encoding.");
        }

        if (days <= 0) {
            throw new IllegalArgumentException("Validity days must be greater than zero.");
        }

        if (algorithm == null || algorithm.trim().isEmpty()) {
            throw new IllegalArgumentException("Signature algorithm must not be empty.");
        }
    }
}
