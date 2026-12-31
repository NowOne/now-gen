/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:41
 */

package com.nowone.cms.service.impl;

import com.nowone.cm.data.id.IdGenerator;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.event.EventPublisher;
import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cm.service.abst.AbstractCmService;
import com.nowone.cm.util.StringCheck;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsRouteRepository;
import com.nowone.cms.service.CmsContentService;
import com.nowone.cms.service.CmsRouteService;
import com.nowone.cms.service.util.CmsRouteGuard;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsRouteService")
public class DefaultCmsRouteService extends AbstractCmService<CmsRoute.DTO, String, CmsRouteRepository>
        implements CmsRouteService {

    private final CmsContentRepository cmsContentRepository;

    private final CmsContentService cmsContentService;

    protected final EventPublisher eventPublisher;

    /**
     * 라우트 서비스 의존성을 구성한다.
     * @param idGenerator 식별자 생성기
     * @param cmsRouteRepository 라우트 저장소
     * @param cmsContentRepository 콘텐츠 잠금 앵커 저장소
     * @param cmsContentService 서비스중 콘텐츠 조회 서비스
     * @param eventPublisher 이벤트 발행기
     */
    public DefaultCmsRouteService(
            IdGenerator idGenerator,
            CmsRouteRepository cmsRouteRepository,
            CmsContentRepository cmsContentRepository,
            CmsContentService cmsContentService,
            EventPublisher eventPublisher) {
        super(idGenerator, cmsRouteRepository);

        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentService = cmsContentService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * 상태와 무관하게 점유된 경로를 한 건 조회한다.
     *
     * <p>기본 경로 폴백이나 콘텐츠 해석을 하지 않는다.</p>
     *
     * @param cntLocale 로케일
     * @param cntPath 경로
     * @return 라우트 또는 null
     */
    @Override
    @Transactional(readOnly = true)
    public CmsRoute.DTO findOccupiedPath(String cntLocale, String cntPath) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntLocale", cntLocale)
                .addColumn("cntPath", cntPath)
                .build();
        return getFirst(searchParam);
    }

    /**
     * 상태와 무관하게 점유된 경로를 한 건 조회한다.
     *
     * @param cntLocale 로케일
     * @param cntPath 경로
     * @return 라우트 또는 null
     */
    private CmsRoute.DTO findPath(String cntLocale, String cntPath) {
        return findOccupiedPath(cntLocale, cntPath);
    }

    /**
     * 상태 필터 없이 경로 점유를 등록 순서로 조회한다.
     *
     * @param cntPath 경로
     * @return 등록 순서의 라우트 목록
     */
    private List<CmsRoute.DTO> findPathList(String cntPath) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntPath", cntPath)
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 상태 필터 없이 기본 경로 점유를 등록 순서로 조회한다.
     *
     * @param cntPath 경로
     * @return 등록 순서의 기본 라우트 목록
     */
    private List<CmsRoute.DTO> findPrimaryPathList(String cntPath) {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("cntPath", cntPath)
                .addColumn("primaryYn", "Y")
                .addSort("insertTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 활성 exact 경로, 기본 경로, 최초 등록 경로 순으로 잠금 없이 해석한다.
     *
     * @param locale 선택 로케일
     * @param path 해석할 경로
     * @return 경로와 서비스중 콘텐츠 또는 해석 실패 시 null
     * @throws CmException 입력 검증 오류
     */
    @Override
    @Transactional(readOnly = true)
    public CmsRoute.ResolveResult resolve(String locale, String path) {

        String normalizedPath = CmsRouteGuard.normalizeAndValidatePath(path);
        CmsRoute.DTO route = null;
        if (!StringCheck.isEmpty(locale, true)) {
            String normalizedLocale = CmsRouteGuard.normalizeAndValidateLocale(locale);
            route = findPath(normalizedLocale, normalizedPath);
            if (route != null && !"ENABLED".equals(route.getItemStatus())) {
                route = null;
            }
        }
        if (route == null) {
            route = findPrimaryPathList(normalizedPath).stream()
                    .filter(candidate -> "ENABLED".equals(candidate.getItemStatus()))
                    .findFirst()
                    .orElse(null);
        }
        if (route == null) {
            route = findPathList(normalizedPath).stream()
                    .filter(candidate -> "ENABLED".equals(candidate.getItemStatus()))
                    .findFirst()
                    .orElse(null);
        }
        if (route == null || repository.hasStaffBoard(route.getCntOid())) {
            return null;
        }
        return live(route);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CmsRoute.ResolveResult> site(CmsRoute.Site site, String path, int offset, int size) {
        if (site.board() != null && !site.allowedBoards().contains(site.board())) return List.of();
        return repository.siteResults(site, path, offset, size).stream()
                .map(row -> row.getContent() == null ? live(row.getRoute()) : row)
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CmsRoute.Results search(CmsRoute.Site site, String keyword, int offset, int size) {
        if (keyword == null || keyword.isBlank() || keyword.length() > 100 || offset < 0 || size < 1 || size > 100)
            return new CmsRoute.Results(0, List.of());
        return repository.search(site, keyword.strip(), offset, size);
    }

    @Override
    @Transactional(readOnly = true)
    public String preferredBoard(CmsRoute.Site site, String oid) {
        return repository.preferredBoards(site, List.of(oid)).get(oid);
    }

    private CmsRoute.ResolveResult live(CmsRoute.DTO route) {
        CmsContent.DTO content;
        try {
            content = cmsContentService.getLiveContent(route.getCntOid());
        } catch (CmException exception) {
            // 부재만 해석 실패로 변환한다. 권한 오류와 예상 밖 업무 오류는 보존한다.
            if (CmErrorCode.DATA_NOT_FOUND.getErrorId().equals(exception.getErrorId())) {
                return null;
            }
            throw exception;
        }
        if (content == null || "DELETED".equals(content.getItemStatus())) {
            return null;
        }
        return new CmsRoute.ResolveResult(route, content);
    }

    /**
     * 콘텐츠 행, 라우트 행 순으로 잠그고 정규화된 라우트를 등록한다.
     * @param dto 저장 명령
     * @return 저장된 라우트
     * @throws CmException 입력, 콘텐츠 정합 또는 중복 오류
     */
    @Override
    @Transactional
    public CmsRoute.DTO add(CmsRoute.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        dto = prepare(dto, true);
        CmsRoute.DTO savedDTO = super.add(dto);
        reconcilePrimary(savedDTO);

        // 이벤트 발행
        eventPublisher.publish(new CmsRoute.Event(CmsRoute.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    /**
     * 정규화 및 기본 라우트 단일성을 적용해 수정한다.
     * @param dto 수정 명령
     * @return 저장된 라우트
     * @throws CmException 입력, 콘텐츠 부재 또는 중복 오류
     */
    @Override
    @Transactional
    public CmsRoute.DTO edit(CmsRoute.DTO dto) {
        validateRequired(dto);
        CmsRoute.DTO preDTO = get(dto.getOid());
        CmsRouteGuard.assertRouteOwned(preDTO);
        if (dto.getPrimaryYn() == null) {
            dto = dto.toBuilder().primaryYn(preDTO.getPrimaryYn()).build();
        }
        dto = prepare(dto, false);

        CmsRoute.DTO savedDTO = super.edit(dto);
        reconcilePrimary(savedDTO);

        // 이벤트 발행
        eventPublisher.publish(new CmsRoute.Event(CmsRoute.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    /**
     * 기존 삭제 흐름과 이벤트를 유지한다.
     * @param dto 삭제 명령
     * @return 삭제된 라우트 또는 null
     */
    @Override
    @Transactional
    public CmsRoute.DTO remove(CmsRoute.DTO dto) {
        CmsRoute.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CmsRoute.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsRoute.Event(CmsRoute.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    /**
     * 경로 점유를 유지하며 비활성화한다.
     *
     * @param oid 라우트
     * @return 저장된 라우트
     * @throws CmException 미존재 또는 상태 오류
     */
    @Override
    @Transactional
    public CmsRoute.DTO disable(String oid) {
        return changeStatus(oid, "DISABLED");
    }

    /**
     * 라우트를 재활성화한다.
     *
     * @param oid 라우트
     * @return 저장된 라우트
     * @throws CmException 미존재 또는 상태 오류
     */
    @Override
    @Transactional
    public CmsRoute.DTO enable(String oid) {
        return changeStatus(oid, "ENABLED");
    }

    /** 라우트만 잠그고 콘텐츠는 일반 조회하여 잠금 순서 역전을 방지한다. */
    private CmsRoute.DTO changeStatus(String oid, String target) {
        CmsRoute.DTO before = repository.findByOidForUpdate(oid);
        CmsRouteGuard.assertRouteOwned(before);
        assertContentExists(cmsContentRepository.get(before.getCntOid()));
        CmsRouteGuard.assertStatusChangeAllowed(before.getItemStatus());
        if (target.equals(before.getItemStatus())) {
            return before;
        }
        CmsRoute.DTO saved =
                repository.edit(before.toBuilder().itemStatus(target).build());
        eventPublisher.publish(new CmsRoute.Event(
                CmsRoute.Event.EDIT,
                saved,
                before,
                Map.of("beforeItemStatus", before.getItemStatus(), "afterItemStatus", target)));
        return saved;
    }

    /**
     * 항상 존재하는 콘텐츠 행이 빈 조합의 동시 등록까지 직렬화한다. 잠금 순서는 콘텐츠 → 라우트다.
     * 라우트 조합 잠금만으로는 빈 조합의 단일 기본 라우트를 보장할 수 없다.
     */
    private CmsRoute.DTO prepare(CmsRoute.DTO dto, boolean adding) {
        validateRequired(dto);
        String primary = dto.getPrimaryYn();
        if (adding && StringCheck.isEmpty(primary, true)) {
            primary = "N";
        }
        CmsRouteGuard.validatePrimaryYn(primary);
        dto = dto.toBuilder()
                .cntPath(CmsRouteGuard.normalizeAndValidatePath(dto.getCntPath()))
                .cntLocale(CmsRouteGuard.normalizeAndValidateLocale(dto.getCntLocale()))
                .primaryYn(primary)
                .build();
        assertContentExists(cmsContentRepository.getForUpdate(dto.getCntOid()));
        CmsRoute.DTO occupied = findPath(dto.getCntLocale(), dto.getCntPath());
        if (occupied != null && (adding || !Objects.equals(dto.getOid(), occupied.getOid()))) {
            throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"cntPath"});
        }
        demoteOthers(dto);
        return dto;
    }

    /** 필수 콘텐츠 입력 오류를 일관된 검증 오류로 반환한다. */
    private void validateRequired(CmsRoute.DTO dto) {
        if (StringCheck.isEmpty(dto.getCntOid(), true)) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntOid"});
        }
    }

    /**
     * 콘텐츠 존재를 확인한다.
     *
     * <p>회사는 스키마로 구분하므로 같은 스키마 안의 콘텐츠는 같은 회사 소유다. 따라서 DTO 의
     * 회사 값은 소유권 비교에 사용하지 않는다.</p>
     */
    private void assertContentExists(CmsContent.DTO content) {
        if (content == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND);
        }
    }

    /** 고정 순서의 조합 행 잠금 후 다른 기본 라우트를 내린다. N 요청은 기존 기본값을 건드리지 않는다. */
    private void demoteOthers(CmsRoute.DTO route) {
        for (CmsRoute.DTO candidate :
                repository.findByCntOidAndCntLocaleForUpdate(route.getCntOid(), route.getCntLocale())) {
            if ("Y".equals(route.getPrimaryYn())
                    && "Y".equals(candidate.getPrimaryYn())
                    && !Objects.equals(route.getOid(), candidate.getOid())) {
                repository.edit(candidate.toBuilder().primaryYn("N").build());
            }
        }
    }

    /**
     * 저장 후 경합 정리용 보조 재조회다. 상대 미커밋 행은 보이지 않으므로 단일성의 근거는
     * 이 재조회가 아니라 저장 전 콘텐츠 행 잠금의 직렬화다.
     */
    private void reconcilePrimary(CmsRoute.DTO saved) {
        if ("Y".equals(saved.getPrimaryYn())) {
            demoteOthers(saved);
        }
    }
}
