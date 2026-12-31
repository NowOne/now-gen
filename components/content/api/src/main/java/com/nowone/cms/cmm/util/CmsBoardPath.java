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
 * CMS 게시판 트리 경로 유틸.
 *
 * <p>게시판 트리는 {@code now_cms_board.full_path}에 루트→자신 순서의 게시판 OID를
 * {@code /}로 연결해 저장한다. 루트 게시판의 경로는 자기 자신의 OID이며, 전체 경로는
 * {@code /}로 시작하고 {@code /}로 끝나지 않는다.</p>
 *
 * <p>예: 루트 {@code b1} → 자식 {@code b2} → 손자 {@code b3}이면
 * {@code b3.full_path = "/b1/b2/b3"}. {@code node_depth}는 경로 세그먼트 수에서 1을 뺀
 * 값이라 루트는 0, 자식은 1, 손자는 2가 된다.</p>
 *
 * <p>경로는 OID 기반이므로 slug를 변경해도 트리 구조는 영향을 받지 않는다.</p>
 */
public final class CmsBoardPath {
    public static final java.util.Set<String> STAFF_TYPES = java.util.Set.of("STAFF", "STAFF_DEPT");

    /** 기존 공개 유형과 분리된 직원 전용 게시판인지 확인한다. */
    public static boolean isStaff(String boardType) {
        return boardType != null && STAFF_TYPES.contains(boardType);
    }

    private static final CmsTreePath PATH =
            new CmsTreePath(CmsConst.BoardTree.PATH_SEPARATOR, CmsConst.BoardTree.MAX_FULL_PATH_LENGTH);

    private CmsBoardPath() {
        throw new AssertionError("No CmsBoardPath instances");
    }

    /**
     * 루트 게시판의 경로를 만든다.
     *
     * @param oid 게시판 OID
     * @return {@code "/" + oid} 형태의 경로. oid가 null이면 null.
     */
    public static String buildRootPath(String oid) {
        return PATH.root(oid);
    }

    /**
     * 자식 게시판의 경로를 만든다.
     *
     * @param parentFullPath 부모 게시판의 경로
     * @param oid 게시판 OID
     * @return 부모 경로 뒤에 oid를 붙인 경로. 입력이 잘못되면 null.
     */
    public static String buildFullPath(String parentFullPath, String oid) {
        return PATH.child(parentFullPath, oid);
    }

    /**
     * 경로로부터 트리 깊이를 계산한다.
     *
     * @param fullPath 트리 경로
     * @return 세그먼트 수에서 1을 뺀 깊이. 경로가 비어 있으면 0.
     */
    public static long resolveDepth(String fullPath) {
        return PATH.depth(fullPath);
    }

    /**
     * 경로에서 루트 게시판 OID를 추출한다.
     *
     * @param fullPath 트리 경로
     * @return 루트 게시판 OID. 경로가 비어 있으면 null.
     */
    public static String getRootOid(String fullPath) {
        if (fullPath == null || fullPath.isBlank()) {
            return null;
        }

        String path = fullPath.trim();

        if (path.startsWith(CmsConst.BoardTree.PATH_SEPARATOR)) {
            path = path.substring(1);
        }

        int separatorIndex = path.indexOf('/');

        if (separatorIndex < 0) {
            return path.isEmpty() ? null : path;
        }

        String root = path.substring(0, separatorIndex);

        return root.isEmpty() ? null : root;
    }

    /**
     * 자손 여부를 경로 prefix로 판정한다.
     *
     * <p>{@code candidateFullPath}가 {@code ancestorFullPath}로 시작하면
     * candidate는 ancestor의 자손이다. 경로 끝의 구분자가 없는 경우
     * ({@code /a/b} vs {@code /a/bc}) 잘못된 판정을 막기 위해 구분자까지 함께 비교한다.</p>
     *
     * @param candidateFullPath 판정 대상 경로
     * @param ancestorFullPath 조상 경로
     * @return candidate가 ancestor의 자손이면 true
     */
    public static boolean isDescendantPath(String candidateFullPath, String ancestorFullPath) {
        return PATH.descendant(candidateFullPath, ancestorFullPath);
    }

    /**
     * 자기 참조 여부를 판정한다.
     *
     * @param oid 게시판 OID
     * @param parentOid 부모 게시판 OID
     * @return 부모가 자기 자신이면 true
     */
    public static boolean isSelfReference(String oid, String parentOid) {
        return PATH.self(oid, parentOid);
    }

    /**
     * 경로가 최대 깊이를 초과하는지 판정한다.
     *
     * @param fullPath 트리 경로
     * @return 깊이가 {@link CmsConst.BoardTree#MAX_DEPTH}를 초과하면 true
     */
    public static boolean isTooDeep(String fullPath) {
        return resolveDepth(fullPath) > CmsConst.BoardTree.MAX_DEPTH;
    }

    /**
     * 경로가 컬럼 정의와 형식 규칙을 만족하는지 판정한다.
     *
     * <p>{@code /}로 시작하고 {@code /}로 끝나지 않으며, 빈 세그먼트가 없어야 한다.</p>
     *
     * @param fullPath 트리 경로
     * @return 유효한 경로이면 true
     */
    public static boolean isValidFullPath(String fullPath) {
        return PATH.valid(fullPath);
    }
}
