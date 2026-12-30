package com.nowone.cms.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.service.NoticeRule;
import com.nowone.cms.cmm.constant.CmsConst;
import com.nowone.cms.cmm.dto.CmsContent;
import com.nowone.cms.cmm.dto.CmsContentRevision;
import com.nowone.cms.persistence.CmsContentRepository;
import com.nowone.cms.persistence.CmsContentRevisionRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 해당 초안이나 공개본이 아직 유효하고 동일한 작성자가 소유하는 경우에만 전달한다. */
@Service
@Profile("notice-jdbc")
public class CmsAttachmentNoticeRule implements NoticeRule {
    private final CmsContentRepository content;
    private final CmsContentRevisionRepository revisions;

    public CmsAttachmentNoticeRule(CmsContentRepository content, CmsContentRevisionRepository revisions) {
        this.content = content;
        this.revisions = revisions;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean stillRequired(String company, String recipient, String eventId) {
        if (!eventId.startsWith(CmsConst.ATTACHMENT_EVENT_PREFIX)) return true;
        String id = eventId.substring(CmsConst.ATTACHMENT_EVENT_PREFIX.length());
        if (id.isBlank()) return false;
        CmsContentRevision.DTO revision = revisions.get(id);
        if (revision == null || !CmConst.ItemStatus.ENABLED.equals(revision.getItemStatus())) return false;
        CmsContent.DTO current = content.get(revision.getCntOid());
        return current != null
                && CmConst.ItemStatus.ENABLED.equals(current.getItemStatus())
                && recipient.equals(current.getOwnerUserOid())
                && (id.equals(current.getDraftRevOid()) || id.equals(current.getLiveRevOid()));
    }
}
