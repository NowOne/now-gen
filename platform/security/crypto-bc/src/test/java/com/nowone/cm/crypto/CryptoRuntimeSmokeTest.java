package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.impl.BouncyCastleCryptoService;
import com.nowone.cm.crypto.service.impl.DefaultCryptoService;
import com.nowone.cm.util.ClrUtil;
import org.junit.jupiter.api.Test;

class CryptoRuntimeSmokeTest {

    private static final int SAMPLE_LENGTH = 16;

    @Test
    void initializesDefaultJdkServiceOnConsumerRuntime() {
        // 기본 구현을 직접 생성해 스프링 없이 공통 클래스의 로거를 런타임에 로딩한다.
        DefaultCryptoService defaultCryptoService = new DefaultCryptoService();
        verifyRandomOutput(defaultCryptoService);
    }

    @Test
    void initializesBouncyCastleServiceOnConsumerRuntime() {
        // 기본 생성자를 사용해 JVM 전역 제공자 등록 없이 BC 구현을 초기화한다.
        BouncyCastleCryptoService bouncyCastleCryptoService = new BouncyCastleCryptoService();
        verifyRandomOutput(bouncyCastleCryptoService);
    }

    private void verifyRandomOutput(CryptoService cryptoService) {
        cryptoService.init();
        byte[] sample = cryptoService.getRandomByte(SAMPLE_LENGTH);
        try {
            // 키로 사용하지 않는 임시 출력이며, 값은 비교하거나 기록하지 않는다.
            assertThat(sample.length).as("요청한 난수 바이트 수").isEqualTo(SAMPLE_LENGTH);
        } finally {
            ClrUtil.clear(sample);
        }
    }
}
