package com.nowone.web.mvc.upload.controller.abst;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileStreamActionRegistry;
import com.nowone.web.mvc.upload.FileUploadService;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import javax.imageio.ImageIO;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/** 운영 저장소 없이 원본 응답과 서버 생성 썸네일의 구분을 검증한다. */
class AbstractFileDownControllerTest {

    private static final String FILE_ID = "file-local";
    private static final String KEY = "uploads/sample";
    private static final String THUMBNAIL_KEY = "uploads/sample_thumb.jpg";

    @TempDir
    Path storage;

    private final FileUploadService fileUploadService = mock(FileUploadService.class);
    private AbstractFileStreamController controller;

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectory(storage.resolve("uploads"));
        controller = new AbstractFileStreamController(
                fileUploadService, new FileStreamActionRegistry(Map.of()), storage.toString(), "/api/files/stream/") {};
    }

    /** 정상 오디오 파일도 원본 미리보기나 첨부 조회에서 인라인이나 리다이렉트로 반환하지 않는다. */
    @Test
    void servesOriginalAndAttachmentAsDownloadsWithoutChangingTheirBytes() throws IOException {
        Path original = storage.resolve(KEY);
        byte[] samples = new byte[16];
        AudioFormat audioFormat = new AudioFormat(8_000, 8, 1, false, false);
        try (AudioInputStream audio =
                new AudioInputStream(new ByteArrayInputStream(samples), audioFormat, samples.length)) {
            AudioSystem.write(audio, AudioFileFormat.Type.WAVE, original.toFile());
        }
        byte[] bytes = Files.readAllBytes(original);
        FileDownInfo info = new FileDownInfo(
                FILE_ID, "sample.wav", "wav", "LOCAL", null, KEY, null, null, "audio/wav", bytes.length);
        when(fileUploadService.getFileDownInfo(FILE_ID)).thenReturn(info);
        when(fileUploadService.getAttachDownInfo(FILE_ID)).thenReturn(info);

        assertSafeDownload(controller.downloadFile(FILE_ID, false), bytes);
        assertSafeDownload(controller.downloadFile(FILE_ID, true), bytes);
        assertSafeDownload(controller.attachFile(FILE_ID, true), bytes);
    }

    /** 검증된 원본이 없으면 정상 Range 요청도 서비스 조회 전에 거부한다. */
    @Test
    void directStreamReturnsUnsupportedWithoutServiceAccess() throws IOException {
        ResponseEntity<StreamingResponseBody> response = controller.streamMedia(FILE_ID, "bytes=0-7");

        assertEquals(HttpStatus.UNSUPPORTED_MEDIA_TYPE, response.getStatusCode());
        assertNull(response.getBody());
        verifyNoInteractions(fileUploadService);
    }

    /** 실제 서버 생성 이름과 같은 위치의 JPEG는 열 수 있고 인라인 JPEG로 제공된다. */
    @Test
    void servesExistingGeneratedThumbnailAsJpeg() throws IOException {
        Path thumbnail = storage.resolve(THUMBNAIL_KEY);
        writeImage(thumbnail, "jpeg");
        when(fileUploadService.getFileDownInfo(FILE_ID)).thenReturn(imageInfo(THUMBNAIL_KEY));

        ResponseEntity<Resource> response = controller.thumbnamilFile(FILE_ID);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.IMAGE_JPEG, response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getContentDisposition().isInline());
        assertEquals("nosniff", response.getHeaders().getFirst(AbstractFileDownController.X_CONTENT_TYPE_OPTIONS));
        assertEquals(Files.size(thumbnail), response.getHeaders().getContentLength());
        Resource resource = response.getBody();
        assertNotNull(resource);
        try (InputStream input = resource.getInputStream()) {
            BufferedImage image = ImageIO.read(input);
            assertNotNull(image);
            assertEquals(4, image.getWidth());
            assertEquals(3, image.getHeight());
        }
    }

    /** 대체 이미지 리소스는 관리자 조립에서 제공된다. 모듈에서는 정상 부재 판정만 확인한다. */
    @Test
    void identifiesUnspecifiedAndNormallyAbsentThumbnails() throws IOException {
        assertTrue(controller.resolveThumbnail(imageInfo(null)).isEmpty());
        assertTrue(controller.resolveThumbnail(imageInfo(THUMBNAIL_KEY)).isEmpty());
    }

    /** 예상 위치의 일반 디렉터리는 썸네일 부재나 허용 가능한 파일이 아니다. */
    @Test
    void rejectsNonRegularThumbnailWithoutFallback() throws IOException {
        Files.createDirectory(storage.resolve(THUMBNAIL_KEY));
        when(fileUploadService.getFileDownInfo(FILE_ID)).thenReturn(imageInfo(THUMBNAIL_KEY));

        IOException failure = assertThrows(IOException.class, () -> controller.thumbnamilFile(FILE_ID));
        assertEquals("허용되지 않은 썸네일 파일 또는 상위 디렉터리입니다.", failure.getMessage());
    }

    /** 일반 PNG 형식은 이름이나 원본 형식과 무관하게 JPEG 썸네일로 반환하지 않는다. */
    @Test
    void rejectsUnsupportedThumbnailFormatWithoutFallback() throws IOException {
        writeImage(storage.resolve(THUMBNAIL_KEY), "png");
        when(fileUploadService.getFileDownInfo(FILE_ID)).thenReturn(imageInfo(THUMBNAIL_KEY));

        IOException failure = assertThrows(IOException.class, () -> controller.thumbnamilFile(FILE_ID));
        assertEquals("제공 가능한 JPEG 썸네일이 아닙니다.", failure.getMessage());
    }

    private static FileDownInfo imageInfo(String thumbnailKey) {
        return new FileDownInfo(FILE_ID, "sample.png", "png", "LOCAL", null, KEY, null, thumbnailKey, "image/png", 0);
    }

    private static void writeImage(Path target, String format) throws IOException {
        BufferedImage image = new BufferedImage(4, 3, BufferedImage.TYPE_INT_RGB);
        assertTrue(ImageIO.write(image, format, target.toFile()));
    }

    private static void assertSafeDownload(ResponseEntity<StreamingResponseBody> response, byte[] bytes)
            throws IOException {
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_OCTET_STREAM, response.getHeaders().getContentType());
        assertTrue(response.getHeaders().getContentDisposition().isAttachment());
        assertEquals("sample.wav", response.getHeaders().getContentDisposition().getFilename());
        assertEquals("nosniff", response.getHeaders().getFirst(AbstractFileDownController.X_CONTENT_TYPE_OPTIONS));
        assertEquals(bytes.length, response.getHeaders().getContentLength());
        assertNull(response.getHeaders().getLocation());
        StreamingResponseBody body = response.getBody();
        assertNotNull(body);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        body.writeTo(output);
        assertArrayEquals(bytes, output.toByteArray());
    }
}
