/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:30:37
 */

package com.nowone.cms.service.impl;

import static com.nowone.cms.service.util.CmsMappingGuard.required;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.OpType;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentMediaRef;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentMediaRefRepository;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.service.CmsContentMediaRefService;
import com.nowone.cms.service.CmsMediaValidator;
import com.nowone.cms.service.util.CmsContentGuard;
import com.nowone.cms.service.util.CmsContentMediaRefGuard;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 콘텐츠-미디어 참조 서비스.
 *
 * <p>미디어 참조는 항상 특정 콘텐츠의 특정 리비전에 귀속된다. {@code cnt_oid} 와
 * {@code rev_oid} 는 변경할 수 없고, {@code field_key} · {@code media_oid} ·
 * {@code sort_order} 만 변경할 수 있다. 해제는 물리 삭제가 아니라
 * {@code item_status=DISABLED} 전환이다. ({@code components/content/GLOSSARY.md} §5.9)</p>
 */
@Service("defaultCmsContentMediaRefService")
public class DefaultCmsContentMediaRefService
        extends AbstractCmService<CmsContentMediaRef.DTO, String, CmsContentMediaRefRepository>
        implements CmsContentMediaRefService {

    private final CmsContentRepository cmsContentRepository;

    private final CmsContentRevisionRepository cmsContentRevisionRepository;

    /** 외부 미디어 소유권 검증 포트. 실행 모듈에서 구현이 제공되지 않을 수 있다. */
    private final ObjectProvider<CmsMediaValidator> mediaValidatorProvider;

    protected final EventPublisher eventPublisher;

    /** 콘텐츠·리비전 검증과 미디어 소유권 검증, 참조 저장 및 기존 이벤트 발행 의존성을 구성한다. */
    public DefaultCmsContentMediaRefService(
            IdGenerator idGenerator,
            CmsContentMediaRefRepository cmsContentMediaRefRepository,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository cmsContentRevisionRepository,
            ObjectProvider<CmsMediaValidator> mediaValidatorProvider,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsContentMediaRefRepository);

        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentRevisionRepository = cmsContentRevisionRepository;
        this.mediaValidatorProvider = mediaValidatorProvider;
        this.eventPublisher = eventPublisher;
    }

    /** 생성 기본 진입점에도 연결 규칙을 적용한다. */
    @Override
    @Transactional
    public CmsContentMediaRef.DTO add(CmsContentMediaRef.DTO dto) {
        ordinary(dto.getFieldKey());
        return connectCommand(dto);
    }

    /** 수정은 콘텐츠·리비전 식별자의 불변성과 대상 미디어 소유권을 검증한다. */
    @Override
    @Transactional
    public CmsContentMediaRef.DTO edit(CmsContentMediaRef.DTO dto) {
        CmsContentMediaRef.DTO before = requiredRef(dto.getOid());
        if (dto.getCntOid() != null && !Objects.equals(before.getCntOid(), dto.getCntOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"cntOid"});
        }
        if (dto.getRevOid() != null && !Objects.equals(before.getRevOid(), dto.getRevOid())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"revOid"});
        }

        String fieldKey = dto.getFieldKey() == null ? before.getFieldKey() : dto.getFieldKey();
        ordinary(before.getFieldKey());
        ordinary(fieldKey);
        String mediaOid = dto.getMediaOid() == null ? before.getMediaOid() : dto.getMediaOid();
        CmsContentMediaRefGuard.validateFieldKey(fieldKey);
        CmsContentMediaRefGuard.validateMediaOid(mediaOid);
        CmsContentMediaRefGuard.validateSortOrder(dto.getSortOrder(), false);

        CmsContentRevision.DTO revision = requiredRevision(before.getRevOid());
        validateMediaOwnership(mediaOid);
        validateOgImageSnapshot(revision, fieldKey, mediaOid);
        validateDuplicate(before, fieldKey, mediaOid);

        return update(
                before,
                before.toBuilder()
                        .fieldKey(fieldKey)
                        .mediaOid(mediaOid)
                        .sortOrder(dto.getSortOrder() == null ? before.getSortOrder() : dto.getSortOrder())
                        .build());
    }

    /** 생성 기본 삭제도 DISABLED 전환으로 위임하여 물리 삭제·DELETED 전환을 하지 않는다. */
    @Override
    @Transactional
    public CmsContentMediaRef.DTO remove(CmsContentMediaRef.DTO dto) {
        return unlink(dto.getOid());
    }

    /** 활성 중복은 오류이고 비활성 연결만 같은 행으로 복구한다. */
    @Override
    @Transactional
    public CmsContentMediaRef.DTO connect(
            String cntOid, String revOid, String fieldKey, String mediaOid, Long sortOrder) {
        ordinary(fieldKey);
        return connectCommand(CmsContentMediaRef.DTO
                .builder()
                .cntOid(cntOid)
                .revOid(revOid)
                .fieldKey(fieldKey)
                .mediaOid(mediaOid)
                .sortOrder(sortOrder)
                .build());
    }

    /** 해제는 행 상태 수정이므로 기존 EDIT 이벤트를 발행한다(물리 삭제 REMOVE가 아님). */
    @Override
    @Transactional
    public CmsContentMediaRef.DTO unlink(String oid) {
        CmsContentMediaRef.DTO before = requiredRef(oid);
        if (!CmConst.ItemStatus.ENABLED.equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        return update(
                before,
                before.toBuilder().itemStatus(CmConst.ItemStatus.DISABLED).build());
    }

    /** 단건 정렬 값 수정이므로 기존 EDIT 이벤트를 발행한다. */
    @Override
    @Transactional
    public CmsContentMediaRef.DTO reorder(String oid, Long sortOrder) {
        CmsContentMediaRefGuard.validateSortOrder(sortOrder, true);
        CmsContentMediaRef.DTO before = requiredRef(oid);
        if (!CmConst.ItemStatus.ENABLED.equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        return update(before, before.toBuilder().sortOrder(sortOrder).build());
    }

    /** 콘텐츠 범위 조회는 이벤트를 발행하지 않고 활성 조건 및 결정적 정렬을 적용한다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentMediaRef.DTO> listByContent(String cntOid) {
        required(cntOid, "cntOid");
        return listOrdered(SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addSort("revOid", SortOrderType.ASC)
                .addSort("fieldKey", SortOrderType.ASC));
    }

    /** 리비전 범위 조회는 정렬 값·등록 시각·OID 순으로 결정적이다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentMediaRef.DTO> listByRevision(String cntOid, String revOid) {
        required(cntOid, "cntOid");
        required(revOid, "revOid");
        return listOrdered(SearchParam.builder().addColumn("cntOid", cntOid).addColumn("revOid", revOid));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsContentMediaRef.DTO> listByRevisions(Map<String, String> revisions) {
        if (revisions.isEmpty()) return List.of();
        return listOrdered(SearchParam.builder()
                        .addColumn("cntOid", List.copyOf(revisions.keySet()), OpType.IN)
                        .addColumn("revOid", List.copyOf(revisions.values()), OpType.IN))
                .stream()
                .filter(ref -> ref.getRevOid().equals(revisions.get(ref.getCntOid())))
                .toList();
    }

    /** 미디어 범위 조회는 정렬 값·등록 시각·OID 순으로 결정적이다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentMediaRef.DTO> listByMedia(String mediaOid) {
        required(mediaOid, "mediaOid");
        return listOrdered(SearchParam.builder().addColumn("mediaOid", mediaOid));
    }

    /** 필드 범위 조회는 정렬 값·등록 시각·OID 순으로 결정적이다. */
    @Override
    @Transactional(readOnly = true)
    public List<CmsContentMediaRef.DTO> listByField(String cntOid, String revOid, String fieldKey) {
        required(cntOid, "cntOid");
        required(revOid, "revOid");
        required(fieldKey, "fieldKey");
        return listOrdered(SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("revOid", revOid)
                .addColumn("fieldKey", fieldKey));
    }

    /** 연결 명령을 공통 규칙으로 처리한다. 신규 행에는 ADD, 복구에는 EDIT 이벤트를 사용한다. */
    private void ordinary(String key) {
        if (key != null && key.startsWith("editor_")) throw new CmException(CmErrorCode.ACCESS_DENIED);
    }

    @Override
    @Transactional
    public void bindFile(String cntOid, String revOid, String fieldKey, String mediaOid) {
        if (!fieldKey.matches("editor_(public|private)_(body|cover|file)"))
            throw new CmException(CmErrorCode.ACCESS_DENIED);
        connectCommand(CmsContentMediaRef.DTO
                .builder()
                .cntOid(cntOid)
                .revOid(revOid)
                .fieldKey(fieldKey)
                .mediaOid(mediaOid)
                .sortOrder(0L)
                .build());
    }

    private CmsContentMediaRef.DTO connectCommand(CmsContentMediaRef.DTO command) {
        CmsContentMediaRefGuard.validateRequired(
                command.getCntOid(), command.getRevOid(), command.getFieldKey(), command.getMediaOid());
        CmsContentMediaRefGuard.validateSortOrder(command.getSortOrder(), false);

        CmsContent.DTO content = requiredContent(command.getCntOid());
        CmsContentRevision.DTO revision = requiredRevision(command.getRevOid());
        CmsContentGuard.assertRevisionBelongsTo(revision, command.getCntOid());
        validateMediaOwnership(command.getMediaOid());
        validateOgImageSnapshot(revision, command.getFieldKey(), command.getMediaOid());

        CmsContentMediaRef.DTO before =
                existingRef(command.getCntOid(), command.getRevOid(), command.getFieldKey(), command.getMediaOid());
        if (before != null && CmConst.ItemStatus.ENABLED.equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"mediaOid"});
        }
        if (before != null && !CmConst.ItemStatus.DISABLED.equals(before.getItemStatus())) {
            throw new CmException(CmErrorCode.INVALID_STATUS, new String[] {"itemStatus"});
        }
        if (before != null) {
            return update(
                    before,
                    before.toBuilder()
                            .itemStatus(CmConst.ItemStatus.ENABLED)
                            .sortOrder(command.getSortOrder() == null ? before.getSortOrder() : command.getSortOrder())
                            .build());
        }

        CmsContentMediaRef.DTO created = command.toBuilder()
                // comp_oid 컬럼은 제거되었다. 테넌트는 스키마로 구분하므로 DTO 호환 필드로만 남긴 값이고
                // 저장·스코핑에는 사용하지 않는다. 미지정이면 콘텐츠 값을 복사한다.
                .compOid(command.getCompOid() == null ? content.getCompOid() : command.getCompOid())
                .oid(StringCheck.isEmpty(command.getOid(), true) ? newOid() : command.getOid())
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .sortOrder(
                        command.getSortOrder() == null ? CmsConst.MediaRef.DEFAULT_SORT_ORDER : command.getSortOrder())
                .build();
        CmsContentMediaRef.DTO saved = super.add(created);
        eventPublisher.publish(new CmsContentMediaRef.Event(CmsContentMediaRef.Event.ADD, saved, command));
        return saved;
    }

    /** 콘텐츠를 잠그고 존재를 확인한다. */
    private CmsContent.DTO requiredContent(String cntOid) {
        CmsContent.DTO content = cmsContentRepository.getForUpdate(cntOid);
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"cntOid"});
        }
        return content;
    }

    /** 리비전을 조회하고 존재를 확인한다. 소속 판정은 공통 가드가 담당한다. */
    private CmsContentRevision.DTO requiredRevision(String revOid) {
        CmsContentRevision.DTO revision = cmsContentRevisionRepository.get(revOid);
        if (revision == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"revOid"});
        }
        return revision;
    }

    /** 참조를 OID 로 조회하고 존재를 확인한다. */
    private CmsContentMediaRef.DTO requiredRef(String oid) {
        required(oid, "oid");
        CmsContentMediaRef.DTO found = get(oid);
        if (found == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }
        return found;
    }

    /**
     * 외부 미디어의 존재를 검증한다.
     *
     * <p>검증 포트가 없는 환경에서는 외부 참조 검증만 생략한다. 회사는 스키마로 구분하므로
     * 소유 회사 비교는 하지 않는다.</p>
     */
    private void validateMediaOwnership(String mediaOid) {
        CmsMediaValidator validator = mediaValidatorProvider.getIfAvailable();
        if (validator == null) {
            return;
        }
        if (validator.exists(mediaOid)) {
            return;
        }

        throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"mediaOid"});
    }

    /** OG 이미지 필드 키는 리비전 스냅샷과 일치해야 한다. */
    private void validateOgImageSnapshot(CmsContentRevision.DTO revision, String fieldKey, String mediaOid) {
        if (!CmsConst.MediaRef.OG_IMAGE_FIELD_KEY.equals(fieldKey)) {
            return;
        }
        String snapshot = revision.getOgImageMediaOid();
        if (StringCheck.isEmpty(snapshot, true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"ogImageMediaOid"});
        }
        if (!Objects.equals(snapshot, mediaOid)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"mediaOid"});
        }
    }

    /** 자기 자신을 제외하고 같은 조합의 활성 참조가 있는지 확인한다. */
    private void validateDuplicate(CmsContentMediaRef.DTO before, String fieldKey, String mediaOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", before.getCntOid())
                .addColumn("revOid", before.getRevOid())
                .addColumn("fieldKey", fieldKey)
                .addColumn("mediaOid", mediaOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();
        for (CmsContentMediaRef.DTO found : list(searchParam)) {
            if (!Objects.equals(found.getOid(), before.getOid())) {
                throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"mediaOid"});
            }
        }
    }

    /** 수정 전후를 기존 EDIT 이벤트로 전달해 상태·정렬 변경을 동일하게 알린다. */
    private CmsContentMediaRef.DTO update(CmsContentMediaRef.DTO before, CmsContentMediaRef.DTO command) {
        CmsContentMediaRef.DTO saved = super.edit(command);
        eventPublisher.publish(new CmsContentMediaRef.Event(CmsContentMediaRef.Event.EDIT, saved, before));
        return saved;
    }

    /** 콘텐츠·리비전·필드 키·미디어 조합의 기존 참조를 찾는다. 없으면 null 을 반환한다. */
    private CmsContentMediaRef.DTO existingRef(String cntOid, String revOid, String fieldKey, String mediaOid) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntOid", cntOid)
                .addColumn("revOid", revOid)
                .addColumn("fieldKey", fieldKey)
                .addColumn("mediaOid", mediaOid)
                .addSort("insertTime", SortOrderType.DESC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return getFirst(searchParam);
    }

    private List<CmsContentMediaRef.DTO> listOrdered(SearchParam.Builder query) {
        return list(query.addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .addSort("sortOrder", SortOrderType.ASC)
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build());
    }
}
