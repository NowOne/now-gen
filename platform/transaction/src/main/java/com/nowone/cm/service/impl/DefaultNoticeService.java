package com.nowone.cm.service.impl;

import com.nowone.cm.dto.Notice;
import com.nowone.cm.service.NoticeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service("defaultNoticeService")
public class DefaultNoticeService implements NoticeService {

    @Override
    public void send(Notice.DTO dto) {
        log.info("[Notice] start ! ******************************");
        log.info("from:{}", dto.getSender());
        log.info("title:{}", dto.getTitle());
        log.info("[Notice] end! ******************************");
    }
}
