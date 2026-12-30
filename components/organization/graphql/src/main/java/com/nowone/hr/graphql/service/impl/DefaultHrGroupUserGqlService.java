/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-11-27 17:45:03
 */

package com.nowone.hr.graphql.service.impl;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.hr.cmm.dto.HrGroupUser;
import com.nowone.hr.graphql.service.HrGroupUserGqlService;
import com.nowone.hr.service.HrGroupUserService;
import com.nowone.share.inter.ShareModelInterService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultHrGroupUserGqlService")
public class DefaultHrGroupUserGqlService extends AbstractGqlService<HrGroupUser.DTO, String>
        implements HrGroupUserGqlService {

    protected final ShareModelInterService shareModelService;

    public DefaultHrGroupUserGqlService(
            HrGroupUserService hrGroupUserService, ShareModelInterService shareModelService) {
        super(hrGroupUserService);

        this.shareModelService = shareModelService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    protected HrGroupUser.DTO processDTO(HrGroupUser.DTO dto) {
        if (dto == null) {
            return null;
        }

        return processList(List.of(dto)).getFirst();
    }

    protected HrGroupUser.DTO processDTO(HrGroupUser.DTO dto, Map<String, String> jobMap) {
        if (dto == null) {
            return null;
        }

        String jobOid = dto.getJobOid();

        if (jobOid == null) {
            return dto;
        }

        String jobName = jobMap.get(jobOid);

        return dto.toBuilder().jobName(jobName).build();
    }

    protected List<HrGroupUser.DTO> processList(List<HrGroupUser.DTO> list) {
        if (list == null || list.isEmpty()) {
            return list;
        }

        Map<String, String> jobMap = HrCodeLabels.resolve(
                shareModelService,
                "JOB",
                list.stream().filter(java.util.Objects::nonNull).map(HrGroupUser.DTO::getJobOid));
        List<HrGroupUser.DTO> processedList = new ArrayList<>(list.size());

        for (HrGroupUser.DTO dto : list) {
            processedList.add(processDTO(dto, jobMap));
        }

        return processedList;
    }

    @Override
    public List<HrGroupUser.DTO> list(SearchParam searchParam) {
        List<HrGroupUser.DTO> savedList = super.list(searchParam);

        return processList(savedList);
    }

    @Override
    public PageResult<HrGroupUser.DTO> listWithPage(SearchParam searchParam) {
        PageResult<HrGroupUser.DTO> savedPage = super.listWithPage(searchParam);

        if (savedPage == null || !savedPage.hasList()) {
            return savedPage;
        }

        List<HrGroupUser.DTO> processedList = processList(savedPage.getList());

        return new PageResult<>(processedList, savedPage.getPage(), savedPage.getSize(), savedPage.getTotalCount());
    }

    @Override
    public HrGroupUser.DTO get(String oid) {
        HrGroupUser.DTO savedDTO = super.get(oid);

        return processDTO(savedDTO);
    }

    @Override
    public HrGroupUser.DTO add(HrGroupUser.DTO dto) {
        HrGroupUser.DTO savedDTO = super.add(dto);

        return processDTO(savedDTO);
    }

    @Override
    public HrGroupUser.DTO edit(HrGroupUser.DTO dto) {
        HrGroupUser.DTO savedDTO = super.edit(dto);

        return processDTO(savedDTO);
    }

    @Override
    public HrGroupUser.DTO remove(HrGroupUser.DTO dto) {
        HrGroupUser.DTO savedDTO = super.remove(dto);

        return processDTO(savedDTO);
    }
}
