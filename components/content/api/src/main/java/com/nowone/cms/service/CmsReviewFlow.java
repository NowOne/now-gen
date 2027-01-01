package com.nowone.cms.service;

import com.nowone.cms.cmm.dto.*;

/** 공식 콘텐츠의 심사와 기존 발행 예약을 선택한 결재 구현에 연결한다. */
public interface CmsReviewFlow {
    /** 공통 결정이면 처리 결과를 반환하고 기존 심사를 진행할 때는 null을 반환한다. */
    CmsContent.DTO route(CmsContent.DTO content, String user, String feedback, String type);
    /** 저장된 CMS 심사 이력을 결재 요청에 연결한다. */
    void recorded(CmsContent.DTO content, CmsContentReview.DTO review);
    /** 공개본 변경 직전에 심사한 리비전과 예약을 확인한다. */
    void publishing(CmsContent.DTO content, CmsContentPubEvent.DTO schedule, String revision);
    /** 예약 등록·취소나 콘텐츠 삭제로 진행 중인 결재의 대상이 바뀌지 않도록 검사한다. */
    void checkSchedule(CmsContent.DTO content);
    /** 예약 발행의 실패 또는 재시도를 전달한다. */
    void scheduled(CmsContentPubEvent.DTO event);
}
