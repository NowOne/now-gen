package com.nowone.web.mvc.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nowone.cm.service.AttachmentMedia;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;

class EditorFileControllerTest {
    private final EditorMedia editorMedia = mock(EditorMedia.class);
    private final EditorFileController controller = new EditorFileController(editorMedia);

    /** 임시 이미지로 목록과 상세의 파일 정보 및 캐시 금지 정책이 같은지 확인한다. */
    @Test
    void metadata() {
        EditorMedia.Info image = new EditorMedia.Info("id", "cover.png", 127, true, true);
        when(editorMedia.images("cover")).thenReturn(List.of(image));
        when(editorMedia.info("id")).thenReturn(image);
        ResponseEntity<List<EditorMedia.Info>> images = controller.images("cover");
        ResponseEntity<EditorMedia.Info> info = controller.info("id");
        assertEquals(List.of(image), images.getBody());
        assertEquals(image, info.getBody());
        assertEquals("no-store", images.getHeaders().getCacheControl());
        assertEquals("no-store", info.getHeaders().getCacheControl());
    }

    /** PNG 원본에 JPEG 축소본이 존재하면 원본 대신 축소본의 경로와 형식으로 응답한다. */
    @Test
    void thumbnail() {
        Path thumb = Path.of("small.jpg");
        when(editorMedia.thumbnail("id"))
                .thenReturn(new AttachmentMedia.File("id", "a.png", 127, "image/png", Path.of("a.png"), thumb, false));
        ResponseEntity<?> result = controller.thumbnail("id");
        assertEquals(new FileSystemResource(thumb), result.getBody());
        assertEquals("image/jpeg", result.getHeaders().getFirst("Content-Type"));
        assertEquals("nosniff", result.getHeaders().getFirst("X-Content-Type-Options"));
        assertEquals("no-store", result.getHeaders().getCacheControl());
    }

    /** 이미지가 아닌 파일의 축소본 요청은 본문을 노출하지 않고 404를 반환한다. */
    @Test
    void rejectsNonImage() {
        when(editorMedia.thumbnail("id"))
                .thenReturn(new AttachmentMedia.File("id", "a.txt", 1, "text/plain", Path.of("a.txt"), null, false));
        assertEquals(404, controller.thumbnail("id").getStatusCode().value());
    }
}
