/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-12 22:36:09
 */

package com.nowone.ct.service.impl;

import com.nowone.cm.constant.EncodeType;
import com.nowone.cm.crypto.constant.CryptoEnum;
import com.nowone.cm.crypto.param.CryptoResult;
import com.nowone.cm.crypto.param.HashCryptoParam;
import com.nowone.cm.crypto.service.CryptoService;
import com.nowone.cm.crypto.service.PortableKeyCryptor;
import com.nowone.cm.crypto.service.StaticKeyCryptor;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchColumn;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.ClrUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.cm.util.UuidUtil;
import com.nowone.ct.cmm.dto.CtClient;
import com.nowone.ct.persistence.CtClientRepository;
import com.nowone.ct.service.CtClientService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCtClientService")
public class DefaultCtClientService extends AbstractCmService<CtClient.DTO, String, CtClientRepository>
        implements CtClientService {

    protected final EventPublisher eventPublisher;

    protected final StaticKeyCryptor staticKeyEncryptor;

    protected final PortableKeyCryptor portableKeyEncryptor;

    protected final CryptoService cryptoService;

    public DefaultCtClientService(
            IdGenerator idGenerator,
            CtClientRepository ctClientRepository,
            EventPublisher eventPublisher,
            StaticKeyCryptor staticKeyEncryptor,
            PortableKeyCryptor portableKeyEncryptor,
            CryptoService cryptoService) {
        super(idGenerator, ctClientRepository);

        this.eventPublisher = eventPublisher;

        this.staticKeyEncryptor = staticKeyEncryptor;
        this.portableKeyEncryptor = portableKeyEncryptor;
        this.cryptoService = cryptoService;
    }

    /**
     * 새로운 secret 생성
     * @return
     */
    protected String generateSecret() {

        CryptoResult hashResult = null;
        byte[] encSecretBytes = null;
        try {
            String value =
                    UuidUtil.v7ToBase64Url() + cryptoService.getRandom(64).toStr(EncodeType.BASE64URL);
            HashCryptoParam hashParam = new HashCryptoParam(value, CryptoEnum.HashType.SHA512.name());
            hashResult = cryptoService.digestMsg(hashParam);

            byte[] keyBytes = hashResult.getResult(false);

            return staticKeyEncryptor.encrypt(keyBytes, EncodeType.BASE64URL);
        } finally {
            ClrUtil.clear(encSecretBytes);

            if (hashResult != null) {
                hashResult.clear();
            }
        }
    }

    @Override
    @Transactional
    public CtClient.DTO add(CtClient.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        if (StringCheck.isEmpty(dto.getClientSecret(), true)) {
            dto = dto.toBuilder().clientSecret(generateSecret()).build();
        }
        CtClient.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClient.Event(CtClient.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CtClient.DTO edit(CtClient.DTO dto) {
        CtClient.DTO preDTO = get(dto.getOid());

        CtClient.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClient.Event(CtClient.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CtClient.DTO remove(CtClient.DTO dto) {
        CtClient.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CtClient.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CtClient.Event(CtClient.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    @Override
    public CtClient.DTO getById(String clientId) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn(new SearchColumn("clientId", clientId))
                .build();

        return getFirst(searchParam);
    }

    @Override
    public CtClient.DTO changeSecret(String oid, String updateUser) {
        CtClient.DTO newDTO = CtClient.DTO
                .builder()
                .oid(oid)
                .clientSecret(generateSecret())
                .updateUser(updateUser)
                .build();

        return edit(newDTO);
    }

    @Override
    public String portableClientSecret(String oid) {
        byte[] savedByteSecret = null;
        try {

            CtClient.DTO savedDTO = get(oid);
            savedByteSecret = staticKeyEncryptor.decrypt(savedDTO.getClientSecret(), EncodeType.BASE64URL);

            return portableKeyEncryptor.encode(savedByteSecret);
        } finally {
            ClrUtil.clear(savedByteSecret);
        }
    }

    @Override
    public String getOid(String clientId) {
        return repository.getOid(clientId);
    }
}
