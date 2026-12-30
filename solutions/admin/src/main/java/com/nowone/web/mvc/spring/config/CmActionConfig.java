package com.nowone.web.mvc.spring.config;

import com.nowone.web.mvc.upload.FileStreamAction;
import com.nowone.web.mvc.upload.FileStreamActionRegistry;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CmActionConfig extends AbstractCmActionConfig {

    /* *************************************************
     * FileStreamAction
     ************************************************* */

    @Bean("fileStreamActionRegistry")
    protected FileStreamActionRegistry fileStreamActionRegistry(Map<String, FileStreamAction> streamActionMap) {

        return new FileStreamActionRegistry(streamActionMap);
    }
}
