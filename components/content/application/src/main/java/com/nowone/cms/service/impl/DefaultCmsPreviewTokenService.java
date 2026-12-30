/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2026-11-03 13:31:27
 */

package com.nowone.cms.service.impl;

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
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.cmm.dto.CmsRoute;
import com.nowone.cms.cmm.util.CmsPreviewTokenHash;
import com.nowone.cms.cmm.util.CmsSceneValidator;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import com.nowone.cms.persistence.CmsPreviewTokenRepository;
import com.nowone.cms.service.CmsPreviewTokenService;
import com.nowone.cms.service.CmsRouteService;
import com.nowone.cms.service.util.CmsPreviewTokenGuard;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service("defaultCmsPreviewTokenService")
public class DefaultCmsPreviewTokenService
        extends AbstractCmService<CmsPreviewToken.DTO, String, CmsPreviewTokenRepository>
        implements CmsPreviewTokenService, CmsPreviewTokenWriter {

    /** 활성 상태 값. 폐기 전까지 유지된다. */
    private static final String STATUS_ENABLED = "ENABLED";

    /** 폐기 상태 값. 물리 삭제 없이 감사 이력을 보존한다. */
    private static final String STATUS_DISABLED = "DISABLED";

    /** 발급 시도 최대 횟수. 해시 유일 충돌 시 1회 재시도한다. */
    private static final int MAX_ISSUE_ATTEMPTS = 2;

    protected final EventPublisher eventPublisher;

    protected final CmsRouteService cmsRouteService;

    /** 미리보기 대상 콘텐츠 조회용 저장소. SCENE 실행용 재검증에만 사용한다. */
    protected final CmsContentRepository cmsContentRepository;

    /** 미리보기 대상 리비전 본문 조회용 저장소. SCENE 실행용 재검증에만 사용한다. */
    protected final CmsContentRevisionRepository cmsContentRevisionRepository;

    /** 자기 참조는 지연 조회하여 각 건의 호출이 반드시 트랜잭션 프록시를 통과하게 한다. */
    protected final ObjectProvider<CmsPreviewTokenWriter> objectProvider;

    public DefaultCmsPreviewTokenService(
            IdGenerator idGenerator,
            CmsPreviewTokenRepository cmsPreviewTokenRepository,
            EventPublisher eventPublisher,
            CmsRouteService cmsRouteService,
            CmsContentRepository cmsContentRepository,
            CmsContentRevisionRepository cmsContentRevisionRepository,
            ObjectProvider<CmsPreviewTokenWriter> objectProvider) {
        super(idGenerator, cmsPreviewTokenRepository);

        this.eventPublisher = eventPublisher;
        this.cmsRouteService = cmsRouteService;
        this.cmsContentRepository = cmsContentRepository;
        this.cmsContentRevisionRepository = cmsContentRevisionRepository;
        this.objectProvider = objectProvider;
    }

    @Override
    @Transactional
    public CmsPreviewToken.DTO add(CmsPreviewToken.DTO dto) {

        if (StringCheck.isEmpty(dto.getOid(), true)) {
            dto = dto.toBuilder().oid(newOid()).build();
        }

        CmsPreviewToken.DTO savedDTO = super.add(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsPreviewToken.Event(CmsPreviewToken.Event.ADD, savedDTO, dto));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsPreviewToken.DTO edit(CmsPreviewToken.DTO dto) {
        CmsPreviewToken.DTO preDTO = get(dto.getOid());

        CmsPreviewToken.DTO savedDTO = super.edit(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsPreviewToken.Event(CmsPreviewToken.Event.EDIT, savedDTO, preDTO));

        return savedDTO;
    }

    @Override
    @Transactional
    public CmsPreviewToken.DTO remove(CmsPreviewToken.DTO dto) {
        CmsPreviewToken.DTO beforeDTO = get(dto.getOid());

        if (beforeDTO == null) {
            return null;
        }

        CmsPreviewToken.DTO savedDTO = super.remove(dto);

        // 이벤트 발행
        eventPublisher.publish(new CmsPreviewToken.Event(CmsPreviewToken.Event.REMOVE, savedDTO, beforeDTO));

        return savedDTO;
    }

    /**
     * 경로 범위 미리보기 토큰을 발급한다.
     *
     * <p>발급 순서는 입력 검증 → 경로 검증 → 토큰 생성·저장 → 원문 반환이다. 토큰 원문은
     * 이 반환값에서만 노출되고 저장 행에는 해시만 남는다.</p>
     *
     * @param cntOid 대상 콘텐츠
     * @param cntLocale 미리보기 로케일
     * @param cntPath 미리보기 경로
     * @param expireTime 만료 시각 (epoch millis). null 이면 기본 TTL 적용
     * @return 발급 결과 (원문 포함)
     * @throws CmException 입력 오류·경로 미존재·콘텐츠 불일치
     */
    @Override
    public CmsPreviewToken.Issued issue(String cntOid, String cntLocale, String cntPath, Long expireTime) {

        CmsPreviewTokenGuard.validateCntOid(cntOid);

        String locale = CmsPreviewTokenGuard.normalizeLocale(cntLocale);
        String path = CmsPreviewTokenGuard.normalizePath(cntPath);
        long now = System.currentTimeMillis();
        long resolvedExpireTime = CmsPreviewTokenGuard.resolveExpireTime(expireTime, now);

        // 발급 시점에 경로가 실제로 그 콘텐츠를 가리켜야 한다. 검증 시점에만 비교하면
        // 공격자가 임의 경로로 토큰을 발급받아 다른 경로를 탈취할 수 있다.
        CmsRoute.DTO route = cmsRouteService.findOccupiedPath(locale, path);
        if (route == null) {
            throw new CmException(CmErrorCode.DATA_VALIDATE_ERROR, new String[] {"cntPath"});
        }
        if (!cntOid.equals(route.getCntOid())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"cntOid"});
        }

        for (int attempt = 0; attempt < MAX_ISSUE_ATTEMPTS; attempt++) {
            String token = CmsPreviewTokenHash.generateToken();
            String tokenHash = CmsPreviewTokenHash.hash(token);

            CmsPreviewToken.DTO dto = CmsPreviewToken.DTO
                    .builder()
                    .cntOid(cntOid)
                    .cntLocale(locale)
                    .cntPath(path)
                    .tokenHash(tokenHash)
                    .expireTime(resolvedExpireTime)
                    .itemStatus(STATUS_ENABLED)
                    .build();

            try {
                // 별도 트랜잭션으로 저장해 해시 유일 충돌 시 재시도가 가능하도록 한다.
                objectProvider.getObject().saveIssuedToken(dto);
            } catch (RuntimeException exception) {
                if (!isIntegrityViolation(exception)) {
                    throw exception;
                }
                if (attempt + 1 >= MAX_ISSUE_ATTEMPTS) {
                    throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"tokenHash"});
                }
                continue;
            }

            return CmsPreviewToken.Issued.builder()
                    .token(token)
                    .cntOid(cntOid)
                    .cntLocale(locale)
                    .cntPath(path)
                    .expireTime(resolvedExpireTime)
                    .build();
        }

        throw new CmException(CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"tokenHash"});
    }

    /**
     * 저장 실패가 해시 유일 제약 위반인지 판정한다.
     *
     * <p>Spring 트랜잭션 환경에서는 {@code DataIntegrityViolationException} 으로 변환되지만,
     * Spring 밖의 조립 환경에서는 Hibernate·JDBC 예외가 그대로 올라온다. 어느 경우든 같은
     * 제약 위반으로 취급해야 재시도 규칙이 동일하게 동작한다.</p>
     *
     * @param exception 저장 중 발생한 예외
     * @return 유일 제약 위반이면 true
     */
    private boolean isIntegrityViolation(Throwable exception) {
        Throwable current = exception;

        while (current != null) {
            String name = current.getClass().getName();
            if (name.endsWith("DataIntegrityViolationException")
                    || name.endsWith("ConstraintViolationException")
                    || name.endsWith("SQLIntegrityConstraintViolationException")) {
                return true;
            }
            current = current.getCause();
        }

        return false;
    }

    /**
     * 발급된 토큰 행을 저장한다.
     *
     * <p>해시 유일 제약 충돌이 발생해도 트랜잭션이 오염되지 않아 재시도할 수 있게
     * 별도 트랜잭션 경계를 갖는다.</p>
     *
     * @param dto 저장할 토큰 행
     * @return 저장된 토큰
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public CmsPreviewToken.DTO saveIssuedToken(CmsPreviewToken.DTO dto) {
        return add(dto);
    }

    /**
     * 미리보기 토큰을 검증한다.
     *
     * <p>만료·폐기·변조·범위 불일치는 모두 같은 {@code ACCESS_DENIED} 로 거부해 토큰
     * 상태를 탐지할 단서를 주지 않는다.</p>
     *
     * @param token 토큰 원문
     * @param cntLocale 요청 로케일
     * @param cntPath 요청 경로
     * @return 검증 결과 (토큰 해시 미포함)
     * @throws CmException 검증 실패
     */
    @Override
    @Transactional(readOnly = true)
    public CmsPreviewToken.Validated validate(String token, String cntLocale, String cntPath) {
        // 형식이 맞지 않으면 해시 계산 전에 걸러 조기 거부한다.
        CmsPreviewTokenGuard.validateTokenFormat(token);

        String tokenHash = CmsPreviewTokenHash.hash(token);

        SearchParam searchParam =
                SearchParam.builder().addColumn("tokenHash", tokenHash).build();
        CmsPreviewToken.DTO dto = getFirst(searchParam);
        if (dto == null) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"token"});
        }

        // 폐기(비활성화)된 토큰은 거부한다.
        if (!STATUS_ENABLED.equals(dto.getItemStatus())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"token"});
        }

        // 만료는 상태 전이가 아니라 시간 판정이다.
        if (dto.getExpireTime() == null || dto.getExpireTime() <= System.currentTimeMillis()) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"token"});
        }

        // 경로 scope 는 정확 일치만 허용한다. prefix 비교를 사용하지 않는다.
        CmsPreviewTokenGuard.validateScope(cntLocale, cntPath, dto.getCntLocale(), dto.getCntPath());

        // 토큰이 가리키는 경로가 여전히 같은 콘텐츠를 가리키는지 확인한다.
        CmsRoute.DTO route = cmsRouteService.findOccupiedPath(dto.getCntLocale(), dto.getCntPath());
        if (route == null || !dto.getCntOid().equals(route.getCntOid())) {
            throw new CmException(CmErrorCode.ACCESS_DENIED, new String[] {"token"});
        }

        // SCENE 콘텐츠는 미리보기에서도 실행용 완전 검증을 통과해야 한다(§22.2, 완료 기준 2).
        assertScenePreviewRunnable(dto.getCntOid());

        return CmsPreviewToken.Validated.builder()
                .cntOid(dto.getCntOid())
                .cntLocale(dto.getCntLocale())
                .cntPath(dto.getCntPath())
                .expireTime(dto.getExpireTime())
                .build();
    }

    /**
     * SCENE 콘텐츠의 미리보기 본문을 실행용 검증으로 통과시킨다.
     *
     * <p>미리보기는 게시 전 콘텐츠를 보여주는 경로이므로 작업중 리비전 본문이 검증 대상이다.
     * 실행 불가 정의(필수 속성 누락·참조 계약 위반·허용되지 않은 조합)는 미리보기에서
     * 거부한다. SCENE 이 아니거나 검증할 본문이 없으면 그대로 통과시켜 기존 동작을
     * 유지한다. 콘텐츠·리비전 조회는 테넌트 스키마 안에서 일어나므로 별도의 회사 비교를
     * 하지 않는다.</p>
     *
     * @param cntOid 미리보기 대상 콘텐츠 OID
     */
    private void assertScenePreviewRunnable(String cntOid) {
        CmsContent.DTO content = cmsContentRepository.get(cntOid);

        if (content == null || !CmsConst.ContentType.SCENE.equals(content.getCntType())) {
            return;
        }

        String draftRevOid = content.getDraftRevOid();
        if (StringCheck.isEmpty(draftRevOid, true)) {
            return;
        }

        CmsContentRevision.DTO revision = cmsContentRevisionRepository.get(draftRevOid);
        if (revision == null || StringCheck.isEmpty(revision.getCntBody(), true)) {
            return;
        }

        CmsSceneValidator.validateRuntime(revision.getCntBody());
    }

    /**
     * 미리보기 토큰을 폐기한다.
     *
     * <p>물리 삭제하지 않고 {@code item_status='DISABLED'} 로 전환해 감사 이력을 보존한다.</p>
     *
     * @param oid 토큰 식별자
     * @param userOid 폐기 처리자
     * @return 폐기된 토큰
     * @throws CmException 미존재·소유권 오류
     */
    @Override
    @Transactional
    public CmsPreviewToken.DTO revoke(String oid, String userOid) {

        if (StringCheck.isEmpty(oid, true)) {
            throw new CmException(CmErrorCode.REQUIRED_ERROR, new String[] {"oid"});
        }

        CmsPreviewToken.DTO dto = get(oid);
        if (dto == null) {
            throw new CmException(CmErrorCode.DATA_NOT_FOUND, new String[] {"oid"});
        }

        // 이미 폐기된 토큰은 멱등하게 그대로 돌려준다.
        if (!STATUS_ENABLED.equals(dto.getItemStatus())) {
            return dto;
        }

        CmsPreviewToken.DTO revoked = dto.toBuilder()
                .itemStatus(STATUS_DISABLED)
                .deleteUser(userOid)
                .deleteTime(System.currentTimeMillis())
                .updateUser(userOid)
                .build();

        return edit(revoked);
    }

    /**
     * 아직 만료되지 않은 활성 토큰 목록을 조회한다.
     *
     * <p>만료는 시간 판정이므로 활성 목록은 {@code expire_time > now} 인 행만 포함한다.</p>
     *
     * @return 활성 토큰 목록 (만료 시각 오름차순)
     */
    @Override
    @Transactional(readOnly = true)
    public List<CmsPreviewToken.DTO> listActive() {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("itemStatus", STATUS_ENABLED)
                .addColumn("expireTime", System.currentTimeMillis(), OpType.GT)
                .addSort("expireTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }

    /**
     * 만료된 토큰 목록을 조회한다.
     *
     * @return 만료된 토큰 목록 (만료 시각 오름차순)
     */
    @Override
    @Transactional(readOnly = true)
    public List<CmsPreviewToken.DTO> listExpired() {
        SearchParam searchParam = SearchParam.builder()
                .addColumn("expireTime", System.currentTimeMillis(), OpType.LE)
                .addSort("expireTime", SortOrderType.ASC)
                .addSort("oid", SortOrderType.ASC)
                .build();
        return list(searchParam);
    }
}
