/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-31 10:27:28
 */

package com.nowone.share.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.KeyPairCryptor;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.persistence.ShareServerKeyRepository;
import com.nowone.share.service.ShareServerKeyService;
import java.security.KeyPair;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareServerKeyService")
public class DefaultShareServerKeyService
        extends AbstractCmService<ShareServerKey.DTO, String, ShareServerKeyRepository>
        implements ShareServerKeyService {

    protected final CryptoService cryptoService;

    protected final KeyPairCryptor keyPairCryptor;

    public DefaultShareServerKeyService(
            IdGenerator idGenerator,
            ShareServerKeyRepository shareServerKeyRepository,
            CryptoService cryptoService,
            KeyPairCryptor keyPairCryptor) {
        super(idGenerator, shareServerKeyRepository);

        this.cryptoService = cryptoService;
        this.keyPairCryptor = keyPairCryptor;
    }

    @Override
    public KeyPair toKeyPair(ShareServerKey.DTO dto) {

        return keyPairCryptor.toKeyPair(dto.getPublicKey(), dto.getPrivateKey());
    }

    @Override
    @Transactional
    public ShareServerKey.DTO add(ShareServerKey.DTO dto) {
        KeyPair keyPair = cryptoService.generateKeyPair();

        String encPrivateKey = keyPairCryptor.toStr(keyPair.getPrivate());
        String encPublicKey = keyPairCryptor.toStr(keyPair.getPublic());

        String oid = StringCheck.isEmpty(dto.getOid(), true) ? newOid() : dto.getOid();

        ShareServerKey.DTO newDTO = dto.toBuilder()
                .oid(oid)
                .keyVersion(null)
                .privateKey(encPrivateKey)
                .publicKey(encPublicKey)
                .itemStatus(CmConst.ItemStatus.DISABLED)
                .build();

        return super.add(newDTO);
    }

    @Override
    @Transactional
    public ShareServerKey.DTO enable(String oid, String updateUser) {
        ShareServerKey.DTO dto = get(oid);

        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (dto.isUse()) {
            return dto;
        }

        if (dto.isExpired()) {
            return dto;
        }

        return repository.enable(oid, updateUser);
    }

    @Override
    @Transactional
    public ShareServerKey.DTO expire(String oid, String updateUser) {
        ShareServerKey.DTO dto = get(oid);

        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }

        if (dto.isExpired()) {
            return dto;
        }

        if (dto.isUse()) {
            // 사용 중인 key를 폐기 시킬 수 없다. enable = false 만든후 폐기
            throw new CmException(CmErrorCode.SERVER_KEY_NOT_EXPIRE_USING_KEY);
        }

        return repository.expire(oid, updateUser);
    }
}
