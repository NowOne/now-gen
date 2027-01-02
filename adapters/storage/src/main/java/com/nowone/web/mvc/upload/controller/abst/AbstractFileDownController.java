package com.nowone.web.mvc.upload.controller.abst;

import com.nowone.cm.action.CmActionRegistry;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileStreamAction;
import com.nowone.web.mvc.upload.FileSystemStorage;
import com.nowone.web.mvc.upload.FileUploadService;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Iterator;
import java.util.Optional;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

/**
 * 파일 Download 및 view 컨트로러
 */
public abstract class AbstractFileDownController {

    protected static final String X_CONTENT_TYPE_OPTIONS = "X-Content-Type-Options";
    private static final String THUMBNAIL_SUFFIX = "_thumb.jpg";

    protected final Path uploadPath;
    protected final FileUploadService fileUploadService;

    protected final CmActionRegistry<FileDownInfo, InputStream> cmActionRegistry;

    // 스트리밍 엔드포인트 포맷 (추후 경로 수정이 용이하도록 상수로 분리) "/api/files/stream/"
    protected final String streamingUrl;

    protected AbstractFileDownController(
            FileUploadService fileUploadService,
            CmActionRegistry<FileDownInfo, InputStream> cmActionRegistry,
            String path,
            String streamingUrl)
            throws IOException {
        this.fileUploadService = fileUploadService;

        this.uploadPath = Paths.get(path).toAbsolutePath().normalize();
        Files.createDirectories(uploadPath);

        this.cmActionRegistry = cmActionRegistry;

        this.streamingUrl = streamingUrl;
    }

    protected boolean isStreamingMedia(MediaType mediaType) {

        if (mediaType == null) {
            return false;
        }

        String type = mediaType.getType();
        return "video".equalsIgnoreCase(type) || "audio".equalsIgnoreCase(type);
    }

    protected boolean isPreviewMedia(MediaType mediaType) {

        if (mediaType == null) {
            return false;
        }

        if (MediaType.IMAGE_JPEG.includes(mediaType)
                || MediaType.IMAGE_PNG.includes(mediaType)
                || MediaType.IMAGE_GIF.includes(mediaType)
                || mediaType.getType().equalsIgnoreCase("image")) {
            return true;
        }

        return false;
    }

    protected MediaType resolveMediaType(String mimeType) {

        if (mimeType == null || mimeType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        try {
            return MediaType.parseMediaType(mimeType);
        } catch (IllegalArgumentException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    protected ContentDisposition getContentDisposition(String fileName, boolean isView) {

        if (isView) {
            return ContentDisposition.inline()
                    .filename(fileName, StandardCharsets.UTF_8)
                    .build();
        }

        return ContentDisposition.attachment()
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
    }

    protected FileStreamAction getStreamAction(String storageType) {

        if (storageType == null || storageType.isBlank()) {

            throw new IllegalArgumentException("storageType이 없습니다.");
        }

        FileStreamAction action = (FileStreamAction) cmActionRegistry.getAction(storageType);

        if (action == null) {
            throw new IllegalArgumentException("지원하지 않는 저장소입니다: " + storageType);
        }

        return action;
    }

    /**
     * 저장소 Root 경로 기준 하위 파일의 실체를 검증하고 안전한 Path 객체를 반환합니다.
     * (Path Traversal 방지, Symlink 탈출 방지, 읽기 권한 및 정규 파일 여부 검증)
     *
     * @param root Base 저장소 경로
     * @param storageKey 대상 파일 상대 경로 (또는 키)
     * @return 안전하게 검증된 실제 Path 객체
     * @throws IOException 경로 이탈, 파일 부재, 읽기 불가 등 예외 발생 시
     */
    protected Path resolveExistingFile(Path root, String storageKey) throws IOException {
        return new FileSystemStorage(root).requireFile(storageKey);
    }

    protected Path resolveLocalPath(FileDownInfo fileDownInfo) throws IOException {

        return resolveExistingFile(this.uploadPath, fileDownInfo.storageKey());
    }

    protected InputStream getInputStream(FileDownInfo fileDownInfo) throws IOException {
        String storageType = fileDownInfo.storageType();
        if ("LOCAL".equalsIgnoreCase(storageType)) {
            Path targetPath = resolveLocalPath(fileDownInfo);
            return Files.newInputStream(targetPath);
        }

        return getStreamAction(storageType).perform(fileDownInfo);
    }

    protected ResponseEntity<StreamingResponseBody> downloadFile(String fileId, boolean isView) throws IOException {
        return downloadFile(fileUploadService.getFileDownInfo(fileId), isView);
    }

    protected ResponseEntity<StreamingResponseBody> attachFile(String fileId, boolean isView) throws IOException {

        return downloadFile(fileUploadService.getAttachDownInfo(fileId), isView);
    }

    protected ResponseEntity<StreamingResponseBody> downloadFile(FileDownInfo fileDownInfo, boolean isView)
            throws IOException {

        StreamingResponseBody responseBody = outputStream -> {
            try (InputStream inputStream = getInputStream(fileDownInfo)) {

                StreamUtils.copy(inputStream, outputStream);
                outputStream.flush();
            }
        };

        // 서비스의 원본 메타데이터만으로는 인라인 제공을 승인할 수 없다.
        ContentDisposition contentDisposition = getContentDisposition(fileDownInfo.fileName(), false);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                .cacheControl(CacheControl.noCache())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(fileDownInfo.fileSize())
                .body(responseBody);
    }

    protected ResponseEntity<Resource> thumbnamilFile(String fileId) throws IOException {

        return thumbnailFile(fileUploadService.getFileDownInfo(fileId));
    }

    protected ResponseEntity<Resource> thumbnailFile(FileDownInfo fileDownInfo) throws IOException {
        Resource resource = resolveThumbnail(fileDownInfo)
                .<Resource>map(FileSystemResource::new)
                .orElseGet(() -> new ClassPathResource("static/images/no-image.jpg"));

        ContentDisposition contentDisposition = getContentDisposition(fileDownInfo.fileName(), true);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_JPEG)
                .contentLength(resource.contentLength())
                .body(resource);
    }

    /** 로컬 생성 규칙과 JPEG 헤더를 확인하고, 후보가 정상적으로 없을 때만 빈 값을 반환한다. */
    Optional<Path> resolveThumbnail(FileDownInfo fileDownInfo) throws IOException {
        if (fileDownInfo.thumbnailPath() == null) {
            return Optional.empty();
        }
        if (!"LOCAL".equalsIgnoreCase(fileDownInfo.storageType())) {
            throw new IOException("로컬 저장소에서 생성된 썸네일만 제공할 수 있습니다.");
        }
        Path original = FileSystemStorage.parseStoragePath(fileDownInfo.storageKey());
        Path thumbnail = FileSystemStorage.parseStoragePath(fileDownInfo.thumbnailPath());
        if (original.getRoot() != null || original.getFileName() == null || !original.equals(original.normalize())) {
            throw new IOException("썸네일의 원본 저장 키가 유효하지 않습니다.");
        }
        Path originalLocation = uploadPath.resolve(original).normalize();
        if (originalLocation.equals(uploadPath) || !originalLocation.startsWith(uploadPath)) {
            throw new IOException("썸네일의 원본 저장 키가 유효하지 않습니다.");
        }
        Path expected = original.resolveSibling(original.getFileName().toString() + THUMBNAIL_SUFFIX);
        if (!thumbnail.toString().equals(expected.toString())) {
            throw new IOException("원본과 연결된 썸네일 경로가 아닙니다.");
        }
        Optional<Path> target = new FileSystemStorage(uploadPath).findThumbnail(fileDownInfo.thumbnailPath());
        if (target.isPresent()) {
            verifyJpegHeader(target.orElseThrow());
        }
        return target;
    }

    private static void verifyJpegHeader(Path thumbnail) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(thumbnail.toFile())) {
            if (input != null) {
                Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
                while (readers.hasNext()) {
                    ImageReader imageReader = readers.next();
                    try {
                        if ("JPEG".equalsIgnoreCase(imageReader.getFormatName())) {
                            imageReader.setInput(input, true, true);
                            if (imageReader.getWidth(0) > 0 && imageReader.getHeight(0) > 0) {
                                return;
                            }
                        }
                    } finally {
                        imageReader.dispose();
                    }
                }
            }
        }
        throw new IOException("제공 가능한 JPEG 썸네일이 아닙니다.");
    }
}
