package com.nowone.share.inter.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.share.cmm.dto.ShareServerKey;
import com.nowone.share.inter.ShareServerKeyInterService;
import com.nowone.share.service.ShareServerKeyService;
import java.security.KeyPair;
import org.springframework.stereotype.Service;

@Service("defaultShareServerKeyInterService")
public class DefaultShareServerKeyInterService implements ShareServerKeyInterService {

    protected ShareServerKeyService shareServerKeyService;

    public DefaultShareServerKeyInterService(ShareServerKeyService shareServerKeyService) {
        this.shareServerKeyService = shareServerKeyService;
    }

    protected ShareServerKey.DTO getTypeServerKey(String keyType) {
        SearchParam sp = SearchParam.builder()
                .addColumn("keyType", keyType)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .build();

        return shareServerKeyService.getFirst(sp);
    }

    @Override
    public ShareServerKey.DTO getServerKey(String oid) {

        return shareServerKeyService.get(oid);
    }

    @Override
    public ShareServerKey.DTO getSign() {
        return getTypeServerKey("SIGN");
    }

    @Override
    public ShareServerKey.DTO getEncrypt() {
        return getTypeServerKey("ENCRYPT");
    }

    @Override
    public KeyPair toKeyPair(ShareServerKey.DTO dto) {
        return shareServerKeyService.toKeyPair(dto);
    }
}
