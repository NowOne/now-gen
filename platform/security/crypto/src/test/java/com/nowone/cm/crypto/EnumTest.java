package com.nowone.cm.crypto;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.crypto.constant.CryptoEnum;
import org.junit.jupiter.api.Test;

public class EnumTest {

    @Test
    public void describesAesAlgorithmModeAndPadding() {
        // 열거형의 메타데이터 계약만 확인한다. GCM 암복호화는 실행하지 않는다.
        assertAesMetadata(CryptoEnum.BlockType.AES_CBC_NOPAD, "CBC", "NOPAD");
        assertAesMetadata(CryptoEnum.BlockType.AES_CBC_PKCS5, "CBC", "PKCS5");
        assertAesMetadata(CryptoEnum.BlockType.AES_GCM_NOPAD, "GCM", "NOPAD");
    }

    private void assertAesMetadata(CryptoEnum.BlockType blockType, String mode, String padding) {
        assertThat(blockType.getAlgorithm()).as("%s 알고리즘", blockType).isEqualTo("AES");
        assertThat(blockType.getMode()).as("%s 모드", blockType).isEqualTo(mode);
        assertThat(blockType.getPadding()).as("%s 패딩", blockType).isEqualTo(padding);
    }
}
