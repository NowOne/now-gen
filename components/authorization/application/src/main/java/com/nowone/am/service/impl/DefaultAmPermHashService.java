/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-21 13:49:37
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.persistence.AmPermHashRepository;
import com.nowone.am.service.AmPermHashListService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.Base64Util;
import com.nowone.cm.util.ShaUtil;
import com.nowone.cm.util.StringCheck;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmPermHashService")
public class DefaultAmPermHashService extends AbstractCmService<AmPermHash.DTO, String, AmPermHashRepository>
        implements AmPermHashService {

    protected final AmPermHashListService amPermHashListService;

    protected final EventPublisher eventPublisher;

    public DefaultAmPermHashService(
            IdGenerator idGenerator,
            AmPermHashRepository amPermHashRepository,
            AmPermHashListService amPermHashListService,
            EventPublisher eventPublisher) {
        super(idGenerator, amPermHashRepository);

        this.amPermHashListService = amPermHashListService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    public AmPermHash.DTO getByHashCode(String hashCode) {
        SearchParam searchParam =
                SearchParam.builder().addColumn("hashCode", hashCode).build();

        return getFirst(searchParam);
    }

    protected String getHashCode(List<String> list) {
        TreeSet<String> permSet = new TreeSet<>(list);

        return getHashCode(permSet);
    }

    protected String getHashCode(TreeSet<String> permSet) {
        String joinString = String.join(",", permSet);

        return Base64Util.toBase64Url(ShaUtil.toSha256(joinString.getBytes()));
    }

    @Override
    @Transactional
    public AmPermHash.DTO add(AmPermHash.DTO dto) {

        return this.save(dto);
    }

    @Override
    @Transactional
    public AmPermHash.DTO edit(AmPermHash.DTO dto) {

        return this.save(dto);
    }

    @Override
    @Transactional
    public AmPermHash.DTO save(AmPermHash.DTO dto) {

        List<String> permList = dto.getPermList();

        TreeSet<String> permSet = new TreeSet<>(permList);

        String hashCode = getHashCode(permSet);

        AmPermHash.DTO savedDTO = this.getByHashCode(hashCode);
        if (savedDTO != null) {
            // 이미 있으면
            return savedDTO;
        }

        AmPermHash.DTO.DTOBuilder builder = dto.toBuilder().hashCode(hashCode);

        String oid = dto.getOid();
        if (StringCheck.isEmpty(oid, true)) {
            oid = newOid();
            builder.oid(oid);
        }

        if (StringCheck.isEmpty(dto.getHashName(), true)) {
            builder.hashName(oid);
        }

        dto = builder.build();

        savedDTO = super.add(dto);

        // hash list에 추가
        amPermHashListService.addList(oid, new ArrayList<String>(permSet));

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermHash.Event(AmPermHash.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmPermHash.DTO remove(AmPermHash.DTO dto) {
        AmPermHash.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmPermHash.DTO removedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmPermHash.Event(AmPermHash.Event.REMOVE, removedDTO, beforeDTO));
        }

        return removedDTO;
    }

    @Override
    public List<String> listPerms(String hashOid) {
        SearchParam sp = SearchParam.builder().addColumn("hashOid", hashOid).build();

        List<AmPermHashList.DTO> hashList = amPermHashListService.list(sp);

        List<String> list = new ArrayList<>(hashList.size());

        for (AmPermHashList.DTO dto : hashList) {
            list.add(dto.getPermOid());
        }

        return list;
    }
}
