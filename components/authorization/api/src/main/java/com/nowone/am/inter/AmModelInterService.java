package com.nowone.am.inter;

import com.nowone.cm.tree.CmPathNode;
import java.util.List;

/**
 * 역할 권한 Interface Service
 *
 */
public interface AmModelInterService {
    List<String> listRoles(String userOid);

    List<String> listPerms(String userOid);

    List<CmPathNode> listMenus(String userOid);

    /** 지정한 앱에 속하면서 사용자가 볼 수 있는 메뉴만 반환한다. */
    List<CmPathNode> listMenus(String userOid, String clientOid);

    // 사용자가 요청 경로에 접근 가능한지 판단한다.
    // boolean checkAccess(String userOid, String requestPath);
}
