package com.nowone.cms.cmm.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * {@link CmsPreviewToken} DTO 의 원문·해시 노출 경계를 고정한다.
 *
 * <p>원문 토큰은 발급 응답({@link CmsPreviewToken.Issued})에서만 노출되고, 저장·조회 DTO 와
 * 검증 결과({@link CmsPreviewToken.Validated})에는 해시도 원문도 없어야 한다(§5.10.2·§5.10.7).</p>
 */
class CmsPreviewTokenDtoTest {

    /** 발급 결과에는 원문이 있고 해시는 없다. */
    @Test
    void 발급결과는_원문만_노출한다() {
        List<String> fields = fieldNames(CmsPreviewToken.Issued.class);

        assertTrue(fields.contains("token"));
        assertFalse(fields.contains("tokenHash"));
        assertFalse(fields.contains("hash"));
    }

    /** 검증 결과에는 원문과 해시가 모두 없다. */
    @Test
    void 검증결과는_원문과_해시를_노출하지_않는다() {
        List<String> fields = fieldNames(CmsPreviewToken.Validated.class);

        assertFalse(fields.contains("token"));
        assertFalse(fields.contains("tokenHash"));
        assertTrue(fields.contains("cntOid"));
        assertTrue(fields.contains("cntLocale"));
        assertTrue(fields.contains("cntPath"));
        assertTrue(fields.contains("expireTime"));
    }

    /** 저장용 DTO 에는 원문 필드가 없다. */
    @Test
    void 저장DTO는_원문필드가_없다() {
        List<String> fields = fieldNames(CmsPreviewToken.DTO.class);

        assertFalse(fields.contains("token"));
        assertTrue(fields.contains("tokenHash"));
    }

    /** 필드 이름 목록을 구한다. */
    private List<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields()).map(Field::getName).toList();
    }

    /** 필드 개수 sanity 체크로 누락을 감지한다. */
    @Test
    void 발급결과_필드_구성() {
        assertEquals(5, instanceFieldNames(CmsPreviewToken.Issued.class).size());
        assertEquals(4, instanceFieldNames(CmsPreviewToken.Validated.class).size());
    }

    /** 인스턴스 필드 이름 목록을 구한다. */
    private List<String> instanceFieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .filter(field -> !java.lang.reflect.Modifier.isStatic(field.getModifiers()))
                .map(Field::getName)
                .toList();
    }
}
