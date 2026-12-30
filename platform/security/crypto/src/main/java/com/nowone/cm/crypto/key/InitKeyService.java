/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.key;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.service.CryptoService;
import java.io.File;

/**
 * 최초의 키 암호화 방법
 * @author nowone
 *
 */
public interface InitKeyService {

    /**
     * 초기화 메소드
     * @param baseCryptoService
     * @param default BlockType
     * @param initValue
     */
    void init(CryptoService cryptoService, CryptoEnum.BlockType defaultBlockType, String initValue);

    String encrypt(byte[] msgBytes, String eckv);

    byte[] decrypt(File file);

    byte[] decrypt(String ecnStr);

    byte[] decrypt(String ecnStr, String eckv);

    void clear();
}
