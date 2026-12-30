/*
 * Copyright 2026 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 */

package com.nowone.cms.cmm.util;

import com.nowone.cms.cmm.constant.CmsConst;

/**
 * CMS 분류(Taxon) 트리 경로 유틸.
 *
 * <p>{@code now_cms_taxon.full_path} 에 루트→자신 순서의 분류 OID를 {@code /} 로 연결해
 * 저장한다. 루트 분류의 경로는 자기 자신의 OID이며, 전체 경로는 {@code /} 로 시작하고
 * {@code /} 로 끝나지 않는다.</p>
 *
 * <p>예: 루트 {@code t1} → 자식 {@code t2} → 손자 {@code t3} 이면
 * {@code t3.full_path = "/t1/t2/t3"}. {@code node_depth} 는 경로 세그먼트 수에서 1 을 뺀
 * 값이라 루트는 0, 자식은 1, 손자는 2 가 된다.</p>
 *
 * <p>경로는 OID 기반이므로 slug 를 변경해도 트리 구조는 영향을 받지 않는다.
 * 게시판 트리(§BoardTree)와 동일한 저장 규칙을 쓰며 최대 깊이는 16 이다.</p>
 */
public final class CmsTaxonTreePath {
    private static final CmsTreePath PATH =
            new CmsTreePath(CmsConst.Taxon.PATH_SEPARATOR, CmsConst.Taxon.MAX_FULL_PATH_LENGTH);

    private CmsTaxonTreePath() {
        throw new AssertionError("No CmsTaxonTreePath instances");
    }

    /**
     * 루트 분류의 경로를 만든다.
     *
     * @param oid 분류 OID
     * @return {@code "/" + oid} 형태의 경로. oid 가 null 이면 null.
     */
    public static String buildRootPath(String oid) {
        return PATH.root(oid);
    }

    /**
     * 자식 분류의 경로를 만든다.
     *
     * @param parentFullPath 부모 분류의 경로
     * @param oid 분류 OID
     * @return 부모 경로 뒤에 oid 를 붙인 경로. oid 가 비어 있으면 null.
     */
    public static String buildFullPath(String parentFullPath, String oid) {
        return PATH.child(parentFullPath, oid);
    }

    /**
     * 경로로부터 트리 깊이를 계산한다.
     *
     * @param fullPath 트리 경로
     * @return 세그먼트 수에서 1 을 뺀 깊이. 경로가 비어 있으면 0.
     */
    public static long resolveDepth(String fullPath) {
        return PATH.depth(fullPath);
    }

    /**
     * 자손 여부를 경로 prefix 로 판정한다.
     *
     * <p>{@code candidateFullPath} 가 {@code ancestorFullPath} 로 시작하면 candidate 는
     * ancestor 의 자손이다. 경로 끝의 구분자가 없는 경우({@code /a/b} vs {@code /a/bc})
     * 잘못된 판정을 막기 위해 구분자까지 함께 비교한다.</p>
     *
     * @param candidateFullPath 판정 대상 경로
     * @param ancestorFullPath 조상 경로
     * @return candidate 가 ancestor 의 자손이면 true
     */
    public static boolean isDescendantPath(String candidateFullPath, String ancestorFullPath) {
        return PATH.descendant(candidateFullPath, ancestorFullPath);
    }

    /**
     * 자기 참조 여부를 판정한다.
     *
     * @param oid 분류 OID
     * @param parentOid 부모 분류 OID
     * @return 부모가 자기 자신이면 true
     */
    public static boolean isSelfReference(String oid, String parentOid) {
        return PATH.self(oid, parentOid);
    }

    /**
     * 경로가 최대 깊이를 초과하는지 판정한다.
     *
     * @param fullPath 트리 경로
     * @return 깊이가 {@link CmsConst.Taxon#MAX_TREE_DEPTH} 를 초과하면 true
     */
    public static boolean isTooDeep(String fullPath) {
        return resolveDepth(fullPath) > CmsConst.Taxon.MAX_TREE_DEPTH;
    }

    /**
     * 경로가 컬럼 정의와 형식 규칙을 만족하는지 판정한다.
     *
     * <p>{@code /} 로 시작하고 {@code /} 로 끝나지 않으며, 빈 세그먼트가 없어야 하고
     * DBML {@code full_path VARCHAR(500)} 길이를 넘지 않아야 한다.</p>
     *
     * @param fullPath 트리 경로
     * @return 유효한 경로이면 true
     */
    public static boolean isValidFullPath(String fullPath) {
        return PATH.valid(fullPath);
    }
}
