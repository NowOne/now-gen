package com.nowone.cms.config;

import com.nowone.cms.service.impl.DefaultCmsBoardService;
import com.nowone.cms.service.impl.DefaultCmsStaffAccess;
import org.springframework.context.annotation.Import;

@Import({DefaultCmsBoardService.class, DefaultCmsStaffAccess.class})
class CmsBoardServices {}
