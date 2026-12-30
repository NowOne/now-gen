/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-12 19:17:10
 */

package com.nowone.hr.graphql.service.impl;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.graphql.service.abst.AbstractGqlService;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.graphql.service.HrUserGqlService;
import com.nowone.hr.service.HrProfileService;
import com.nowone.hr.service.HrUserService;
import com.nowone.share.inter.ShareModelInterService;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service("defaultHrUserGqlService")
public class DefaultHrUserGqlService extends AbstractGqlService<HrUser.DTO, String> implements HrUserGqlService {

    protected final HrUserService hrUserService;

    protected final ShareModelInterService shareModelService;

    private final HrProfileService hrProfileService;
    private final LoggedInfoService loggedInfoService;

    public DefaultHrUserGqlService(
            HrUserService hrUserService,
            ShareModelInterService shareModelService,
            HrProfileService hrProfileService,
            LoggedInfoService loggedInfoService) {
        super(hrUserService);

        this.hrUserService = hrUserService;
        this.hrProfileService = hrProfileService;
        this.loggedInfoService = loggedInfoService;
        this.shareModelService = shareModelService;
    }

    // 소스 생성후 추가된 메소드  =========================================================

    protected HrUser.DTO processDTO(HrUser.DTO dto) {
        return dto == null ? null : processList(List.of(dto)).getFirst();
    }

    /** 개별 사용자와 페이지 전체에서 같은 코드 참조 표시 규칙을 사용한다. */
    private List<HrUser.DTO> processList(List<HrUser.DTO> rows) {
        if (rows == null
                || rows.stream()
                        .noneMatch(row -> row.getPositionOid() != null
                                || row.getGradeOid() != null
                                || row.getDutyOid() != null)) {
            return rows;
        }
        Map<String, String> positions = HrCodeLabels.resolve(
                shareModelService, "POSITION", rows.stream().map(HrUser.DTO::getPositionOid));
        Map<String, String> grades =
                HrCodeLabels.resolve(shareModelService, "GRADE", rows.stream().map(HrUser.DTO::getGradeOid));
        Map<String, String> duties =
                HrCodeLabels.resolve(shareModelService, "DUTY", rows.stream().map(HrUser.DTO::getDutyOid));
        return rows.stream()
                .<HrUser.DTO>map(row -> {
                    HrUser.DTO.DTOBuilder<?, ?> builder = row.toBuilder();
                    if (row.getPositionOid() != null) {
                        builder.positionName(positions.get(row.getPositionOid()));
                    }
                    if (row.getGradeOid() != null) {
                        builder.gradeName(grades.get(row.getGradeOid()));
                    }
                    if (row.getDutyOid() != null) {
                        builder.dutyName(duties.get(row.getDutyOid()));
                    }
                    return builder.build();
                })
                .toList();
    }

    @Override
    public List<HrUser.DTO> list(SearchParam searchParam) {
        return processList(super.list(searchParam));
    }

    @Override
    public PageResult<HrUser.DTO> listWithPage(SearchParam searchParam) {
        PageResult<HrUser.DTO> page = super.listWithPage(searchParam);
        if (page == null || !page.hasList()) {
            return page;
        }
        return new PageResult<>(processList(page.getList()), page.getPage(), page.getSize(), page.getTotalCount());
    }

    @Override
    public HrUser.DTO get(String oid) {
        return get(oid, false);
    }

    @Override
    public HrUser.DTO get(String oid, boolean isOrigin) {

        HrUser.DTO savedDTO = hrUserService.get(oid, isOrigin);
        return processDTO(savedDTO);
    }

    @Override
    public HrUser.DTO add(HrUser.DTO dto) {
        HrUser.DTO savedDTO = super.add(dto);

        return processDTO(savedDTO);
    }

    @Override
    public HrUser.DTO edit(HrUser.DTO dto) {
        // 관리 GraphQL의 역할 검사를 통과한 호출도 회사별 필드 정책과 승인을 거친다.
        HrUser.DTO savedDTO = hrProfileService.change(loggedInfoService.loginUser(), dto, true);

        return processDTO(savedDTO);
    }

    @Override
    public HrUser.DTO remove(HrUser.DTO dto) {
        HrUser.DTO savedDTO = super.remove(dto);

        return processDTO(savedDTO);
    }

    @Override
    public HrUser.DTO getByUserId(String userId) {
        return getByUserId(userId, false);
    }

    @Override
    public HrUser.DTO getByUserId(String userId, boolean isOrigin) {
        HrUser.DTO savedDTO = hrUserService.getByUserId(userId, isOrigin);

        return processDTO(savedDTO);
    }
}
