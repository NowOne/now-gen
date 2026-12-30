/*
 * Copyright 2022 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2022-05-08 17:08:11
 */
package com.nowone.cm.crypto.service;

import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoParam;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.param.PkiCryptoParam;
import com.nowone.cm.crypto.param.PwHashCryptoParam;
import java.security.Key;
import java.security.KeyPair;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.KeySpec;

/**
 * Resource(name="${bean.crypto.service:defaultCryptoService}")
 */
public interface CryptoService {

    void init();

    /**
     * 암호화 모듈에 따른 특성값 구현
     * @param mode
     */
    void setMode(int mode);

    /**
     * Random length byte 배열을 돌려준다.
     *
     * @param length
     * @return
     */
    byte[] getRandomByte(int length);

    /**
     * Random length byte 배열을 돌려준다.
     *
     * @param length
     * @return
     */
    CryptoResult getRandom(int length);

    /**
     * int형 random 배열
     * @param length 개수
     * @param bound  최대 범
     * @return
     */
    int[] getRandomInt(int length, int bound);

    /**
     * 숫자  랜덤 문자를 돌려준다.
     * @param length
     * @return
     */
    char[] getRandomNumeric(int length);

    /**
     * 알파벳 랜덤 문자를 돌려준다.
     * @param length
     * @return
     */
    char[] getRandomAlpha(int length);

    /**
     * 알파뱃과 숮자 램덤 문자열을 돌려준다.
     * @param length
     * @return
     */
    char[] getRandomAlphaNum(int length);

    /**
     * 정해진 문자열 중에서 무작위로 돌려준다.
     * @param length
     * @param limitChar
     * @return
     */
    char[] getRandomLimitChars(int length, String limitChar);

    /**
     * 암호화 대칭키를 생성한다.
     *
     * @return
     */
    CryptoResult getEncryptKey();

    /**
     * 암호화 대칭키를 생성한다.
     *
     * @param algo key 알고리즘
     *  @return byte[]
     */
    CryptoResult getEncryptKey(CryptoEnum.BlockKeyType keyType);

    /**
     * 초기값을 가지고 암호화 대칭키를 생성한다.
     * @param algo
     * @param keyInit
     *  @return byte[]
     */
    CryptoResult getFixedEncryptKey(int length, byte[] keyInit);

    /**
     * 메세지 다이제스트
     * BandiCryptoConst.ALG_SHA256
     *
     * @param param
     * @return byte[]
     */
    CryptoResult digestMsg(HashCryptoParam param);

    /**
     * 소스를 암호화해 바이트 결과를 반환한다. GCM 쓰기에는 키별로 재사용하지 않는 명시적 12바이트 IV가 필요하다.
     * @param param
     * @return CryptoResult
     */
    CryptoResult encrypt(CryptoParam param);

    /**
     * 소스를 복호화해 바이트 결과를 반환한다. GCM 읽기에는 암호화 시 사용한 비어 있지 않은 IV가 필요하며,
     * 키에서 IV를 파생하지 않는다. 지원되는 레거시 IV 길이는 제공자에 따른다.
     * @param param
     * @return CryptoResult
     */
    CryptoResult decrypt(CryptoParam param);

    /**
     * 공개키 비밀키를 생성한다.
     * @return
     * @throws BandiCryptoException
     */
    KeyPair generateKeyPair();

    /**
     * 공개키 비밀키를 생성한다.
     * @param pkiKeyType
     * @return
     * @throws BandiCryptoException
     */
    KeyPair generateKeyPair(CryptoEnum.PkiKeyType pkiKeyType);

    /**
     * 공개키 비밀키를 생성한다.
     *
     * @param publicKeyBytes
     * @param privateKeyBytes
     * @return
     * @throws BandiCryptoException
     */
    KeyPair generateKeyPair(byte[] publicKeyBytes, byte[] privateKeyBytes);

    /**
     * 공개키 개인키 암호화
     *
     * @param param
     * @return CryptoResult
     */
    CryptoResult encryptPki(PkiCryptoParam param);

    /**
     * 공개키 개인키 복호화
     *
     * @param param
     * @return CryptoResult
     */
    CryptoResult decryptPki(PkiCryptoParam param);

    /**
     * 개인키로 RS256/384/512 또는 PS256/384/512 프로필의 전자 서명을 생성한다.
     * 지원하지 않거나 지정되지 않은 서명 타입은 키를 조회하기 전에 거부한다.
     *
     * @param param
     * @return CryptoResult
     */
    CryptoResult sign(PkiCryptoParam param);

    /**
     * 공개키로 전자 서명을 검증한다. 요청한 RSA SHA-2 프로필만 사용하며 다른 타입으로 재시도하지 않는다.
     *
     * @param param
     * @return boolean
     */
    boolean verifySign(PkiCryptoParam param);

    /**
     * 메세지의 Hash 값 (HMAC)
     *
     * @param param
     * @return CryptoResult
     */
    CryptoResult getMACHash(CryptoParam param);

    /**
     * (HMAC)메세지를 검증한다.
     * @param param
     * @return
     */
    boolean verifyMac(CryptoParam param);

    /**
     * 비밀번호 해시
     * keyLength = 256, iterations = 600000; // 최신 보안 권고 사항 반영
     * @param param
     * @return
     */
    public CryptoResult hashPassword(PwHashCryptoParam param);

    /**
     * PBKDF2 비밀번호 해시
     *
     * @param algorithm
     * @param password
     * @param salt
     * @param keyLength
     * @param repeatCount
     * @return
     */
    CryptoResult hashPBKDF2(String algorithm, char[] password, byte[] salt, int keyLength, int repeatCount);

    /**
     * 해당 구현이 정의한 범위의 자가검증을 수행한다. 기본 JDK 구현의 AES 부분 검사를
     * 다른 구현(BC 포함)의 검사 범위나 제공자 전체의 정상 동작 보증으로 해석하면 안 된다.
     * @return 해당 구현이 정의한 자가검증의 성공 여부
     */
    boolean selfTest();

    /**
     * 키를 완전히 삭제 한다.
     * @param key
     */
    void clear(Key key);

    /**
     * AlgorithmParameterSpec를 완전히 삭제 한다.
     * @param parameterSpec
     */
    void clear(AlgorithmParameterSpec parameterSpec);

    /**
     * KeySpec을 완전히 삭제 한다.
     * @param keySpec
     */
    void clear(KeySpec keySpec);
}
