/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.persistence.jpa;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapter;
import com.nowone.cm.data.jpa.repository.SearchableJpaRepository;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.persistence.ShareHistoryRepository;
import com.nowone.share.persistence.jpa.entity.ShareHistoryEntity;
import com.nowone.share.persistence.jpa.repository.ShareHistoryJPARepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.hibernate.Session;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Repository;

// @Slf4j
@Repository("shareHistoryJPAdapterRepository")
public class ShareHistoryJPAdapterRepository extends AbstractJPAAdapter<ShareHistory.DTO, ShareHistoryEntity, String>
        implements ShareHistoryRepository {

    // @Autowired
    protected final ShareHistoryJPARepository jpaRepository;

    public ShareHistoryJPAdapterRepository(
            ShareHistoryJPARepository jpaRepository,
            EntityManager entityManager,
            ModelMapper modelMapper,
            IdGenerator idGenerator) {
        super(ShareHistory.DTO.class, ShareHistoryEntity.class, entityManager, modelMapper, idGenerator);

        this.jpaRepository = jpaRepository;
    }

    @Override
    protected SearchableJpaRepository<ShareHistoryEntity, String> getJPARepository() {
        return jpaRepository;
    }

    @Override
    protected ShareHistoryEntity convertToEntity(ShareHistory.DTO dto) {
        if (dto == null) {
            return null;
        }

        ShareHistoryEntity entity = new ShareHistoryEntity();
        entity.setOid(dto.getOid());
        entity.setSessionId(dto.getSessionId());
        entity.setRequestId(dto.getRequestId());
        entity.setRequestSeq(dto.getRequestSeq());
        entity.setClientOid(dto.getClientOid());
        entity.setEventTime(dto.getEventTime());
        entity.setActorUserOid(dto.getActorUserOid());
        entity.setActorClientIp(dto.getActorClientIp());
        entity.setActorUserAgent(dto.getActorUserAgent());
        entity.setActionType(dto.getActionType());
        entity.setTargetType(dto.getTargetType());
        entity.setTargetOid(dto.getTargetOid());
        entity.setTargetKey1(dto.getTargetKey1());
        entity.setTargetKey2(dto.getTargetKey2());
        entity.setTargetVersion(dto.getTargetVersion());
        entity.setHistSummary(dto.getHistSummary());
        entity.setHistReason(dto.getHistReason());
        entity.setHistBefore(dto.getHistBefore());
        entity.setHistAfter(dto.getHistAfter());
        entity.setHistSystem(dto.getHistSystem());
        entity.setHistChecksum(dto.getHistChecksum());
        entity.setRollbackOid(dto.getRollbackOid());
        entity.setFirstStr(dto.getFirstStr());
        entity.setSecondStr(dto.getSecondStr());
        entity.setThirdStr(dto.getThirdStr());
        entity.setInsertUser(dto.getInsertUser());
        entity.setInsertTime(dto.getInsertTime());
        return entity;
    }

    @Override
    protected ShareHistory.DTO convertToDTO(ShareHistoryEntity entity, boolean isOrigin) {
        if (entity == null) {
            return null;
        }

        return ShareHistory.DTO
                .builder()
                .oid(entity.getOid())
                .sessionId(entity.getSessionId())
                .requestId(entity.getRequestId())
                .requestSeq(entity.getRequestSeq())
                .clientOid(entity.getClientOid())
                .eventTime(entity.getEventTime())
                .actorUserOid(entity.getActorUserOid())
                .actorClientIp(entity.getActorClientIp())
                .actorUserAgent(entity.getActorUserAgent())
                .actionType(entity.getActionType())
                .targetType(entity.getTargetType())
                .targetOid(entity.getTargetOid())
                .targetKey1(entity.getTargetKey1())
                .targetKey2(entity.getTargetKey2())
                .targetVersion(entity.getTargetVersion())
                .histSummary(entity.getHistSummary())
                .histReason(entity.getHistReason())
                .histBefore(entity.getHistBefore())
                .histAfter(entity.getHistAfter())
                .histSystem(entity.getHistSystem())
                .histChecksum(entity.getHistChecksum())
                .rollbackOid(entity.getRollbackOid())
                .firstStr(entity.getFirstStr())
                .secondStr(entity.getSecondStr())
                .thirdStr(entity.getThirdStr())
                .insertUser(entity.getInsertUser())
                .insertTime(entity.getInsertTime())
                .build();
    }

    /** 감사 원문은 추가 전용이다. 복원도 새 이력을 만든다. */
    @Override
    public ShareHistory.DTO edit(ShareHistory.DTO dto) {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public ShareHistory.DTO remove(ShareHistory.DTO dto) {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public ShareHistory.DTO remove(String oid) {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    // 소스 생성후 추가된 메소드  =========================================================

    @Override
    public ShareHistory.DTO lockByOid(String oid) {
        ShareHistoryEntity original = entityManager.find(ShareHistoryEntity.class, oid, LockModeType.PESSIMISTIC_WRITE);
        if (original == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
        return convertToDTO(original);
    }

    @Override
    public boolean hasRollbackConflict(ShareHistory.DTO original) {
        String type = original.getTargetType();
        String oid = original.getTargetOid();
        // 일반 이력 INSERT와 같은 잠금을 사용해 검증과 롤백 저장 사이에 새 버전이 생기지 않도록 한다.
        lockVersion(type, oid);
        return jpaRepository.hasRollbackConflict(
                original.getOid(), CmConst.Event.ROLLBACK, type, oid, original.getTargetVersion());
    }

    private void lockVersion(String targetType, String targetOid) {
        ShareTransactionLock.acquireHistory((Session) entityManager.getDelegate(), targetType, targetOid);
    }

    @Override
    protected ShareHistoryEntity insert(ShareHistoryEntity entity) {
        String targetType = entity.getTargetType();
        String targetOid = entity.getTargetOid();
        lockVersion(targetType, targetOid);
        // 입력 버전과 관계없이 잠금 안에서 한 번만 조회해 새 버전을 확정한다.
        entity.setTargetVersion(getNextTargetVersion(targetType, targetOid));
        return super.insert(entity);
    }

    @Override
    public Integer getNextTargetVersion(String targetType, String targetOid) {
        // 기존 인덱스를 활용할 수 있도록 WHERE 절을 OR나 COALESCE로 합치지 않고 조회를 분리한다.
        if (targetOid == null) {
            return jpaRepository.findNextTargetVersionWithoutOid(targetType);
        }
        return jpaRepository.findNextTargetVersion(targetType, targetOid);
    }
}
