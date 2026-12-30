/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-03-18 18:33:33
 */

package com.nowone.cm.graphql.service.abst;

import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.SolidCache;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.graphql.service.GqlService;
import com.nowone.cm.service.CmService;
import com.nowone.cm.util.UuidUtil;
import java.util.List;
import java.util.Objects;

public abstract class AbstractSolidCacheGqlService<D extends SolidCache.DTO> implements GqlService<D, String> {

    protected final CmService<D, byte[]> service;

    /**
     * 캐시 조회와 변경을 위임할 하위 서비스를 지정한다.
     *
     * @param cmService 바이너리 캐시 ID를 사용하는 하위 서비스
     * @throws NullPointerException 하위 서비스가 null인 경우
     */
    public AbstractSolidCacheGqlService(CmService<D, byte[]> cmService) {
        this.service = Objects.requireNonNull(cmService, "cmService");
    }

    /**
     * JDK UUID 파서가 허용하는 문자열을 16바이트 캐시 ID로 변환하여 조회한다.
     * 하위 조회의 반환값과 예외는 변환하지 않는다.
     *
     * @param oid 조회할 캐시의 UUID 문자열
     * @return 하위 서비스의 조회 결과 DTO
     * @throws CmException 입력이 없으면 {@code NULL_ERROR}, UUID 파싱에 실패하면 {@code DATA_VALIDATE_ERROR}
     */
    @Override
    public D get(String oid) {
        if (oid == null || oid.isBlank()) {
            throw new CmException(CmErrorCode.NULL_ERROR, new String[] {"oid"});
        }

        byte[] cacheId;
        try {
            cacheId = UuidUtil.toBytes(oid);
        } catch (IllegalArgumentException exception) {
            // 파서 예외에 담길 수 있는 입력 원문은 외부에 노출하지 않는다.
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"oid"});
        }
        return service.get(cacheId);
    }

    @Override
    public D add(D dto) {
        return service.add(dto);
    }

    /**
     * 수정 DTO를 그대로 위임한다. 하위 서비스에 필요한 바이너리 캐시 ID 정규화는 도메인 구현체가 담당한다.
     *
     * @param dto 수정 대상과 변경 정보를 담은 DTO
     * @return 하위 서비스의 수정 결과 DTO
     */
    @Override
    public D edit(D dto) {
        return service.edit(dto);
    }

    /**
     * 삭제 DTO를 그대로 위임한다. 하위 JPA 삭제는 바이너리 캐시 ID를 우선 사용하고, 없으면 OID로
     * 대체한다. 양쪽 모두 없으면 하위 삭제에서 {@code NULL_ERROR} 코드로 예외를 던진다.
     *
     * @param dto 삭제 대상 식별 정보를 담은 DTO
     * @return 하위 서비스의 삭제 결과 DTO
     */
    @Override
    public D remove(D dto) {
        return service.remove(dto);
    }

    @Override
    public List<D> list(SearchParam searchParam) {
        return service.list(searchParam);
    }

    @Override
    public PageResult<D> listWithPage(SearchParam searchParam) {
        return service.listWithPage(searchParam);
    }

    @Override
    public Long count(SearchParam sp) {
        return service.count(sp);
    }

    @Override
    public Long countAll() {
        return service.countAll();
    }
}
