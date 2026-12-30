package com.nowone.share.inter.impl;

import com.nowone.cm.data.search.SearchParam;
import com.nowone.share.cmm.dto.ShareHistory;
import com.nowone.share.inter.abst.AbstractShareEventHistoryInterService;
import com.nowone.share.service.ShareHistoryService;
import java.util.List;
import org.springframework.stereotype.Service;

@Service("defaultShareEventHistoryInterService")
public class DefaultShareEventHistoryInterService extends AbstractShareEventHistoryInterService {

    protected ShareHistoryService shareHistoryService;

    public DefaultShareEventHistoryInterService(ShareHistoryService shareHistoryService) {
        this.shareHistoryService = shareHistoryService;
    }

    @Override
    public void addEvent(ShareHistory.DTO dto) {

        if (dto.getHistChecksum() == null) {
            dto = dto.toBuilder().histChecksum(this.toHashCode(dto)).build();
        }

        shareHistoryService.add(dto);
    }

    @Override
    public Integer getNextTargetVersion(String targetType, String targetOid) {
        return shareHistoryService.getNextTargetVersion(targetType, targetOid);
    }

    @Override
    public List<ShareHistory.DTO> listEvent(String targetType, String targetOid, String actionType) {
        SearchParam sp = SearchParam.builder()
                .addColumn("targetType", targetType)
                .addColumn("targetOid", targetOid)
                .addColumn("actionType", actionType)
                .build();

        return shareHistoryService.list(sp);
    }
}
