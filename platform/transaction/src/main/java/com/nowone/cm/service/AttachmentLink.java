package com.nowone.cm.service;

/** 업무 저장 중 작성자가 올린 임시 첨부 그룹을 같은 트랜잭션에서 확정한다. */
@FunctionalInterface
public interface AttachmentLink {
    /** 업무 종류와 OID, 작성자는 서버가 결정한다. 이미 확정되었거나 취소된 그룹은 재사용하지 않는다. */
    void confirm(String attachmentOid, String businessType, String businessOid, String actorOid);
}
