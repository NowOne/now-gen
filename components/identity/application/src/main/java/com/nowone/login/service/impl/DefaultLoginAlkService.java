/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-09-16 13:09:56
 */

package com.nowone.login.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.login.cmm.dto.LoginAlk;
import com.nowone.login.persistence.LoginAlkRepository;
import com.nowone.login.service.LoginAlkService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultLoginAlkService")
public class DefaultLoginAlkService extends AbstractCmService<LoginAlk.DTO, String, LoginAlkRepository>
        implements LoginAlkService {

    public DefaultLoginAlkService(IdGenerator idGenerator, LoginAlkRepository loginAlkRepository) {
        super(idGenerator, loginAlkRepository);
    }

    @Override
    @Transactional
    public LoginAlk.DTO add(LoginAlk.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        LoginAlk.DTO existDTO = getByAlk(dto.getAlkType(), dto.getAlkSite(), dto.getAlkId());
        if (existDTO != null) {

            dto = dto.toBuilder().oid(existDTO.getOid()).build();
            return edit(dto);
        } else {
            return super.add(dto);
        }
    }

    /**
     * 기존 upsert를 우회하는 소유자 불변 등록이다. unique 경합 예외를 같은 트랜잭션에서 복구하지 않는다.
     *
     * @param dto 필수 연결 키와 소유자를 가진 입력. 전달된 OID는 신규 insert에 사용하지 않는다.
     * @return 같은 소유자의 기존 객체 또는 새 OID로 등록한 연결
     * @throws CmException 필수값 누락 또는 다른 소유자의 연결이 존재하는 경우
     */
    @Override
    @Transactional
    public LoginAlk.DTO addIfAbsent(LoginAlk.DTO dto) {
        if (dto == null
                || isMissing(dto.getAlkType())
                || isMissing(dto.getAlkSite())
                || isMissing(dto.getAlkId())
                || isMissing(dto.getUserOid())) {
            throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결 등록 정보가 올바르지 않습니다.");
        }
        LoginAlk.DTO existing = getByAlk(dto.getAlkType(), dto.getAlkSite(), dto.getAlkId());
        if (existing != null) {
            if (!dto.getUserOid().equals(existing.getUserOid())) {
                throw new CmException(CmErrorCode.SNS_FAILED, "소셜 연결을 등록할 수 없습니다.");
            }
            return existing;
        }
        LoginAlk.DTO newConnection = dto.toBuilder().oid(newOid()).build();
        return super.add(newConnection);
    }

    /**
     * 연결 식별값의 null·빈 문자열·공백을 동일한 잘못된 입력으로 취급한다.
     *
     * @param value 검사할 키 또는 소유자 문자열
     * @return 유효한 식별값이 아니면 true
     */
    private boolean isMissing(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public LoginAlk.DTO getByAlk(String alkType, String alkSite, String alkId) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("alkType", alkType)
                .addColumn("alkSite", alkSite)
                .addColumn("alkId", alkId)
                .build();

        return getFirst(searchParam);
    }
}
