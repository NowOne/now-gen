/*
 * Copyright 2025 NowOne  ALL RIGHTS RESERVED
 *
 * 소스의 저작권은 NowOne에게 있습니다.
 *
 *   http://www.nowone.com
 *
 * 생성일: 2025-10-02 11:47:42
 */

package com.nowone.share.service;

import com.nowone.cm.service.CmService;
import com.nowone.share.cmm.dto.ShareCode;
import com.nowone.share.inter.ShareCodeInterService;

/**
 * Interface
 * @Resource(name="${bean.share.code.service:defaultShareCodeService}")
 */
public interface ShareCodeService extends CmService<ShareCode.DTO, String>, ShareCodeInterService {}
