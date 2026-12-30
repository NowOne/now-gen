package com.nowone.share.inter;

import com.nowone.share.cmm.dto.ShareServerKey;
import java.security.KeyPair;

/**
 * 비대칭 키를 가져온다.
 *
 *
 */
public interface ShareServerKeyInterService {

    ShareServerKey.DTO getServerKey(String oid);

    ShareServerKey.DTO getSign();

    ShareServerKey.DTO getEncrypt();

    KeyPair toKeyPair(ShareServerKey.DTO dto);
}
