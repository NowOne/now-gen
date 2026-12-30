package com.nowone.web.mvc.upload.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileStreamActionRegistry;
import com.nowone.web.mvc.upload.FileUploadService;
import com.nowone.web.mvc.upload.RtfDocumentConverter;
import jakarta.servlet.http.HttpServletRequest;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import javax.swing.text.rtf.RTFEditorKit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

class AttachmentConversionTest {
    /** 변환 미설치 시 원본만 제공하며 설치한 경우 UTF-8 문서의 문자와 제어문자를 구분한다. */
    @Test
    void downloadWorksWithoutConverterAndRtfRoundTrips(@TempDir Path root) throws Exception {
        String text = "한글과 {본문}\\field\n둘째 줄";
        Path source = Files.writeString(root.resolve("source"), text);
        FileUploadService service = mock();
        when(service.getAttachDownInfo("item"))
                .thenReturn(new FileDownInfo(
                        "item",
                        "text.txt",
                        "txt",
                        "LOCAL",
                        null,
                        "source",
                        null,
                        null,
                        "text/plain",
                        Files.size(source)));
        HttpServletRequest request = mock();
        DefaultFileDownloadController plain = new DefaultFileDownloadController(
                service, (name, params) -> true, new FileStreamActionRegistry(Map.of()), root.toString());
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> plain.convertAttachment("item", request))
                        .getStatusCode()
                        .value());
        ByteArrayOutputStream original = new ByteArrayOutputStream();
        plain.downloadAttach("item", request).getBody().writeTo(original);
        assertArrayEquals(Files.readAllBytes(source), original.toByteArray());
        var controller = new DefaultFileDownloadController(
                service,
                (name, params) -> true,
                new FileStreamActionRegistry(Map.of()),
                root.toString(),
                Optional.of(new RtfDocumentConverter()));
        var response = controller.convertAttachment("item", request);
        assertEquals("application/rtf", response.getHeaders().getContentType().toString());
        assertTrue(response.getHeaders().getContentDisposition().isAttachment());
        RTFEditorKit rtf = new RTFEditorKit();
        var document = rtf.createDefaultDocument();
        rtf.read(new ByteArrayInputStream(response.getBody()), document, 0);
        assertEquals(text, document.getText(0, document.getLength()).stripTrailing());
        try (var paths = Files.list(root)) {
            assertEquals(1, paths.count());
        }
        Files.write(source, new byte[] {(byte) 0xff});
        assertEquals(
                415,
                assertThrows(ResponseStatusException.class, () -> controller.convertAttachment("item", request))
                        .getStatusCode()
                        .value());
        Files.write(source, new byte[1024 * 1024 + 1]);
        assertEquals(
                413,
                assertThrows(ResponseStatusException.class, () -> controller.convertAttachment("item", request))
                        .getStatusCode()
                        .value());
        assertEquals(
                415,
                assertThrows(
                                ResponseStatusException.class,
                                () -> new RtfDocumentConverter()
                                        .convert("binary.dat", new ByteArrayInputStream(new byte[0])))
                        .getStatusCode()
                        .value());
    }
}
