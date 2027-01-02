package com.nowone.share.service.impl;

import com.nowone.cm.dto.CmUserInfo;
import com.nowone.share.service.ShareCodeBatch;

/** 파일 작업과 모듈 배포에서 실행 시점의 회사와 업무 권한을 다시 확인한다. */
interface AuthorizedCodeBatch extends ShareCodeBatch {
    CmUserInfo authorize(String permission);
}
