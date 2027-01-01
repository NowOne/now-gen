/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-07-12 10:06:56
 */

package com.nowone.flm.service.impl;

import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileInterService;
import com.nowone.flm.service.FlmFileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FlmFileInterService
 *
 */
@Service("defaultFlmFileInterService")
public class DefaultFlmFileInterService implements FlmFileInterService {

    protected final FlmFileService flmFileService;

    protected final FlmAttachService flmAttachService;

    public DefaultFlmFileInterService(FlmFileService flmFileService, FlmAttachService flmAttachService) {

        this.flmFileService = flmFileService;
        this.flmAttachService = flmAttachService;
    }

    @Override
    @Transactional
    public FlmFile.DTO saveFile(String folderOid, FlmFileItem.DTO itemDTO, boolean isParsing) {
        return flmFileService.saveFile(folderOid, itemDTO, isParsing);
    }

    @Override
    @Transactional
    public FlmFile.DTO removeFile(String fileOid) {

        FlmFile.DTO dto = FlmFile.DTO.builder().oid(fileOid).build();

        return flmFileService.remove(dto);
    }

    @Override
    public FlmFileItem.DTO revision(String fileOid, Integer version, Long at) {
        return flmFileService.revision(fileOid, version, at);
    }

    @Override
    public FlmFile.DTO getFile(String fileOid) {
        return flmFileService.get(fileOid);
    }

    @Override
    @Transactional
    public FlmFileItem.DTO removeAttach(FlmFileItem.DTO dto) {

        return flmAttachService.removeItem(dto);
    }

    @Override
    public FlmFileItem.DTO getAttachItem(String itemOid) {

        return flmAttachService.getItem(itemOid);
    }

    @Override
    public FlmFileItem.DTO saveAttach(FlmFileItem.DTO dto) {

        return flmAttachService.saveItem(dto);
    }
}
