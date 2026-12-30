package com.nowone.cm.crypto.service;

import java.security.KeyPair;
import java.security.cert.X509Certificate;

public interface SelfSignedCertificateService {

    /**
     * 자체 서명 X.509 인증서를 생성한다. {@code AbstractSelfSignedCertificateService}의
     * 기본 서명 알고리즘은 {@code SHA256withRSA}이며 RSA 키 쌍이 필요하다.
     * {@code BcSelfSignedCertificateService}는 CA 여부를 생략하면 최종 엔티티 인증서를 생성한다.
     *
     * @param dn 인증서 주체와 발급자에 공통으로 사용하는 고유 이름(DN)
     * @param pair 기본 서명 알고리즘에 사용하는 RSA 공개키와 개인키 쌍
     * @param days 생성 시점부터의 유효기간(일 단위, 양수)
     * @return 생성된 자체 서명 X.509 인증서
     */
    X509Certificate generate(String dn, KeyPair pair, int days);

    /**
     * 지정한 서명 알고리즘으로 자체 서명 X.509 인증서를 생성한다.
     * {@code BcSelfSignedCertificateService}는 CA 여부를 생략하면 최종 엔티티 인증서를 생성한다.
     *
     * @param dn 인증서 주체와 발급자에 공통으로 사용하는 고유 이름(DN)
     * @param pair 지정한 서명 알고리즘과 호환되는 공개키와 개인키 쌍
     * @param days 생성 시점부터의 유효기간(일 단위, 양수)
     * @param algorithm 서명에 사용할 알고리즘(예: {@code SHA256withRSA})
     * @return 생성된 자체 서명 X.509 인증서
     */
    X509Certificate generate(String dn, KeyPair pair, int days, String algorithm);

    /**
     * 지정한 서명 알고리즘과 CA 여부로 자체 서명 X.509 인증서를 생성한다.
     *
     * @param dn 인증서 주체와 발급자에 공통으로 사용하는 고유 이름(DN)
     * @param keyPair 지정한 서명 알고리즘과 호환되는 공개키와 개인키 쌍
     * @param days 생성 시점부터의 유효기간(일 단위, 양수)
     * @param algorithm 서명에 사용할 알고리즘(예: {@code SHA256withRSA})
     * @param isCA {@code true}이면 CA 인증서, {@code false}이면 최종 엔티티 인증서
     * @return 생성된 자체 서명 X.509 인증서
     */
    X509Certificate generate(String dn, KeyPair keyPair, int days, String algorithm, boolean isCA);

    /**
     * 자체 서명 X.509 인증서를 생성해 PEM으로 인코딩한다.
     * {@code AbstractSelfSignedCertificateService}의 기본 서명 알고리즘은
     * {@code SHA256withRSA}이며 RSA 키 쌍이 필요하다. {@code BcSelfSignedCertificateService}의
     * 기본 위임은 최종 엔티티 인증서를 생성한다.
     *
     * @param dn 인증서 주체와 발급자에 공통으로 사용하는 고유 이름(DN)
     * @param pair 기본 서명 알고리즘에 사용하는 RSA 공개키와 개인키 쌍
     * @param days 생성 시점부터의 유효기간(일 단위, 양수)
     * @return PEM으로 인코딩된 자체 서명 X.509 인증서 문자열
     */
    String generateToPem(String dn, KeyPair pair, int days);

    /**
     * 지정한 서명 알고리즘으로 자체 서명 X.509 인증서를 생성해 PEM으로 인코딩한다.
     * {@code BcSelfSignedCertificateService}의 기본 위임은 최종 엔티티 인증서를 생성한다.
     *
     * @param dn 인증서 주체와 발급자에 공통으로 사용하는 고유 이름(DN)
     * @param pair 지정한 서명 알고리즘과 호환되는 공개키와 개인키 쌍
     * @param days 생성 시점부터의 유효기간(일 단위, 양수)
     * @param algorithm 서명에 사용할 알고리즘(예: {@code SHA256withRSA})
     * @return PEM으로 인코딩된 자체 서명 X.509 인증서 문자열
     */
    String generateToPem(String dn, KeyPair pair, int days, String algorithm);
}
