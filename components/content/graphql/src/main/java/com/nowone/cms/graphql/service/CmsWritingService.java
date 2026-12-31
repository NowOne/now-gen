package com.nowone.cms.graphql.service;

import com.nowone.cms.cmm.dto.CmsContent;
import java.util.List;

public interface CmsWritingService {
    record Choice(String oid, String name, boolean preferred) {}

    record Options(
            List<Choice> boards,
            List<Choice> taxons,
            String boardOid,
            List<String> taxonOids,
            boolean canSave,
            boolean canPublish,
            boolean canSubmit,
            boolean canReview,
            boolean canReadReviews,
            boolean canReadVersions,
            boolean canRestore,
            String attachmentOid,
            boolean publicFiles,
            boolean canRoute,
            String primaryPath) {}

    /** 현재 글과 사용자에게 허용된 게시판, 분류와 편집 동작을 반환한다. */
    Options options(String oid, String user);

    /** 새 리비전, 소속 변경 및 요청한 발행 또는 검토를 함께 반영한다. null인 관계는 그대로 둔다. */
    CmsContent.DTO compose(
            CmsContent.DTO command,
            String boardOid,
            List<String> taxonOids,
            String intent,
            boolean publicFiles,
            String path);
}
