package com.nowone.web.mvc.upload;

import com.nowone.cm.action.abst.AbstractActionRegistry;
import java.io.InputStream;
import java.util.Map;

public class FileStreamActionRegistry extends AbstractActionRegistry<FileDownInfo, InputStream> {

    public FileStreamActionRegistry(Map<String, FileStreamAction> streamActionMap) {

        if (streamActionMap == null || streamActionMap.isEmpty()) {
            return;
        }

        streamActionMap.forEach(this::register);
    }
}
