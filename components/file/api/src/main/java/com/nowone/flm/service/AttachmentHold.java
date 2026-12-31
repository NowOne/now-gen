package com.nowone.flm.service;

import com.nowone.flm.cmm.dto.FlmAttach;

/** 임시 첨부를 참조하는 업무 초안이 남아 있는지 정리 직전에 확인한다. */
public interface AttachmentHold {
    boolean retained(FlmAttach.DTO group);
}
