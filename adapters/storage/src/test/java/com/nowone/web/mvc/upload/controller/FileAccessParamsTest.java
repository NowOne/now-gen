package com.nowone.web.mvc.upload.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class FileAccessParamsTest {
    /** 업로드와 다운로드는 같은 단일 식별자만 허용하고 누락 키를 생략하며 서로 다른 값 선택을 막는다. */
    @Test
    void enforcesTheSameIdentifierPolicy(@TempDir Path root) throws IOException {
        DefaultFileUploadController upload =
                new DefaultFileUploadController(mock(), mock(), root.toString(), 40, 40, 512);
        DefaultFileDownloadController download =
                new DefaultFileDownloadController(mock(), mock(), mock(), root.toString());
        HttpServletRequest request = mock();
        when(request.getParameterValues("fileOid")).thenReturn(new String[] {"a"});
        assertEquals(Map.of("fileOid", "a"), upload.accessParams(request, "fileOid", "folderOid"));
        assertEquals(Map.of("fileOid", "a"), download.accessParams(request, "fileOid", "folderOid"));
        for (String[] invalid : new String[][] {{}, {" "}, {" a"}, {"a "}, {"a", "b"}}) {
            when(request.getParameterValues("fileOid")).thenReturn(invalid);
            assertEquals(
                    HttpStatus.FORBIDDEN,
                    assertThrows(ResponseStatusException.class, () -> upload.accessParams(request, "fileOid"))
                            .getStatusCode());
            assertEquals(
                    HttpStatus.FORBIDDEN,
                    assertThrows(ResponseStatusException.class, () -> download.accessParams(request, "fileOid"))
                            .getStatusCode());
        }
    }
}
