package com.nowone.cm.a2ui;

import com.nowone.cm.a2ui.A2uiPageService.Page;
import java.io.IOException;
import java.util.List;
import java.util.function.UnaryOperator;

/** 회사 단위로 격리된 저장소. update는 현재 값 조회부터 교체까지 원자적으로 수행한다. */
public interface A2uiPageRepository {
    /** 미게시 초안을 포함해 지정한 회사의 최신 관리 버전을 읽는다. */
    Page read(String company, String slug) throws IOException;

    /** 회사에 속한 모든 최신 관리 버전을 반환한다. 노출 전에 권한과 게시 상태를 확인한다. */
    List<Page> list(String company) throws IOException;

    /** 최초 등록은 null, 갱신은 현재 값을 전달하고 성공한 결과만 원자적으로 교체한다. */
    Page update(String company, String slug, UnaryOperator<Page> change) throws IOException;

    /** 현재 버전과 보관된 버전 번호를 내림차순으로 반환한다. */
    List<Long> history(String company, String slug) throws IOException;

    /** 회사의 지정한 주소에서 보관된 버전의 원본을 읽는다. */
    Page version(String company, String slug, long revision) throws IOException;
}
