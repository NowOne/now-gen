package com.nowone.cm.sns.service;

import com.nimbusds.jose.JWSAlgorithm;
import java.util.Objects;
import java.util.Set;

/** 인증 통신 제한 시간과 신뢰할 ID Token 서명 알고리즘의 불변 설정(ms 단위). */
public record SnsAuthOptions(int connectTimeoutMillis, int readTimeoutMillis, Set<JWSAlgorithm> allowedAlgorithms) {
    private static final Set<JWSAlgorithm> SUPPORTED_ALGORITHMS =
            Set.of(JWSAlgorithm.RS256, JWSAlgorithm.ES256, JWSAlgorithm.PS256);

    public SnsAuthOptions {
        if (connectTimeoutMillis <= 0 || readTimeoutMillis <= 0) {
            throw new IllegalArgumentException("SNS 제한 시간은 양수여야 합니다.");
        }
        allowedAlgorithms = Set.copyOf(Objects.requireNonNull(allowedAlgorithms, "allowedAlgorithms"));
        if (allowedAlgorithms.isEmpty() || !SUPPORTED_ALGORITHMS.containsAll(allowedAlgorithms)) {
            throw new IllegalArgumentException("SNS ID Token 알고리즘은 RS256/ES256/PS256만 허용합니다.");
        }
    }

    /** 명시적 알고리즘 설정이 없으면 RS256만 신뢰하고 무제한 통신을 허용하지 않는다. */
    public static SnsAuthOptions defaults() {
        return new SnsAuthOptions(3000, 5000, Set.of(JWSAlgorithm.RS256));
    }
}
