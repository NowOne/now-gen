package com.nowone.cms.site;

import com.nowone.cms.cmm.dto.CmsRoute;
import java.io.IOException;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/** 방문자 사이트와 메뉴 편집기가 공유하는 회사별 메뉴 계약. */
interface SiteNavigation {
    record Item(String id, String parent, String label, String target, boolean visible) implements Serializable {}

    record Menu(long revision, List<Item> items) implements Serializable {}

    record Target(String name, String path) {}

    record Link(String label, String path, int depth) implements Serializable {}

    /** 회사 메뉴가 없으면 사이트 설정으로 초기 메뉴를 구성한다. */
    Menu read() throws IOException;

    /** 현재 리비전이 일치할 때만 새 메뉴를 게시한다. */
    void apply(Menu menu) throws IOException;

    /** 방문자에게 공개할 수 있는 게시판과 페이지의 경로를 반환한다. */
    Map<String, Target> boards();

    /** 메뉴 편집에서 선택 가능한 대상을 반환한다. */
    Map<String, Target> choices();

    /** 콘텐츠 식별자에 해당하는 대표 경로를 찾는다. */
    CmsRoute.DTO primary(String oid);

    /** 현재 게시한 메뉴에서 방문자에게 보이는 링크를 순서대로 반환한다. */
    List<Link> visitor(Map<String, Target> targets) throws IOException;

    /** 저장하지 않고 입력한 메뉴의 링크를 검증하고 구성한다. */
    List<Link> preview(Menu menu);
}
