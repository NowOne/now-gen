/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-12-12 18:55:22
 */

package com.nowone.share.service.impl;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.nowone.cm.constant.CmConst;
import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.retention.RetentionPolicy;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.DateUtil;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.cmm.util.ShareHistoryChecksum;
import com.nowone.share.inter.RollbackEventInterService;
import com.nowone.share.persistence.ShareHistoryRepository;
import com.nowone.share.service.ShareHistoryService;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareHistoryService")
public class DefaultShareHistoryService extends AbstractCmService<ShareHistory.DTO, String, ShareHistoryRepository>
        implements ShareHistoryService {

    private static final Logger log = LoggerFactory.getLogger(DefaultShareHistoryService.class);

    protected final RollbackEventInterService rollbackEventService;

    public DefaultShareHistoryService(
            IdGenerator idGenerator,
            ShareHistoryRepository shareHistoryRepository,
            RollbackEventInterService rollbackEventService) {
        super(idGenerator, shareHistoryRepository);
        this.rollbackEventService = rollbackEventService;
    }

    @Override
    @Transactional
    public ShareHistory.DTO add(ShareHistory.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        return super.add(dto);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<RetentionPolicy.Target> previewRetention(String oid, RetentionPolicy policy, long at) {
        if (policy.cutoff("ShareHistory", at) <= 0) return Optional.empty();
        if (oid == null || oid.isBlank()) throw new CmException(CmErrorCode.REQUIRED_ERROR);
        ShareHistory.DTO history = repository.get(oid);
        if (history == null) return Optional.empty();
        return policy.preview("ShareHistory", history.getOid(), history.getEventTime(), at);
    }

    @Override
    public Integer getNextTargetVersion(String targetType, String targetOid) {

        return repository.getNextTargetVersion(targetType, targetOid);
    }

    @Override
    @Transactional
    public ShareHistory.DTO rollback(String oid, String reason) {
        if (oid == null || oid.isBlank()) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR);
        }

        // 같은 원본에 대한 동시 요청은 앞선 트랜잭션의 커밋 또는 취소가 끝난 뒤 판정한다.
        ShareHistory.DTO dto = repository.lockByOid(oid);
        if (!CmConst.Event.EDIT.equals(dto.getActionType()) || dto.getRollbackOid() != null) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        if (dto.getTargetOid() == null || dto.getTargetOid().isBlank()) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        if (!ShareHistoryChecksum.calculate(dto).equals(dto.getHistChecksum())) {
            throw new CmException(CmErrorCode.HASH_CODE_NOT_EQUAL);
        }
        if (StringCheck.isEmpty(dto.getHistBefore(), true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
        Integer version = dto.getTargetVersion();
        if (version == null || version <= 0 || repository.hasRollbackConflict(dto)) {
            throw new CmException(CmErrorCode.INVALID_STATUS);
        }
        Runnable publishRollback = rollbackEventService.prepare(dto);

        long curTime = DateUtil.currentTime();
        String newHistoryOid = newOid();
        CmRequestContext context = CmScopedHelper.ctxOrSystem();
        String sessionId = context.getSessionId();
        String requestId = context.getRequestId();
        // 요청이 없으면 합성 컨텍스트마다 순번이 1로 시작하므로 새 이력별로 요청 키를 구분한다.
        if (StringCheck.isEmpty(requestId, true) || CmScopedHelper.SYSTEM_REQUEST_ID.equals(requestId)) {
            requestId = CmScopedHelper.SYSTEM_REQUEST_ID + "-" + newHistoryOid;
        }

        ShareHistory.DTO rollbackDTO = dto.toBuilder()
                .oid(newHistoryOid)
                .sessionId(StringCheck.isEmpty(sessionId, true) ? CmScopedHelper.SYSTEM_SESSION_ID : sessionId)
                .requestId(requestId)
                .requestSeq(context.nextRequestSeq())
                .eventTime(curTime)
                .rollbackOid(dto.getOid())
                .targetVersion(null) // 원본 버전을 복사하지 않고 저장 시 새 버전을 확정한다.
                .histBefore(dto.getHistAfter())
                .histAfter(dto.getHistBefore())
                .actionType(CmConst.Event.ROLLBACK)
                .histReason(reason)
                .histSummary(CmConst.Event.ROLLBACK)
                .insertTime(curTime)
                .build();

        repository.add(rollbackDTO.toBuilder()
                .histChecksum(ShareHistoryChecksum.calculate(rollbackDTO))
                .build());

        try {
            publishRollback.run();
        } catch (RuntimeException failure) {
            // 예외 메시지에는 사용자 데이터가 포함될 수 있다. 원래 예외를 전파해 이력 저장도 취소한다.
            log.error(
                    "롤백 이벤트 발행 실패 historyOid={} rollbackHistoryOid={} exception={}",
                    dto.getOid(),
                    newHistoryOid,
                    failure.getClass().getName());
            throw failure;
        }

        return dto;
    }
    /** 저장된 필드만 비교한다. 요약과 복원할 수 없는 제한 스냅샷의 변경 필드는 추정하지 않는다. */
    @Override
    @Transactional(readOnly = true)
    public Changes changes(String oid) {
        ShareHistory.DTO history = get(oid);
        if (history == null) throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        Integer version = history.getTargetVersion();
        Integer previous = version != null && version > 1 ? version - 1 : null;
        if (history.getHistBefore() == null
                && !CmConst.Event.ADD.equals(history.getActionType())
                && !String.valueOf(history.getHistSummary()).contains(" DIFF ")) {
            return new Changes(previous, version, List.of());
        }
        JsonObject before = fields(history.getHistBefore());
        JsonObject after = fields(history.getHistAfter());
        TreeSet<String> changed = new TreeSet<>(before.keySet());
        changed.addAll(after.keySet());
        changed.removeIf(field -> Objects.equals(before.get(field), after.get(field)));
        return new Changes(previous, version, List.copyOf(changed));
    }

    private JsonObject fields(String json) {
        if (json == null) return new JsonObject();
        try {
            return JsonParser.parseString(json).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException invalid) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
        }
    }

    @Override
    public ShareHistory.DTO edit(ShareHistory.DTO dto) {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    public ShareHistory.DTO remove(ShareHistory.DTO dto) {
        throw new CmException(CmErrorCode.ACCESS_DENIED);
    }
}
