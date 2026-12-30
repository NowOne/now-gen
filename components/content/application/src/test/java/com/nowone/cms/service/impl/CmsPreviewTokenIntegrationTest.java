package com.nowone.cms.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.nowone.cm.exception.CmErrorCode;
import com.nowone.cm.exception.CmException;
import com.nowone.cms.cmm.dto.CmsPreviewToken;
import com.nowone.cms.cmm.util.CmsPreviewTokenHash;
import com.nowone.cms.persistence.jpa.entity.CmsContentEntity;
import com.nowone.cms.persistence.jpa.entity.CmsContentRevisionEntity;
import com.nowone.cms.persistence.jpa.entity.CmsPreviewTokenEntity;
import com.nowone.cms.persistence.jpa.entity.CmsRouteEntity;
import com.nowone.cms.service.CmsPreviewTokenService;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 실제 H2·JPA 어댑터로 미리보기 토큰의 발급·검증·폐기 규칙을 검증한다.
 *
 * <p>Issue #105 수락 조건 4종(해시 저장·원문 미저장 / 만료·폐기·변조 거부 / 경로 scope 정확
 * 일치 / 동시 발급·검증)을 실제 DB 에서 확인한다.</p>
 */
class CmsPreviewTokenIntegrationTest {

    private static final String COMP_OID = "company";
    private static final String CNT_OID = "cnt-1";
    private static final String LOCALE = "ko-kr";
    private static final String PATH = "/news/private";

    private PreviewTokenTestSupport support;
    private CmsPreviewTokenService service;

    /** 매 테스트마다 독립 스키마와 선언적 트랜잭션 프록시를 구성한다. */
    @BeforeEach
    void 준비한다() {
        support = new PreviewTokenTestSupport();
        service = support.service();
        seed();
    }

    /** 생성한 스키마와 연결 자원을 정리한다. */
    @AfterEach
    void 정리한다() {
        support.close();
    }

    /** 발급된 토큰은 DB 에 해시로만 남고 원문은 남지 않는다. */
    @Test
    void 발급은_해시만_저장한다() {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        CmsPreviewTokenEntity saved =
                support.inTransaction(entityManager -> entityManager.find(CmsPreviewTokenEntity.class, support.oid()));

        assertNotNull(saved);
        assertEquals(CmsPreviewTokenHash.hash(issued.getToken()), saved.getTokenHash());
        assertFalse(saved.getTokenHash().contains(issued.getToken()));
        assertEquals(CNT_OID, saved.getCntOid());
        assertEquals(LOCALE, saved.getCntLocale());
        assertEquals(PATH, saved.getCntPath());
        assertEquals("ENABLED", saved.getItemStatus());
        assertTrue(saved.getExpireTime() > System.currentTimeMillis());
    }

    /** 원문 토큰은 DB 어디에도 문자열로 남지 않는다. */
    @Test
    void 원문토큰은_DB에_남지_않는다() {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        List<String> columns = support.inTransaction(entityManager -> entityManager
                .createQuery("select p.tokenHash from CmsPreviewTokenEntity p", String.class)
                .getResultList());

        assertEquals(1, columns.size());
        assertFalse(columns.get(0).contains(issued.getToken()));
    }

    /** 유효한 토큰은 scope 가 일치하면 검증된다. */
    @Test
    void 유효한_토큰은_검증된다() {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        CmsPreviewToken.Validated validated = service.validate(issued.getToken(), LOCALE, PATH);

        assertEquals(CNT_OID, validated.getCntOid());
        assertEquals(LOCALE, validated.getCntLocale());
        assertEquals(PATH, validated.getCntPath());
        assertNotNull(validated.getExpireTime());
    }

    /** 만료·폐기·변조는 모두 같은 오류로 거부된다. */
    @Test
    void 만료_폐기_변조는_같은_오류로_거부된다() {
        // 만료된 토큰은 발급 규칙(과거 시각 거부)을 우회해 직접 저장해 만든다.
        String expiredToken = CmsPreviewTokenHash.generateToken();
        support.insertToken(expiredToken, System.currentTimeMillis() - 1000L, "ENABLED");
        CmsPreviewToken.Issued alive = service.issue(CNT_OID, LOCALE, PATH, null);

        String expiredError = error(() -> service.validate(expiredToken, LOCALE, PATH));
        String tamperedError = error(() -> service.validate(alive.getToken() + "X", LOCALE, PATH));

        // 폐기는 정상 처리되고, 폐기된 토큰의 검증만 같은 오류로 거부된다.
        service.revoke(support.oidOf(CmsPreviewTokenHash.hash(alive.getToken())), "user-1");
        String revokedError = error(() -> service.validate(alive.getToken(), LOCALE, PATH));

        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), expiredError);
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), tamperedError);
        assertEquals(CmErrorCode.ACCESS_DENIED.getErrorId(), revokedError);
    }

    /** 폐기된 토큰은 검증에서 거부된다. */
    @Test
    void 폐기된_토큰은_검증에서_거부된다() {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);
        String oid = support.oidOf(CmsPreviewTokenHash.hash(issued.getToken()));

        CmsPreviewToken.DTO revoked = service.revoke(oid, "user-1");

        assertEquals("DISABLED", revoked.getItemStatus());
        assertEquals("user-1", revoked.getDeleteUser());
        assertNotNull(revoked.getDeleteTime());
        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(), error(() -> service.validate(issued.getToken(), LOCALE, PATH)));
    }

    /** 경로 scope 는 정확 일치만 허용한다. prefix 우회는 막는다. */
    @Test
    void 경로_scope는_정확일치만_허용한다() {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(),
                error(() -> service.validate(issued.getToken(), LOCALE, "/news/private/deeper")));
        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(),
                error(() -> service.validate(issued.getToken(), LOCALE, "/news")));
        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(), error(() -> service.validate(issued.getToken(), "en", PATH)));
    }

    /** 발급 시점에 경로 검증이 수행된다. */
    @Test
    void 발급시_경로를_검증한다() {
        assertEquals(
                CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(),
                error(() -> service.issue(CNT_OID, LOCALE, "/missing", null)));
        assertEquals(
                CmErrorCode.ACCESS_DENIED.getErrorId(), error(() -> service.issue("cnt-other", LOCALE, PATH, null)));
    }

    /** 같은 해시는 DB UNIQUE 로 차단된다. */
    @Test
    void 같은_해시는_DB에서_차단된다() {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);
        String hash = CmsPreviewTokenHash.hash(issued.getToken());

        assertThrows(
                RuntimeException.class,
                () -> support.inTransaction(entityManager -> {
                    CmsPreviewTokenEntity duplicate = new CmsPreviewTokenEntity();
                    duplicate.setOid("token-dup");
                    duplicate.setCntOid(CNT_OID);
                    duplicate.setCntLocale(LOCALE);
                    duplicate.setCntPath(PATH);
                    duplicate.setTokenHash(hash);
                    duplicate.setExpireTime(System.currentTimeMillis() + 1000L);
                    duplicate.setItemStatus("ENABLED");
                    entityManager.persist(duplicate);
                    return null;
                }));
    }

    /** 동시 검증은 모두 일관된 결과를 낸다. */
    @Test
    void 동시_검증은_일관된_결과를_낸다() throws Exception {
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        int threads = 4;
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        List<java.util.concurrent.Future<String>> futures = new java.util.ArrayList<>();

        for (int i = 0; i < threads; i++) {
            futures.add(executor.submit(() -> {
                start.await();
                try {
                    return service.validate(issued.getToken(), LOCALE, PATH).getCntOid();
                } catch (CmException exception) {
                    return exception.getErrorId();
                }
            }));
        }
        start.countDown();

        for (java.util.concurrent.Future<String> future : futures) {
            assertEquals(CNT_OID, future.get(10, TimeUnit.SECONDS));
        }
        executor.shutdownNow();
    }

    /** 활성·만료 목록은 회사와 만료 시각으로 구분된다. */
    @Test
    void 활성과_만료_목록을_구분한다() {
        support.insertToken(CmsPreviewTokenHash.generateToken(), System.currentTimeMillis() - 1000L, "ENABLED");
        service.issue(CNT_OID, LOCALE, PATH, null);

        assertEquals(1, service.listActive().size());
        assertEquals(1, service.listExpired().size());
    }

    /** 경로와 콘텐츠 시드 데이터를 만든다. */
    private void seed() {
        support.transaction(entityManager -> {
            CmsRouteEntity route = new CmsRouteEntity();
            route.setOid("route-1");
            route.setCntOid(CNT_OID);
            route.setCntLocale(LOCALE);
            route.setCntPath(PATH);
            route.setPrimaryYn("Y");
            route.setItemStatus("ENABLED");
            entityManager.persist(route);
            return null;
        });
    }

    // SCENE 미리보기 실행용 재검증·테넌트 격리(스키마 분리) =========================

    /** 실행 가능한 최소 정상 Scene JSON. */
    private static final String RUNNABLE_SCENE = """
            {
              "schemaVersion": "1.0", "id": "virtual-shop", "name": "가상 쇼핑몰",
              "scene": {
                "world": {"width": 30, "height": 20},
                "viewport": {"width": 1920, "height": 1080},
                "projection": {"type": "isometric"}
              },
              "assets": [{"id": "bg", "type": "image", "url": "/assets/bg.webp"}],
              "objects": [{"id": "background", "visual": {"type": "image", "asset": "bg"}}]
            }
            """;

    /** 불완전 초안 Scene JSON. 실행용 검증 기준으로는 실행 불가이다. */
    private static final String INCOMPLETE_SCENE = """
            {"schemaVersion": "1.0", "id": "draft", "objects": [{"id": "only-object"}]}
            """;

    /** SCENE 콘텐츠의 미리보기는 실행용 검증을 통과한 정의만 허용한다. */
    @Test
    void SCENE_미리보기는_실행가능한_정의만_허용한다() {
        SCENE_시드를_놓는다(RUNNABLE_SCENE);
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        CmsPreviewToken.Validated validated = service.validate(issued.getToken(), LOCALE, PATH);
        assertEquals(CNT_OID, validated.getCntOid());

        // 작업중 리비전 본문이 실행 불가 정의로 바뀌면 미리보기에서 거부된다.
        support.transaction(entityManager -> {
            CmsContentRevisionEntity revision = entityManager.find(CmsContentRevisionEntity.class, "rev-1");
            revision.setCntBody(INCOMPLETE_SCENE);
            entityManager.merge(revision);
            return null;
        });

        assertEquals(
                CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(),
                error(() -> service.validate(issued.getToken(), LOCALE, PATH)));
    }

    /** SCENE 미리보기는 작업중 리비전 본문을 기준으로 재검증한다. */
    @Test
    void SCENE_미리보기는_작업중_리비전_본문을_검증한다() {
        SCENE_시드를_놓는다(INCOMPLETE_SCENE);

        // 초안 저장은 작성용 검증만 통과하므로 본문이 그대로 남아 있을 수 있다.
        CmsPreviewToken.Issued issued = service.issue(CNT_OID, LOCALE, PATH, null);

        assertEquals(
                CmErrorCode.DATA_VALIDATE_ERROR.getErrorId(),
                error(() -> service.validate(issued.getToken(), LOCALE, PATH)));
    }

    /** 다른 스키마(테넌트)에서 발급된 토큰은 이 스키마에서 거부된다. */
    @Test
    void 다른_스키마에서_발급된_토큰은_거부된다() throws Exception {
        // 테넌트는 스키마로 구분된다. 별도 스키마(=타테넌트)에서 발급해 본다.
        try (PreviewTokenTestSupport otherTenantSupport = new PreviewTokenTestSupport()) {
            CmsPreviewTokenService otherTenantService = otherTenantSupport.service();
            otherTenantSupport.transaction(entityManager -> {
                CmsRouteEntity route = new CmsRouteEntity();
                route.setOid("route-1");
                route.setCntOid(CNT_OID);
                route.setCntLocale(LOCALE);
                route.setCntPath(PATH);
                route.setPrimaryYn("Y");
                route.setItemStatus("ENABLED");
                entityManager.persist(route);
                return null;
            });

            CmsPreviewToken.Issued otherTenantIssued = otherTenantService.issue(CNT_OID, LOCALE, PATH, null);

            // 이 스키마에는 같은 해시 행이 없으므로 같은 오류로 거부된다.
            assertEquals(
                    CmErrorCode.ACCESS_DENIED.getErrorId(),
                    error(() -> service.validate(otherTenantIssued.getToken(), LOCALE, PATH)));
        }
    }

    /**
     * SCENE 콘텐츠와 작업중 리비전을 시드한다.
     *
     * @param sceneBody 작업중 리비전 본문(Scene JSON)
     */
    private void SCENE_시드를_놓는다(String sceneBody) {
        support.transaction(entityManager -> {
            CmsContentEntity content = new CmsContentEntity();
            content.setOid(CNT_OID);
            content.setCntType("SCENE");
            content.setCntStatus("DRAFT");
            content.setCntTitle("씬 제목");
            content.setOwnerUserOid("owner");
            content.setDraftRevOid("rev-1");
            content.setItemStatus("ENABLED");
            entityManager.persist(content);

            CmsContentRevisionEntity revision = new CmsContentRevisionEntity();
            revision.setOid("rev-1");
            revision.setCntOid(CNT_OID);
            revision.setVersionNo(1);
            revision.setCntTitle("씬 제목");
            revision.setBodyFormat("JSON");
            revision.setCntBody(sceneBody);
            revision.setItemStatus("ENABLED");
            entityManager.persist(revision);
            return null;
        });
    }

    /** 오류 코드를 검증해 다른 원인의 실패를 통과시키지 않는다. */
    private String error(Runnable work) {
        CmException exception = assertThrows(CmException.class, work::run);
        return exception.getErrorId();
    }
}
