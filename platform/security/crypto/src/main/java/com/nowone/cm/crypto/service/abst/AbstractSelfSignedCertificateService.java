package com.nowone.cm.crypto.service.abst;

import com.nowone.cm.crypto.service.SelfSignedCertificateService;
import com.nowone.cm.crypto.util.PemUtil;
import java.security.KeyPair;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;

/**
 * 자체 서명 인증서 생성 서비스의 추상 클래스.
 *
 * <p>자체 서명 인증서 생성에 필요한 공통 기능을 제공하며,
 * 구체적인 인증서 생성 로직은 하위 클래스에서 구현한다.</p>
 *
 * <p>기본 서명 알고리즘을 사용하는 인증서 생성 기능과
 * 생성된 인증서를 PEM 형식으로 변환하는 기능을 제공한다.</p>
 *
 * @see SelfSignedCertificateService
 * @see X509Certificate
 * @see PemUtil
 */
public abstract class AbstractSelfSignedCertificateService implements SelfSignedCertificateService {

    /**
     * 인증서 생성 시 사용하는 기본 서명 알고리즘.
     *
     * <p>SHA-256 해시 알고리즘과 RSA 서명 알고리즘을 사용한다.
     * 해당 알고리즘을 사용하려면 RSA 키 쌍이 필요하다.</p>
     */
    private static final String DEFAULT_SIGNATURE_ALGORITHM = "SHA256withRSA";

    /**
     * 인증서를 PEM(Privacy-Enhanced Mail) 형식의 문자열로 변환한다.
     *
     * <p>인증서의 PEM 변환은 {@link PemUtil}에 위임한다.</p>
     *
     * @param cert PEM 형식으로 변환할 인증서
     * @return PEM 형식으로 인코딩된 인증서 문자열
     */
    protected String convertToPem(Certificate cert) {
        return PemUtil.convertToPem(cert);
    }

    /**
     * 기본 서명 알고리즘을 사용하여 자체 서명 X.509 인증서를 생성한다.
     *
     * <p>서명 알고리즘을 별도로 지정하지 않은 경우
     * {@link #DEFAULT_SIGNATURE_ALGORITHM}을 사용한다.</p>
     *
     * <p>실제 인증서 생성 및 입력값 검증은 하위 클래스의
     * 인증서 생성 메서드에 위임한다.</p>
     *
     * @param dn 인증서 주체 및 발급자의 고유 이름(Distinguished Name)
     * @param pair 인증서 생성에 사용하는 RSA 공개키와 개인키 쌍
     * @param days 인증서 유효기간(일 단위, 양수)
     * @return 생성된 자체 서명 X.509 인증서
     */
    @Override
    public X509Certificate generate(String dn, KeyPair pair, int days) {

        return generate(dn, pair, days, DEFAULT_SIGNATURE_ALGORITHM);
    }

    /**
     * 기본 서명 알고리즘을 사용하여 자체 서명 인증서를 생성하고
     * PEM 형식의 문자열로 반환한다.
     *
     * @param dn 인증서 주체 및 발급자의 고유 이름(Distinguished Name)
     * @param pair 인증서 생성에 사용하는 RSA 공개키와 개인키 쌍
     * @param days 인증서 유효기간(일 단위, 양수)
     * @return PEM 형식으로 인코딩된 자체 서명 인증서 문자열
     * @see #generate(String, KeyPair, int)
     * @see #convertToPem(Certificate)
     */
    @Override
    public String generateToPem(String dn, KeyPair pair, int days) {

        return convertToPem(generate(dn, pair, days));
    }

    /**
     * 지정된 서명 알고리즘을 사용하여 자체 서명 인증서를 생성하고
     * PEM 형식의 문자열로 반환한다.
     *
     * <p>서명 알고리즘은 전달받은 키 쌍의 알고리즘과
     * 호환되어야 한다.</p>
     *
     * @param dn 인증서 주체 및 발급자의 고유 이름(Distinguished Name)
     * @param pair 인증서 생성에 사용하는 공개키와 개인키 쌍
     * @param days 인증서 유효기간(일 단위, 양수)
     * @param algorithm 인증서 서명 알고리즘
     *        (예: {@code SHA256withRSA}, {@code SHA256withECDSA})
     * @return PEM 형식으로 인코딩된 자체 서명 인증서 문자열
     * @see #generate(String, KeyPair, int, String)
     * @see #convertToPem(Certificate)
     */
    @Override
    public String generateToPem(String dn, KeyPair pair, int days, String algorithm) {

        return convertToPem(generate(dn, pair, days, algorithm));
    }
}
