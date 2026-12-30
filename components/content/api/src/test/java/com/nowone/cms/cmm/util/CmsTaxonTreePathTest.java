package com.nowone.cms.cmm.util;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cms.cmm.constant.CmsConst;
import org.junit.jupiter.api.Test;

/** 분류 저장 경로의 형식·깊이·자손 판정 규칙을 검증한다. */
class CmsTaxonTreePathTest {

    @Test
    void 루트와_자식_경로를_만든다() {
        assertEquals("/t1", CmsTaxonTreePath.buildRootPath("t1"));
        assertEquals("/t1/t2", CmsTaxonTreePath.buildFullPath("/t1", "t2"));
        assertEquals("/t1/t2", CmsTaxonTreePath.buildFullPath("/t1/", "t2"));
        assertEquals("/t2", CmsTaxonTreePath.buildFullPath(null, "t2"));
        assertNull(CmsTaxonTreePath.buildRootPath(" "));
        assertNull(CmsTaxonTreePath.buildFullPath("/t1", null));
    }

    @Test
    void 경로에서_깊이를_계산한다() {
        assertEquals(0, CmsTaxonTreePath.resolveDepth("/t1"));
        assertEquals(1, CmsTaxonTreePath.resolveDepth("/t1/t2"));
        assertEquals(2, CmsTaxonTreePath.resolveDepth("/t1/t2/t3"));
        assertEquals(0, CmsTaxonTreePath.resolveDepth(null));
    }

    @Test
    void 자손_여부를_경계와_함께_판정한다() {
        assertTrue(CmsTaxonTreePath.isDescendantPath("/t1/t2", "/t1"));
        assertFalse(CmsTaxonTreePath.isDescendantPath("/t1", "/t1"));
        // 유사 prefix 는 자손이 아니다.
        assertFalse(CmsTaxonTreePath.isDescendantPath("/t1x", "/t1"));
        assertFalse(CmsTaxonTreePath.isDescendantPath(null, "/t1"));
    }

    @Test
    void 자기_참조를_판정한다() {
        assertTrue(CmsTaxonTreePath.isSelfReference("t1", "t1"));
        assertFalse(CmsTaxonTreePath.isSelfReference("t1", "t2"));
        assertFalse(CmsTaxonTreePath.isSelfReference("t1", null));
    }

    @Test
    void 최대_깊이_초과를_판정한다() {
        // 깊이는 세그먼트 수에서 1 을 뺀 값이라 17세그먼트까지는 허용된다.
        String deepest = "/t1/t2/t3/t4/t5/t6/t7/t8/t9/t10/t11/t12/t13/t14/t15/t16/t17";
        assertFalse(CmsTaxonTreePath.isTooDeep(deepest));
        String tooDeep = deepest + "/t18";
        assertTrue(CmsTaxonTreePath.isTooDeep(tooDeep));
        assertFalse(CmsTaxonTreePath.isTooDeep("/t1/t2/t3"));
    }

    @Test
    void 경로_형식을_검증한다() {
        assertTrue(CmsTaxonTreePath.isValidFullPath("/t1/t2"));
        assertFalse(CmsTaxonTreePath.isValidFullPath(null));
        assertFalse(CmsTaxonTreePath.isValidFullPath("t1"));
        assertFalse(CmsTaxonTreePath.isValidFullPath("/t1/"));
        assertFalse(CmsTaxonTreePath.isValidFullPath("/t1//t2"));
    }

    @Test
    void DBML_길이를_넘는_경로는_유효하지_않다() {
        String longPath = "/" + "x".repeat(CmsConst.Taxon.MAX_FULL_PATH_LENGTH);
        assertFalse(CmsTaxonTreePath.isValidFullPath(longPath));
    }
}
