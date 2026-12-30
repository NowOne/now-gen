/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:32:09
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.dto.CmsWebhook;
import com.nowone.cms.persistence.CmsWebhookRepository;
import com.nowone.cms.service.CmsWebhookService;
import com.nowone.cms.service.util.CmsWebhookGuard;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsWebhookService")
public class DefaultCmsWebhookService extends AbstractCmService<CmsWebhook.DTO, String, CmsWebhookRepository>
        implements CmsWebhookService {

    protected final EventPublisher eventPublisher;

    /** 식별자 생성·endpoint 저장·기존 이벤트 발행 의존성을 구성한다. */
    public DefaultCmsWebhookService(
            IdGenerator idGenerator, CmsWebhookRepository cmsWebhookRepository, EventPublisher eventPublisher) {
        super(idGenerator, cmsWebhookRepository);

        this.eventPublisher = eventPublisher;
    }

    /** 필수 입력을 검증하고 구독·timeout·retry 기본값을 정규화하여 저장한다. */
    @Override
    @Transactional
    public CmsWebhook.DTO add(CmsWebhook.DTO dto) {
        CmsWebhookGuard.validateName(dto.getWebhookName());
        CmsWebhookGuard.validateUrl(dto.getWebhookUrl());
        CmsWebhookGuard.validateSecret(dto.getWebhookSecret());
        dto = dto.toBuilder()
                .eventTypes(CmsWebhookGuard.normalizeEventTypes(dto.getEventTypes()))
                .timeoutMs(CmsWebhookGuard.normalizeTimeoutMs(dto.getTimeoutMs()))
                .retryCount(CmsWebhookGuard.normalizeRetryCount(dto.getRetryCount()))
                .itemStatus(dto.getItemStatus() == null ? "ENABLED" : dto.getItemStatus())
                .build();
        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CmsWebhook.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        publish(CmsWebhook.Event.ADD, savedDTO, dto);

        return withoutSecret(savedDTO);
    }

    /** 미지정 속성은 보존하고 지정된 속성만 검증·정규화하여 부분 수정한다. */
    @Override
    @Transactional
    public CmsWebhook.DTO edit(CmsWebhook.DTO dto) {
        CmsWebhook.DTO preDTO = requiredWebhook(dto.getOid());
        if (dto.getWebhookName() != null) {
            CmsWebhookGuard.validateName(dto.getWebhookName());
        }
        if (dto.getWebhookUrl() != null) {
            CmsWebhookGuard.validateUrl(dto.getWebhookUrl());
        }
        CmsWebhookGuard.validateSecret(dto.getWebhookSecret());
        CmsWebhook.DTO prepared = dto.toBuilder()
                .webhookName(dto.getWebhookName() == null ? preDTO.getWebhookName() : dto.getWebhookName())
                .webhookUrl(dto.getWebhookUrl() == null ? preDTO.getWebhookUrl() : dto.getWebhookUrl())
                .webhookSecret(dto.getWebhookSecret() == null ? preDTO.getWebhookSecret() : dto.getWebhookSecret())
                .eventTypes(
                        dto.getEventTypes() == null
                                ? preDTO.getEventTypes()
                                : CmsWebhookGuard.normalizeEventTypes(dto.getEventTypes()))
                .timeoutMs(
                        dto.getTimeoutMs() == null
                                ? preDTO.getTimeoutMs()
                                : CmsWebhookGuard.normalizeTimeoutMs(dto.getTimeoutMs()))
                .retryCount(
                        dto.getRetryCount() == null
                                ? preDTO.getRetryCount()
                                : CmsWebhookGuard.normalizeRetryCount(dto.getRetryCount()))
                .build();
        CmsWebhook.DTO savedDTO = super.edit(prepared);

        // 이벤트 발행
        publish(CmsWebhook.Event.EDIT, savedDTO, preDTO);

        return withoutSecret(savedDTO);
    }

    /** 전달 이력의 webhook_oid 참조를 보존하도록 DELETED로 마킹한다. */
    @Override
    @Transactional
    public CmsWebhook.DTO remove(CmsWebhook.DTO dto) {
        CmsWebhook.DTO beforeDTO = repository.get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        // JPA 어댑터 remove는 delete로 물리 삭제하므로 FK 보존을 위해 edit로 마킹한다.
        CmsWebhook.DTO savedDTO =
                super.edit(dto.toBuilder().itemStatus("DELETED").build());

        // 이벤트 발행
        publish(CmsWebhook.Event.REMOVE, savedDTO, beforeDTO);

        return withoutSecret(savedDTO);
    }

    /** endpoint만 비활성화하며 하위 전달 이벤트는 변경하지 않는다. */
    @Override
    @Transactional
    public CmsWebhook.DTO disable(String oid) {
        return changeStatus(oid, "DISABLED");
    }

    /** 존재하는 endpoint를 활성화한다. */
    @Override
    @Transactional
    public CmsWebhook.DTO enable(String oid) {
        return changeStatus(oid, "ENABLED");
    }

    /** 활성 조건은 SearchParam으로 조회하고 CSV 토큰은 서비스에서 정확 비교한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsWebhook.DTO> listByEventType(String eventType) {
        SearchParam searchParam =
                SearchParam.builder().addColumn("itemStatus", "ENABLED").build();
        return list(searchParam).stream()
                .filter(dto -> subscribes(dto.getEventTypes(), eventType))
                .toList();
    }

    /** 단건 조회 응답에서 secret을 제외한다. */
    @Override
    @Transactional(readOnly = true)
    public CmsWebhook.DTO get(String oid) {
        return withoutSecret(super.get(oid));
    }

    /** 조건부 첫 행 조회 응답에서도 secret을 제외한다. */
    @Override
    @Transactional(readOnly = true)
    public CmsWebhook.DTO getFirst(SearchParam searchParam) {
        return withoutSecret(super.getFirst(searchParam));
    }

    /** 목록의 모든 행에서 secret을 제외하고 저장 DTO는 변경하지 않는다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsWebhook.DTO> list(SearchParam searchParam) {
        return super.list(searchParam).stream().map(this::withoutSecret).toList();
    }

    /** 페이징 메타데이터를 보존하면서 모든 조회 행에서 secret을 제외한다. */
    @Override
    @Transactional(readOnly = true)
    public PageResult<CmsWebhook.DTO> listWithPage(SearchParam searchParam) {
        PageResult<CmsWebhook.DTO> page = super.listWithPage(searchParam);
        List<CmsWebhook.DTO> rows = page.getList() == null
                ? null
                : page.getList().stream().map(this::withoutSecret).toList();
        return new PageResult<>(rows, page.getPage(), page.getSize(), page.getTotalCount());
    }

    /** 저장 경로에서만 원문을 읽어 null 부분 수정으로 secret이 유실되지 않게 한다. */
    private CmsWebhook.DTO requiredWebhook(String oid) {
        CmsWebhook.DTO dto = repository.get(oid);
        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        return dto;
    }

    /** 상태 변경은 기존 EDIT 이벤트로 알리며 전달 이력에는 접근하지 않는다. */
    private CmsWebhook.DTO changeStatus(String oid, String itemStatus) {
        CmsWebhook.DTO before = requiredWebhook(oid);
        CmsWebhook.DTO saved = super.edit(
                CmsWebhook.DTO.builder().oid(oid).itemStatus(itemStatus).build());
        publish(CmsWebhook.Event.EDIT, saved, before);
        return withoutSecret(saved);
    }

    /** 빈 구독은 전체이며 그 외에는 trim된 CSV 토큰을 대소문자 무시로 비교한다. */
    private boolean subscribes(String eventTypes, String eventType) {
        if (eventTypes == null || eventTypes.isBlank()) {
            return true;
        }
        return eventType != null
                && Arrays.stream(eventTypes.split(",", -1))
                        .anyMatch(type -> type.trim().equalsIgnoreCase(eventType.trim()));
    }

    /** 조회 응답에서 secret을 제외한다(GLOSSARY §5.4.6). 저장 경로에서만 사용한다. */
    private CmsWebhook.DTO withoutSecret(CmsWebhook.DTO dto) {
        return dto == null ? null : dto.toBuilder().webhookSecret(null).build();
    }

    /** 감사 이벤트에도 원문 secret을 담지 않고 기존 이벤트 타입만 사용한다. */
    private void publish(String type, CmsWebhook.DTO saved, CmsWebhook.DTO before) {
        eventPublisher.publish(new CmsWebhook.Event(type, withoutSecret(saved), withoutSecret(before)));
    }
}
