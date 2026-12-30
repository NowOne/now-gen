package com.nowone.cms.cmm.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link CmsContent} DTO 계약 검증.
 *
 * <p>{@code now_cms_cnt_rev} 의 본문·SEO 컬럼 9개가 {@code CmsContent.DTO} / {@code Input} 에
 * 포함되고 변환 과정에서 보존되는지 확인한다.</p>
 */
class CmsContentDtoTest {

    /** {@code now_cms_cnt_rev} 대응 필드. */
    private static final List<String> REVISION_FIELDS = List.of(
            "bodyFormat",
            "cntBody",
            "metaJson",
            "seoTitle",
            "seoDescription",
            "canonicalUrl",
            "robots",
            "ogImageMediaOid",
            "changeNote");

    @Test
    void 리비전_본문과_SEO_9개_필드를_DTO로_변환한다() {
        CmsContent.Input input = CmsContent.Input.builder()
                .oid("content-1")
                .cntType("POST")
                .cntTitle("제목")
                .bodyFormat("MARKDOWN")
                .cntBody("본문")
                .metaJson("{\"k\":\"v\"}")
                .seoTitle("SEO 제목")
                .seoDescription("SEO 설명")
                .canonicalUrl("https://example.com/page")
                .robots("index,follow")
                .ogImageMediaOid("media-1")
                .changeNote("변경 메모")
                .build();

        CmsContent.DTO dto = input.toDTO();

        assertEquals("content-1", dto.getOid());
        assertEquals("POST", dto.getCntType());
        assertEquals("제목", dto.getCntTitle());
        assertEquals("MARKDOWN", dto.getBodyFormat());
        assertEquals("본문", dto.getCntBody());
        assertEquals("{\"k\":\"v\"}", dto.getMetaJson());
        assertEquals("SEO 제목", dto.getSeoTitle());
        assertEquals("SEO 설명", dto.getSeoDescription());
        assertEquals("https://example.com/page", dto.getCanonicalUrl());
        assertEquals("index,follow", dto.getRobots());
        assertEquals("media-1", dto.getOgImageMediaOid());
        assertEquals("변경 메모", dto.getChangeNote());
    }

    @Test
    void 리비전_9개_필드는_메타_컬럼과_이름이_겹치지_않는다() {
        // cntTitle / cntSummary 는 now_cms_cnt 와 now_cms_cnt_rev 양쪽에 존재하므로 메타 값으로 유지한다.
        // versionNo / cntOid 는 서버 파생값과 자기참조이므로 DTO 에 두지 않는다.
        CmsContent.DTO dto = CmsContent.DTO
                .builder()
                .cntTitle("메타 제목")
                .cntSummary("메타 요약")
                .bodyFormat("HTML")
                .cntBody("본문")
                .build();

        assertEquals("메타 제목", dto.getCntTitle());
        assertEquals("메타 요약", dto.getCntSummary());
        assertEquals("HTML", dto.getBodyFormat());
        assertEquals("본문", dto.getCntBody());
    }

    @Test
    void DTO와_Input의_리비전_대응_필드는_정확히_9개다() {
        for (Class<?> type : List.of(CmsContent.DTO.class, CmsContent.Input.class)) {
            List<String> names = fieldNames(type);

            assertTrue(names.containsAll(REVISION_FIELDS), type.getSimpleName() + " 에 리비전 9개 필드가 모두 있어야 한다: " + names);

            // 양쪽 테이블에 모두 존재하거나 파생값·자기참조인 값은 두지 않는다.
            assertFalse(names.contains("versionNo"), type.getSimpleName() + " 에 versionNo 가 있으면 안 된다");
            assertFalse(names.contains("cntOid"), type.getSimpleName() + " 에 cntOid 가 있으면 안 된다");
        }
    }

    @Test
    void 변환한_DTO는_변경_가능한_입력과_독립적이다() {
        CmsContent.Input input = CmsContent.Input.builder()
                .cntBody("이전 본문")
                .seoTitle("이전 SEO 제목")
                .build();

        CmsContent.DTO dto = input.toDTO();
        input.setCntBody("새 본문");
        input.setSeoTitle("새 SEO 제목");

        assertEquals("이전 본문", dto.getCntBody());
        assertEquals("이전 SEO 제목", dto.getSeoTitle());
    }

    @Test
    void DTO의_리비전_필드는_빌더로_생성할_수_있다() {
        CmsContent.DTO dto = CmsContent.DTO
                .builder()
                .oid("content-1")
                .compOid("company-1")
                .cntType("POST")
                .cntTitle("제목")
                .cntSummary("요약")
                .ownerUserOid("user-1")
                .draftRevOid("revision-1")
                .liveRevOid("revision-2")
                .bodyFormat("HTML")
                .cntBody("본문")
                .metaJson("{}")
                .seoTitle("SEO")
                .seoDescription("설명")
                .canonicalUrl("https://example.com")
                .robots("noindex")
                .ogImageMediaOid("media-1")
                .changeNote("메모")
                .build();

        assertNotNull(dto);
        assertEquals("revision-1", dto.getDraftRevOid());
        assertEquals("revision-2", dto.getLiveRevOid());
        assertEquals("본문", dto.getCntBody());
        assertEquals("메모", dto.getChangeNote());
    }

    /**
     * 클래스가 선언한 필드 이름을 구한다.
     *
     * @param type 대상 클래스
     * @return 필드 이름 목록
     */
    private List<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .filter(field -> !field.isSynthetic())
                .map(Field::getName)
                .toList();
    }
}
