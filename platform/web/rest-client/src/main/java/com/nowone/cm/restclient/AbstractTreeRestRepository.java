package com.nowone.cm.restclient;

import com.nowone.cm.dto.CmmDTO;
import com.nowone.cm.persistence.CmTreeRepository;

public abstract class AbstractTreeRestRepository<D, I, ID> extends AbstractRestRepository<D, I, ID>
        implements CmTreeRepository<D, ID> {

    protected abstract D valueToDTO(
            String compOid, ID oid, ID parentOid, Long sortOrder, String itemStatus, Integer nodeDepth, String useYn);

    @Override
    public int plusSiblingSortOrder(ID parentOid, long sortOrder, int value) {
        D dto = valueToDTO(null, null, parentOid, sortOrder, null, null, null);

        CmmDTO.Request<D> data =
                CmmDTO.Request.<D>builder().data(dto).param("value", value + "").build();

        return requesterInteger(getServiceName("plusSiblingSortOrder"), data);
    }

    @Override
    public long countParentUseYn(ID oid, String useYn) {
        /*
        HrGroup.DTO dto = HrGroup.DTO.builder()
                      .oid(oid)
                      .itemStatus(itemStatus)
                      .build();
        */

        D dto = valueToDTO(null, oid, null, null, null, null, useYn);

        CmmDTO.Request<D> data = createRequest(dto);

        return requesterLong(getServiceName("countParentUseYn"), data);
    }

    @Override
    public long countSelfAndChildrenUseYn(ID oid, String useYn) {

        D dto = valueToDTO(null, oid, null, null, null, null, useYn);

        CmmDTO.Request<D> data = createRequest(dto);

        return requesterLong(getServiceName("countSelfAndChildrenUseYn"), data);
    }

    @Override
    public void changeSelfAndChildrenUseYn(ID oid, String useYn) {
        D dto = valueToDTO(null, oid, null, null, null, null, useYn);

        CmmDTO.Request<D> data = createRequest(dto);

        requesterBoolean(getServiceName("changeSelfAndChildrenUseYn"), data);
    }

    @Override
    public int updateChildrenPath(ID parentOid, int depthOffset) {

        D dto = valueToDTO(null, null, parentOid, null, null, depthOffset, null);

        CmmDTO.Request<D> data = CmmDTO.Request.<D>builder().data(dto).build();

        return requesterInteger(getServiceName("updateChildrenPath"), data);
    }

    /** 원격 루트의 순서 조정과 노드 저장을 하나의 트랜잭션으로 묶을 수 없어 HTTP 요청 전에 거부한다. */
    @Override
    public void validateRootMoveSupported() {
        throw new UnsupportedOperationException("REST 트리 저장소는 루트 부모·순서 변경을 지원하지 않습니다.");
    }

    /**
     * 원격 DB의 배타 락을 호출자의 트랜잭션에 유지할 수 없으므로 HTTP 요청 없이 실패한다.
     *
     * @throws UnsupportedOperationException 모든 호출에서 발생한다.
     */
    @Override
    public D lockByOid(ID oid) {
        throw new UnsupportedOperationException("REST 트리 저장소는 노드 배타 락을 지원하지 않습니다.");
    }
}
