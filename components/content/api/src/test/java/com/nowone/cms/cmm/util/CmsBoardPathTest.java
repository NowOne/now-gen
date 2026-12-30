package com.nowone.cms.cmm.util;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

/** 기존 경로 SSOT의 정상·누락 입력 및 경계 규칙을 고정한다. */
class CmsBoardPathTest {
    @Test
    void 루트와_자식의_경로_깊이_루트OID를_계산한다() {
        // 루트 깊이는 0이고 자식마다 1 증가한다.
        assertEquals("/b-root", CmsBoardPath.buildRootPath(" b-root "));
        assertEquals("/b-root/child", CmsBoardPath.buildFullPath("/b-root/", "child"));
        assertEquals("/child", CmsBoardPath.buildFullPath(null, "child"));
        assertEquals(0, CmsBoardPath.resolveDepth("/b-root"));
        assertEquals(2, CmsBoardPath.resolveDepth("/b-root/child/leaf"));
        assertEquals("b-root", CmsBoardPath.getRootOid("/b-root/child"));
        assertEquals("b-root", CmsBoardPath.getRootOid("/b-root"));
        assertNull(CmsBoardPath.buildRootPath(null));
        assertNull(CmsBoardPath.buildFullPath("/root", " "));
        assertNull(CmsBoardPath.getRootOid(null));
        assertEquals(0, CmsBoardPath.resolveDepth(null));
    }

    @Test
    void 자손은_구분자_경계까지_비교하고_자기참조는_OID로_판정한다() {
        assertTrue(CmsBoardPath.isDescendantPath("/b-root/child", "/b-root"));
        assertFalse(CmsBoardPath.isDescendantPath("/b-root2/child", "/b-root"));
        assertFalse(CmsBoardPath.isDescendantPath("/b-root", "/b-root"));
        assertFalse(CmsBoardPath.isDescendantPath(null, "/b-root"));
        assertTrue(CmsBoardPath.isSelfReference("root", " root "));
        assertFalse(CmsBoardPath.isSelfReference("root", "child"));
        assertFalse(CmsBoardPath.isSelfReference(null, null));
    }

    @Test
    void 깊이8과_길이500은_허용하고_초과와_잘못된_형식은_거부한다() {
        assertFalse(CmsBoardPath.isTooDeep("/r" + "/c".repeat(8)));
        assertTrue(CmsBoardPath.isTooDeep("/r" + "/c".repeat(9)));
        assertTrue(CmsBoardPath.isValidFullPath("/" + "a".repeat(499)));
        for (String path : new String[] {"", "/", "root", "/r/", "/r//c", "/" + "a".repeat(500)}) {
            assertFalse(CmsBoardPath.isValidFullPath(path), path);
        }
        assertFalse(CmsBoardPath.isValidFullPath(null));
    }

    @Test
    void trimsRepeatedSeparatorsButKeepsIndependentDepthLimits() {
        String path = "/id".repeat(10);
        assertTrue(CmsBoardPath.isTooDeep(path));
        assertFalse(CmsTaxonTreePath.isTooDeep(path));
        assertEquals("/root/leaf", CmsBoardPath.buildFullPath("/root" + "/".repeat(4096), "leaf"));
        assertEquals("/leaf", CmsTaxonTreePath.buildFullPath("///", "leaf"));
        assertEquals(2, CmsBoardPath.resolveDepth(" a/b/c "));
        assertEquals(2, CmsTaxonTreePath.resolveDepth(" /a/b/c "));
        assertFalse(CmsBoardPath.isValidFullPath("/a//b"));
        assertFalse(CmsTaxonTreePath.isValidFullPath("/a//b"));
    }
}
