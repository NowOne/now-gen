package com.nowone.cm.crypto.jasypt.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.key.StaticKey;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.crypto.service.impl.DefaultStaticKeyCryptor;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringByteUtil;
import java.nio.charset.StandardCharsets;
import org.jasypt.encryption.StringEncryptor;

/**
 * 공개 StringEncryptor 계약에 따라 설정 문자열의 암복호화를 위임하는 어댑터다.
 *
 * <p>CryptoService와 StaticKey 생성자의 기본 조립은 DefaultStaticKeyCryptor의
 * HEX ciphertext:IV 레코드를 사용한다. StaticKeyCryptor 직접 주입 시에는 해당 구현의 계약을 따른다.
 * 기존 저장 raw HEX 암호문 호환은 보장하지 않으며 실제 데이터 변환을 수행하지 않는다.
 * CBC는 인증·무결성을 제공하지 않는다. GCM의 보안 보증은 선택한 코어·알고리즘 계약에 따른다.
 * 이 어댑터는 키 스냅샷·close 수명·예외 비밀 제거를 추가로 보장하지 않는다.
 */
public class JasyptStringEncryptor implements StringEncryptor {

    private final StaticKeyCryptor defaultStaticKeyCryptor;

    public JasyptStringEncryptor(CryptoService cryptoService, StaticKey staticKey) {
        this(new DefaultStaticKeyCryptor(cryptoService, staticKey));
    }

    public JasyptStringEncryptor(StaticKeyCryptor defaultStaticKeyCryptor) {
        this.defaultStaticKeyCryptor = defaultStaticKeyCryptor;
    }

    @Override
    public synchronized String encrypt(String message) {

        if (message == null) {
            return null;
        }

        byte[] plaintextBytes = null;
        try {

            plaintextBytes = message.getBytes(StandardCharsets.UTF_8);

            return defaultStaticKeyCryptor.encrypt(plaintextBytes, EncodeType.HEX);

        } finally {
            ClrUtil.clear(plaintextBytes);
        }
    }

    @Override
    public synchronized String decrypt(String encMsg) {

        if (encMsg == null) {
            return null;
        }

        byte[] decryptedBytes = null;
        try {
            decryptedBytes = defaultStaticKeyCryptor.decrypt(encMsg, EncodeType.HEX);

            return StringByteUtil.toStr(decryptedBytes);
        } finally {
            ClrUtil.clear(decryptedBytes);
        }
    }
}
