package com.nowone.web.mvc.upload.controller.abst;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.nowone.cm.dto.FileContentInfo;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileUploadInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import jakarta.servlet.http.HttpServletRequest;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

class AbstractFileUploadControllerTest {

    @ParameterizedTest(name = "첨부={0}")
    @ValueSource(booleans = {false, true})
    void rejectsOversizedFileWithoutLeavingArtifacts(boolean attach, @TempDir Path tempDirectory) throws Exception {
        // 두 웹 경로 모두 저장 계층까지 호출한다. 테스트 대역은 상한보다 1바이트 큰 입력을 제공한다.
        long maxFileSize = 4L;
        MultipartFile file = multipartFile(new byte[5]);
        HttpServletRequest request = mock(HttpServletRequest.class);
        FileUploadService fileUploadService = mock(FileUploadService.class);
        AbstractFileUploadController controller =
                new AbstractFileUploadController(fileUploadService, tempDirectory.toString(), 0, 0, maxFileSize) {};

        IOException failure = assertThrows(IOException.class, () -> {
            if (attach) {
                controller.uploadAttach(file, request, null, null);
            } else {
                controller.uploadFile(file, request, null, null);
            }
        });

        assertTrue(failure.getMessage().contains("limit=4"));
        assertTrue(failure.getMessage().contains("actual=5"));
        verifyNoInteractions(fileUploadService);

        // 일반 업로드의 날짜별 디렉터리는 유지하되, 최종 파일이나 임시 파일은 없어야 한다.
        try (Stream<Path> paths = Files.walk(tempDirectory)) {
            assertTrue(paths.allMatch(Files::isDirectory));
        }
    }

    @Test
    void acceptsSmallUploadWithNoExplicitLimit(@TempDir Path tempDirectory) throws Exception {
        // 기존 생성자로 소량의 일반 업로드를 끝까지 실행한다. 기본값 전달은 아래 첨부 테스트에서 확인한다.
        FileUploadService fileUploadService = mock(FileUploadService.class);
        when(fileUploadService.uploadFile(any(FileUploadInfo.class)))
                .thenReturn(new FileInfo("file-oid", null, null, null, Map.of()));
        AbstractFileUploadController controller =
                new AbstractFileUploadController(fileUploadService, tempDirectory.toString(), 0, 0) {};

        ResponseEntity<Map<String, String>> response =
                controller.uploadFile(multipartFile(new byte[5]), mock(HttpServletRequest.class), null, null);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(Map.of("fileOid", "file-oid"), response.getBody());
    }

    @ParameterizedTest(name = "attachCompensatesRegistrationFailureWithoutLosingTheCause({index})")
    @ValueSource(booleans = {false, true})
    void attachCompensatesRegistrationFailureWithoutLosingTheCause(boolean cleanupFails, @TempDir Path tempDirectory)
            throws Exception {
        // 실제 업로드 대신 빈 파일 두 개로 이미 생성된 원본과 썸네일을 표현한다.
        Path target = Files.createFile(tempDirectory.resolve("original"));
        Path thumbnail = Files.createFile(tempDirectory.resolve("thumbnail"));
        FileUploadInfo fileUploadInfo = mock(FileUploadInfo.class);
        when(fileUploadInfo.targetPath()).thenReturn(target);
        when(fileUploadInfo.thumbnailPath()).thenReturn(thumbnail);

        FileUploadService fileUploadService = mock(FileUploadService.class);
        IllegalStateException failure = new IllegalStateException("attach failed");
        when(fileUploadService.uploadAttach(fileUploadInfo)).thenThrow(failure);

        AbstractFileUploadController controller =
                new AbstractFileUploadController(fileUploadService, tempDirectory.toString(), 0, 0) {};
        MultipartFile file = mock(MultipartFile.class);
        HttpServletRequest request = mock(HttpServletRequest.class);
        IOException cleanupFailure = new IOException("controlled cleanup failure");

        try (MockedStatic<FileUploadInfo> factory = mockStatic(FileUploadInfo.class);
                MockedStatic<Files> files = mockStatic(Files.class, invocation -> {
                    if (cleanupFails
                            && invocation.getMethod().getName().equals("deleteIfExists")
                            && thumbnail.equals(invocation.getArgument(0))) {
                        throw cleanupFailure;
                    }
                    return invocation.callRealMethod();
                })) {
            // 상한을 지정하지 않은 생성자가 기본값을 전달할 때만 저장 단계가 성공한다.
            factory.when(() -> FileUploadInfo.from(
                            eq(file),
                            anyMap(),
                            any(Path.class),
                            any(Path.class),
                            eq(0),
                            eq(0),
                            eq(FileContentInfo.DEFAULT_MAX_FILE_SIZE)))
                    .thenReturn(fileUploadInfo);

            // 저장 단계 이후 연결 서비스가 실패하면 두 산출물을 지우고 원래 예외를 전파한다.
            assertSame(
                    failure,
                    assertThrows(
                            IllegalStateException.class, () -> controller.uploadAttach(file, request, null, null)));
        }

        assertFalse(Files.exists(target));
        assertEquals(cleanupFails, Files.exists(thumbnail));
        assertEquals(cleanupFails ? 1 : 0, failure.getSuppressed().length);
        if (cleanupFails) {
            assertSame(cleanupFailure, failure.getSuppressed()[0]);
        }
        verifyNoInteractions(file);
    }

    /** 멀티파트 Content-Type이 없을 때 파일 저장 후 탐지 대신 명시한 안전 기본값을 사용한다. */
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void defaultsMissingMultipartContentTypeBeforeStorage(String contentType, @TempDir Path tempDirectory)
            throws IOException {
        MultipartFile file = multipartFile(new byte[] {42});
        when(file.getContentType()).thenReturn(contentType);
        Path target = tempDirectory.resolve("sample.txt");
        try (MockedStatic<Files> files = mockStatic(Files.class, invocation -> {
            if (invocation.getMethod().getName().equals("probeContentType")) {
                throw new AssertionError("웹 멀티파트 저장은 MIME 탐지를 호출하지 않아야 한다.");
            }
            return invocation.callRealMethod();
        })) {
            FileUploadInfo result = FileUploadInfo.from(file, Map.of(), tempDirectory, target, 0, 0);
            assertEquals("application/octet-stream", result.contentType());
            assertEquals(1, Files.size(target));
        }
    }

    /** 독립 스트림 호출의 MIME 탐지는 변경하지 않는다. */
    @Test
    void independentInputStreamStillUsesContentTypeDetection(@TempDir Path tempDirectory) throws IOException {
        Path target = tempDirectory.resolve("sample.txt");
        try (ByteArrayInputStream input = new ByteArrayInputStream(new byte[] {42});
                MockedStatic<Files> files = mockStatic(Files.class, invocation -> {
                    if (invocation.getMethod().getName().equals("probeContentType")) {
                        return "text/plain";
                    }
                    return invocation.callRealMethod();
                })) {
            FileUploadInfo result =
                    FileUploadInfo.from(input, "sample.txt", null, Map.of(), tempDirectory, target, 0, 0);
            assertEquals("text/plain", result.contentType());
        }
    }

    /** 독립 호출의 이미지 분석 오류는 전파하지만 호출자 위치에 저장된 원본은 유지한다. */
    @Test
    void independentInputStreamKeepsStoredOriginalAfterImageInspectionFailure(@TempDir Path tempDirectory)
            throws IOException {
        Path target = Files.writeString(tempDirectory.resolve("sample"), "previous fixture");
        byte[] imageBytes = imageMultipartFile().getBytes();
        IOException failure = new IOException("controlled image inspection failure");
        try (ByteArrayInputStream input = new ByteArrayInputStream(imageBytes);
                MockedStatic<ImageIO> imageIo = mockStatic(ImageIO.class)) {
            imageIo.when(() -> ImageIO.createImageInputStream(target.toFile())).thenThrow(failure);
            assertSame(
                    failure,
                    assertThrows(
                            IOException.class,
                            () -> FileUploadInfo.from(
                                    input, "sample.png", "image/png", Map.of(), tempDirectory, target, 2, 2)));
        }
        assertArrayEquals(imageBytes, Files.readAllBytes(target));
    }

    /** 썸네일 확정이 실패해도 기존 파일을 건드리지 않고 이번 요청의 원본과 임시 파일만 정리한다. */
    @Test
    void failedThumbnailPublicationLeavesTheExistingFileUntouched(@TempDir Path tempDirectory) throws IOException {
        Path target = tempDirectory.resolve("sample");
        Path existingThumbnail = Files.writeString(tempDirectory.resolve("sample_thumb.jpg"), "existing fixture");
        MultipartFile file = imageMultipartFile();

        assertThrows(
                FileAlreadyExistsException.class,
                () -> FileUploadInfo.from(file, Map.of(), tempDirectory, target, 2, 2));

        assertEquals("existing fixture", Files.readString(existingThumbnail));
        try (Stream<Path> entries = Files.list(tempDirectory)) {
            assertEquals(List.of(existingThumbnail), entries.toList());
        }
    }

    /** 저장을 끝낸 뒤 입력 스트림 닫기에 실패해도 원래 예외와 두 산출물의 정리를 보장한다. */
    @Test
    void inputCloseFailureRemovesOnlyCompletedMultipartOutputs(@TempDir Path tempDirectory) throws IOException {
        Path target = tempDirectory.resolve("sample");
        Path thumbnail = tempDirectory.resolve("sample_thumb.jpg");
        MultipartFile file = imageMultipartFile();
        IOException failure = new IOException("controlled close failure");
        InputStream input = file.getInputStream();
        when(file.getInputStream()).thenReturn(new FilterInputStream(input) {
            @Override
            public void close() throws IOException {
                super.close();
                assertTrue(Files.isRegularFile(target));
                assertTrue(Files.isRegularFile(thumbnail));
                throw failure;
            }
        });

        assertSame(
                failure,
                assertThrows(
                        IOException.class, () -> FileUploadInfo.from(file, Map.of(), tempDirectory, target, 2, 2)));
        assertFalse(Files.exists(target));
        assertFalse(Files.exists(thumbnail));
    }

    /** 완료 식별자가 없거나 다르면 성공 응답을 만들지 않고, 유효한 결과도 컨트롤러에서 재삭제하지 않는다. */
    @Test
    void acceptsOnlyValidServiceCompletionWithoutDeletingAgain(@TempDir Path tempDirectory) throws IOException {
        // 대역은 실제 삭제 대신 완료만 알린다. 컨트롤러가 독자적인 두 번째 삭제를 하지 않는지 확인한다.
        Path existing = Files.writeString(tempDirectory.resolve("sample.txt"), "existing fixture");
        FileUploadService fileUploadService = mock(FileUploadService.class);
        String itemOid = "item-oid";
        when(fileUploadService.removeFile("mismatch"))
                .thenReturn(new FileInfo("file-oid", itemOid, "sample.txt", null, Map.of()));
        when(fileUploadService.removeFile(itemOid))
                .thenReturn(new FileInfo("file-oid", itemOid, "sample.txt", null, Map.of()));
        AbstractFileUploadController controller =
                new AbstractFileUploadController(fileUploadService, tempDirectory.toString(), 0, 0, 1024) {};
        HttpServletRequest request = mock(HttpServletRequest.class);

        assertThrows(IllegalStateException.class, () -> controller.removeFile("missing", request, null, null));
        assertThrows(IllegalStateException.class, () -> controller.removeFile("mismatch", request, null, null));
        ResponseEntity<Map<String, String>> success = controller.removeFile(itemOid, request, null, null);

        assertEquals(HttpStatus.OK, success.getStatusCode());
        assertEquals(Map.of("itemOid", itemOid), success.getBody());
        assertEquals("existing fixture", Files.readString(existing));
        verify(fileUploadService).removeFile(itemOid);
    }

    private static MultipartFile imageMultipartFile() throws IOException {
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(image, "png", output));
        byte[] bytes = output.toByteArray();
        MultipartFile file = multipartFile(bytes);
        when(file.getBytes()).thenReturn(bytes);
        when(file.getOriginalFilename()).thenReturn("sample.png");
        when(file.getContentType()).thenReturn("image/png");
        return file;
    }

    private static MultipartFile multipartFile(byte[] content) throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("sample.txt");
        when(file.getContentType()).thenReturn("text/plain");
        when(file.getSize()).thenReturn((long) content.length);
        when(file.getInputStream()).thenAnswer(invocation -> new ByteArrayInputStream(content));
        return file;
    }
}
