/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-08-09 10:48:32
 */

package com.nowone.am.service.impl;

import com.nowone.am.cmm.dto.AmEntityHash;
import com.nowone.am.cmm.dto.AmPermHash;
import com.nowone.am.cmm.dto.AmPermHashList;
import com.nowone.am.persistence.AmEntityHashRepository;
import com.nowone.am.service.AmEntityHashService;
import com.nowone.am.service.AmPermHashListService;
import com.nowone.am.service.AmPermHashService;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultAmEntityHashService")
public class DefaultAmEntityHashService extends AbstractCmService<AmEntityHash.DTO, String, AmEntityHashRepository>
        implements AmEntityHashService {

    private final AmPermHashService amPermHashService;

    private final AmPermHashListService amPermHashListService;

    protected final EventPublisher eventPublisher;

    public DefaultAmEntityHashService(
            IdGenerator idGenerator,
            AmEntityHashRepository amEntityHashRepository,
            AmPermHashService amPermHashService,
            AmPermHashListService amPermHashListService,
            EventPublisher eventPublisher) {
        super(idGenerator, amEntityHashRepository);

        this.amPermHashService = amPermHashService;
        this.amPermHashListService = amPermHashListService;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public AmEntityHash.DTO add(AmEntityHash.DTO dto) {

        /*
        if(StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }
        */

        AmEntityHash.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmEntityHash.Event(AmEntityHash.Event.ADD, savedDTO, dto));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmEntityHash.DTO edit(AmEntityHash.DTO dto) {
        AmEntityHash.DTO preDTO = get(dto.getOid());

        AmEntityHash.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        if (eventPublisher != null) {

            eventPublisher.publish(new AmEntityHash.Event(AmEntityHash.Event.EDIT, savedDTO, preDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmEntityHash.DTO remove(AmEntityHash.DTO dto) {
        AmEntityHash.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        AmEntityHash.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        if (eventPublisher != null) {
            eventPublisher.publish(new AmEntityHash.Event(AmEntityHash.Event.REMOVE, savedDTO, beforeDTO));
        }

        return savedDTO;
    }

    @Override
    @Transactional
    public AmEntityHash.DTO save(AmEntityHash.DTO dto) {
        AmEntityHash.DTO savedDTO = get(dto.getOid());
        if (savedDTO != null && !savedDTO.getPermHashOid().equals(dto.getPermHashOid())) {
            return edit(dto);
        }

        return add(dto);
    }

    /**
     * PermList를 처리 한다.
     * @param dto
     * @param permList
     * @return
     */
    protected AmEntityHash.DTO processPermList(AmEntityHash.DTO dto, List<String> permList) {

        if (dto == null) {
            return dto;
        }

        if (permList == null || permList.isEmpty()) {
            // perm hash가 있었다가 모두 지웠을 경우 빈문자열 입력
            remove(dto);

            return dto;
        }

        AmPermHash.DTO permHashDTO = AmPermHash.DTO.builder().permList(permList).build();

        AmPermHash.DTO savedPermHashDTO = amPermHashService.save(permHashDTO);

        String permHashOid = savedPermHashDTO.getOid();

        AmEntityHash.DTO entityHahsDTO =
                dto.toBuilder().permHashOid(permHashOid).build();

        save(entityHahsDTO);

        return dto;
    }

    @Override
    @Transactional
    public AmEntityHash.DTO savePermList(AmEntityHash.DTO dto, List<String> permList) {

        if (dto == null) {
            return dto;
        }

        if (permList == null || permList.isEmpty()) {
            return dto;
        }

        AmEntityHash.DTO savedDTO = get(dto.getOid());

        if (savedDTO == null || savedDTO.getPermHashOid() == null) {
            return processPermList(dto, permList);
        }

        List<String> merged = new ArrayList<>(permList);
        merged.addAll(amPermHashService.listPerms(savedDTO.getPermHashOid()));
        return processPermList(dto, merged);
    }

    @Override
    @Transactional
    public AmEntityHash.DTO removePerm(AmEntityHash.DTO dto, String permOid) {

        if (dto == null) {
            return dto;
        }

        String permHashOid = dto.getPermHashOid();

        if (permOid == null || permHashOid == null) {
            return dto;
        }

        List<String> permList = new ArrayList<>(amPermHashService.listPerms(permHashOid));

        permList.remove(permOid);

        return processPermList(dto, permList);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AmPermHashList.DTO> listPerms(String oid, SearchParam searchParam) {

        AmEntityHash.DTO dto = get(oid);

        if (dto == null) {
            return new ArrayList<>();
        }

        String permHashOid = dto.getPermHashOid();
        if (StringCheck.isEmpty(permHashOid, false)) {
            return new ArrayList<>();
        }

        if (searchParam == null) {
            searchParam = SearchParam.builder()
                    .addColumn("hashOid", permHashOid)
                    .isAll(true)
                    .build();
        } else {
            searchParam = searchParam.toBuilder()
                    .addColumn("hashOid", permHashOid)
                    .isAll(true)
                    .build();
        }

        return amPermHashListService.list(searchParam);
    }
}
