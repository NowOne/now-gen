/*
 * Copyright 2024 ⓒNowOne Co.,Ltd. ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2024-07-01 13:37:54
 */

package com.nowone.cm.service.abst;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.persistence.CmRepository;
import com.nowone.cm.service.CmService;
import java.util.List;
import org.springframework.transaction.annotation.Transactional;

/** 공통 CRUD와 업무별 추가 연산은 생성자에서 선택한 하나의 저장소를 공유한다. */
public abstract class AbstractCmService<D, ID, R extends CmRepository<D, ID>> implements CmService<D, ID> {

    protected final IdGenerator idGenerator;

    protected final R repository;

    public AbstractCmService(IdGenerator idGenerator, R repository) {
        this.idGenerator = idGenerator;
        this.repository = repository;
    }

    /**
     * {@link IdGenerator} 기반 신규 OID를 발급한다.
     *
     * @return 프레임워크 표준 ID 생성기로 발급한 고유 키
     */
    public String newOid() {
        return idGenerator.id();
    }

    @Override
    @Transactional(readOnly = true)
    public D get(ID oid) {
        return repository.get(oid);
    }

    @Override
    @Transactional(readOnly = true)
    public D getFirst(SearchParam sp) {
        return repository.getFirst(sp);
    }

    /**
     * 주의: 대용량 추가시는 Ovrride해서 사용
     */
    @Override
    @Transactional
    public void addAll(List<D> dtoList) {
        if (dtoList == null || dtoList.isEmpty()) {
            return;
        }

        for (D dto : dtoList) {
            add(dto); // 단건과 동일한 라이프사이클
        }
    }

    @Override
    @Transactional
    public D add(D dto) {
        return repository.add(dto);
    }

    @Override
    @Transactional
    public D edit(D dto) {
        return repository.edit(dto);
    }

    @Override
    @Transactional
    public D remove(D dto) {
        return repository.remove(dto);
    }

    @Override
    @Transactional(readOnly = true)
    public List<D> list(SearchParam sp) {
        return repository.list(sp);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<D> listWithPage(SearchParam sp) {
        return repository.listWithPage(sp);
    }

    @Override
    @Transactional(readOnly = true)
    public long count(SearchParam sp) {
        return repository.count(sp);
    }

    @Override
    @Transactional(readOnly = true)
    public long countAll() {
        return repository.countAll();
    }
}
