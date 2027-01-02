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
    /** 미설치, 권한 회수, 타 회사 및 변환 중 원본 교체를 검사한다. */
    @Test
    void preview(@TempDir Path root) throws Exception {
        Files.writeString(root.resolve("source"), "test");
        javax.imageio.ImageIO.write(
                new java.awt.image.BufferedImage(2, 2, 1),
                "jpg",
                root.resolve("source_thumb.jpg").toFile());
        FileDownInfo file = new FileDownInfo(
                "v1", "test.txt", "txt", "LOCAL", null, "source", null, "source_thumb.jpg", "text/plain", 4);
        FileUploadService service = mock();
        when(service.getFileDownInfo("id")).thenReturn(file);
        FileStreamActionRegistry registry = new FileStreamActionRegistry(Map.of());
        DefaultFileDownloadController plain =
                new DefaultFileDownloadController(service, (name, params) -> true, registry, root.toString());
        assertEquals(
                404,
                assertThrows(ResponseStatusException.class, () -> plain.preview("id"))
                        .getStatusCode()
                        .value());
        ByteArrayOutputStream original = new ByteArrayOutputStream();
        plain.download("id").getBody().writeTo(original);
        assertEquals("test", original.toString(java.nio.charset.StandardCharsets.UTF_8));
        java.util.concurrent.atomic.AtomicBoolean allowed = new java.util.concurrent.atomic.AtomicBoolean(true);
        byte[] pdf = "%PDF-1.7".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        DefaultFileDownloadController controller = new DefaultFileDownloadController(
                service,
                (name, params) -> allowed.get() && "id".equals(params.get("fileId")),
                registry,
                root.toString(),
                Optional.of((name, input) -> {
                    assertArrayEquals(original.toByteArray(), input.readAllBytes());
                    return new com.nowone.web.mvc.upload.DocumentConverter.Result("test.pdf", "application/pdf", pdf);
                }));
        org.springframework.http.ResponseEntity<byte[]> response = controller.preview("id");
        assertArrayEquals(pdf, response.getBody());
        assertTrue(response.getHeaders().getContentDisposition().isInline());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertEquals("no-store", controller.thumbnail("id").getHeaders().getCacheControl());
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> controller.preview("other"))
                        .getStatusCode()
                        .value());
        verify(service, never()).getFileDownInfo("other");
        when(service.getFileDownInfo("id")).thenReturn(file).thenReturn(null);
        assertThrows(ResponseStatusException.class, () -> controller.preview("id"));
        allowed.set(false);
        clearInvocations(service);
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> controller.preview("id"))
                        .getStatusCode()
                        .value());
        assertEquals(
                403,
                assertThrows(ResponseStatusException.class, () -> controller.thumbnail("id"))
                        .getStatusCode()
                        .value());
        verifyNoInteractions(service);
    }

    /** 최신 링크의 바이트만 바뀌고 고정·시점 링크는 원본을 유지하며 권한 회수 직후 차단된다. */
    @Test
    void references(@TempDir Path root) throws Exception {
        Files.writeString(root.resolve("old"), "one");
        Files.writeString(root.resolve("new"), "two");
        FileDownInfo old = new FileDownInfo("v1", "old.txt", "txt", "LOCAL", null, "old", null, null, "text/plain", 3);
        FileDownInfo next = new FileDownInfo("v2", "new.txt", "txt", "LOCAL", null, "new", null, null, "text/plain", 3);
        FileUploadService service = mock();
        when(service.getFileDownInfo("file")).thenReturn(old, next);
        when(service.revision("file", 1, null)).thenReturn(old);
        when(service.revision("file", null, 100L)).thenReturn(old);
        java.util.concurrent.atomic.AtomicBoolean allowed = new java.util.concurrent.atomic.AtomicBoolean(true);
        DefaultFileDownloadController controller = new DefaultFileDownloadController(
                service,
                (name, params) -> allowed.get() && "file".equals(params.get("fileId")),
                new FileStreamActionRegistry(Map.of()),
                root.toString());
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        controller.download("file").getBody().writeTo(output);
        controller.download("file").getBody().writeTo(output);
        controller.revision("file", "version", 1).getBody().writeTo(output);
        controller.revision("file", "at", 100).getBody().writeTo(output);
        assertEquals("onetwooneone", output.toString(java.nio.charset.StandardCharsets.UTF_8));
        allowed.set(false);
        assertThrows(ResponseStatusException.class, () -> controller.revision("file", "version", 1));
        assertThrows(ResponseStatusException.class, () -> controller.revision("file", "at", 100));
        verify(service, times(2)).revision(anyString(), any(), any());
    }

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
