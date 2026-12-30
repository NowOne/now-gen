package com.nowone.share.inter.abst;

import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.cmm.util.ShareHistoryChecksum;
import com.nowone.share.inter.ShareEventHistoryInterService;

public abstract class AbstractShareEventHistoryInterService implements ShareEventHistoryInterService {

    protected String toHashCode(String value) {
        return ShareHistoryChecksum.sha256(value);
    }

    protected String toHashCode(ShareHistory.DTO dto) {
        return toHashCode(ShareHistoryChecksum.inputOf(dto));
    }
}
