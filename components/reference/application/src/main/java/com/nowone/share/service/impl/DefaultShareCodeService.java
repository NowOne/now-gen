/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-02 11:47:42
 */

package com.nowone.share.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.cmm.util.ShareCodeRules;
import com.nowone.share.persistence.ShareCodeRepository;
import com.nowone.share.service.ShareCodeService;
import com.nowone.share.service.event.ShareModelEvents;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultShareCodeService")
public class DefaultShareCodeService extends AbstractCmService<ShareCode.DTO, String, ShareCodeRepository>
        implements ShareCodeService, CodeCatalogWriter {

    private final EventPublisher eventPublisher;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public int applyCatalog(String actor) {
        int count = 0;
        for (CodeCatalog.Entry entry : codeCatalog.entries) {
            java.util.List<ShareCode.DTO> matches = list(com.nowone.cm.data.search.SearchParam.builder()
                    .isOr(false)
                    .addColumn("codeType", entry.type())
                    .addColumn("code", entry.code())
                    .build());
            if (matches.isEmpty()) {
                insertCode(ShareCode.DTO
                        .builder()
                        .codeType(entry.type())
                        .code(entry.code())
                        .codeName(entry.name())
                        .itemStatus(com.nowone.cm.constant.CmConst.ItemStatus.ENABLED)
                        .insertUser(actor)
                        .build());
                count++;
            } else {
                ShareCode.DTO before =
                        repository.getForUpdate(matches.getFirst().getOid());
                if (matches.size() != 1
                        || !entry.type().equals(before.getCodeType())
                        || !entry.code().equals(before.getCode()))
                    throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR);
                if (entry.policy() == CodeCatalog.Policy.SYSTEM && !entry.name().equals(before.getCodeName())) {
                    updateCode(
                            before.toBuilder()
                                    .codeName(entry.name())
                                    .updateUser(actor)
                                    .build(),
                            before);
                    count++;
                }
            }
        }
        return count;
    }

    private final CodeCatalog codeCatalog;

    @org.springframework.beans.factory.annotation.Autowired
    public DefaultShareCodeService(
            IdGenerator idGenerator, ShareCodeRepository shareCodeRepository, EventPublisher eventPublisher) {
        this(idGenerator, shareCodeRepository, eventPublisher, CodeCatalog.load());
    }

    DefaultShareCodeService(
            IdGenerator idGenerator,
            ShareCodeRepository shareCodeRepository,
            EventPublisher eventPublisher,
            CodeCatalog codeCatalog) {
        super(idGenerator, shareCodeRepository);
        this.codeCatalog = codeCatalog;
        this.eventPublisher = eventPublisher;
    }

    /** 캐시 적중 여부와 관계없이 현재 회사의 코드 수정과 같은 행 잠금으로 판정한다. */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireSelectable(String codeType, String oid) {
        if (codeType == null || codeType.isBlank() || oid == null || oid.isBlank()) {
            throw new CmException("codeOid", CmErrorCode.DATA_VALIDATE_ERROR);
        }
        ShareCode.DTO code = repository.getForUpdate(oid);
        if (code == null || !code.isUse() || !codeType.equals(code.getCodeType())) {
            throw new CmException("codeOid", CmErrorCode.DATA_VALIDATE_ERROR);
        }
    }

    @Override
    @Transactional
    public ShareCode.DTO add(ShareCode.DTO dto) {
        dto = ShareCodeRules.validate(dto, true);
        codeCatalog.requireWrite(null, dto);
        return insertCode(dto);
    }

    private ShareCode.DTO insertCode(ShareCode.DTO dto) {
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        ShareCode.DTO saved = super.add(ShareCodeRules.validate(dto, true));
        eventPublisher.publish(ShareModelEvents.code(ShareCode.Event.ADD, saved, null));
        return saved;
    }

    @Override
    @Transactional
    public ShareCode.DTO edit(ShareCode.DTO dto) {
        // 서버 내부 부분 변경은 잠금 후 최신 값에 적용한다. 화면 수정은 GraphQL에서 버전을 필수로 받는다.
        ShareCode.DTO before = repository.getForUpdate(dto.getOid());
        if (dto.getUpdateTime() == null) {
            // 내부 캐시 갱신에 쓰는 유형·표시명·사용 상태 중 한 항목만 허용한다.
            int fields = (dto.getCodeType() == null ? 0 : 1)
                    + (dto.getCodeName() == null ? 0 : 1)
                    + (dto.getItemStatus() == null ? 0 : 1);
            if (fields != 1
                    || dto.getCode() != null
                    || dto.getCodeNote() != null
                    || dto.getSortOrder() != null
                    || Boolean.TRUE.equals(dto.getClearCodeNote())
                    || Boolean.TRUE.equals(dto.getDefaultSortOrder())) {
                throw CmException.builder()
                        .errorId("UPDATE_CONFLICT")
                        .statusCode(409)
                        .msgId("error.edit.reload")
                        .build();
            }
        }
        if (dto.getUpdateTime() != null && !dto.getUpdateTime().equals(before.getUpdateTime())) {
            throw CmException.builder()
                    .errorId("UPDATE_CONFLICT")
                    .statusCode(409)
                    .msgId("error.edit.reload")
                    .data("currentUpdateTime", String.valueOf(before.getUpdateTime()))
                    .data("expectedUpdateTime", dto.getUpdateTime().toString())
                    .build();
        }
        codeCatalog.requireWrite(before, ShareCodeRules.validate(dto, false));
        return updateCode(dto, before);
    }

    private ShareCode.DTO updateCode(ShareCode.DTO dto, ShareCode.DTO before) {
        ShareCode.DTO saved = super.edit(ShareCodeRules.validate(dto, false));
        eventPublisher.publish(ShareModelEvents.code(ShareCode.Event.EDIT, saved, before));
        return saved;
    }

    @Override
    @Transactional
    public ShareCode.DTO remove(ShareCode.DTO dto) {
        if (!codeCatalog.entries.isEmpty()) codeCatalog.requireWrite(repository.getForUpdate(dto.getOid()), null);
        ShareCode.DTO removed = super.remove(dto);
        if (removed != null) {
            eventPublisher.publish(ShareModelEvents.code(ShareCode.Event.REMOVE, removed, null));
        }
        return removed;
    }
}
