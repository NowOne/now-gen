package com.nowone.cm.crypto.service;

/**
 * 다른 키를 복잡하게 혼합하여 보내주는 암복호화 (ClientSecret 보내줄 경우)
 */
public interface PortableKeyCryptor {

    /**
     * 메세지 인코딩
     * @param msgBytes
     * @return
     */
    public String encode(byte[] msgBytes);

    /**
     * 메세지 디코딩
     * @param encMsg
     * @param bdskisv
     * @return
     */
    public byte[] decode(String encMsg, String bdskisv);
}
