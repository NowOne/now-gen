package com.nowone.cm.service;

/** 업무 컴포넌트가 현재 회사에서 실제로 연결된 업무의 조회 가능 여부를 확인한다. */
@FunctionalInterface
public interface AttachmentReadAccess {
    /** 담당하지 않는 업무 유형과 삭제·권한 회수된 대상은 거부한다. */
    boolean mayReadAttachment(String businessType, String businessOid, String actorOid);
}
