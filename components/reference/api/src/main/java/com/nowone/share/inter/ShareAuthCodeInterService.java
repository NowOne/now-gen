package com.nowone.share.inter;

import com.nowone.share.cmm.dto.ShareAuthCode;

public interface ShareAuthCodeInterService {

    ShareAuthCode.DTO get(String oid);

    ShareAuthCode.DTO add(ShareAuthCode.DTO dto);

    ShareAuthCode.DTO edit(ShareAuthCode.DTO dto);
}
