package com.nowone.web.mvc.upload;

import com.nowone.cm.dto.FileContentInfo;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

/**
 * MultipartFile 기반 파일 업로드 정보.
 *
 * <p>
 * 파일의 물리 저장은 FileContentInfo가 담당하고,
 * 웹 업로드에 필요한 이미지 분석 및 Thumbnail 처리는
 * FileUploadInfo가 담당한다.
 * </p>
 */
public class FileUploadInfo extends FileContentInfo {

    /**
     * Thumbnail 생성을 허용하는 최대 원본 pixel 수.
     *
     * <p>
     * 압축 파일 크기는 작더라도 해상도가 매우 큰 이미지는
     * 디코딩 과정에서 많은 메모리를 사용할 수 있으므로 제한한다.
     * </p>
     */
    private static final long MAX_THUMBNAIL_PIXELS = 16_000_000L;

    private static final long MAX_OUTPUT_PIXELS = 1_000_000L;

    private final MultipartFile multipartFile;

    private final Integer fileWidth;

    private final Integer fileHeight;

    private final String previewStatus;

    private final Path thumbnailPath;

    protected FileUploadInfo(
            MultipartFile multipartFile,
            String itemName,
            String itemExt,
            String contentType,
            long fileSize,
            String checksumSha256,
            Path uploadPath,
            Path targetPath,
            Map<String, Object> infoMap,
            Integer fileWidth,
            Integer fileHeight,
            String previewStatus,
            Path thumbnailPath) {

        super(itemName, itemExt, contentType, fileSize, checksumSha256, uploadPath, targetPath, infoMap);

        this.multipartFile = multipartFile;

        this.fileWidth = fileWidth;

        this.fileHeight = fileHeight;

        this.previewStatus = previewStatus;

        this.thumbnailPath = thumbnailPath;
    }

    public static FileUploadInfo from(
            MultipartFile multipartFile,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        return from(
                multipartFile, infoMap, uploadPath, targetPath, thumbnailWidth, thumbnailHeight, DEFAULT_MAX_FILE_SIZE);
    }

    /** 원본 파일명과 Content-Type으로 저장하며 지정된 바이트 상한을 적용한다. */
    public static FileUploadInfo from(
            MultipartFile multipartFile,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight,
            long maxFileSize)
            throws IOException {

        Objects.requireNonNull(multipartFile, "multipartFile");

        return from(
                multipartFile,
                multipartFile.getOriginalFilename(),
                infoMap,
                uploadPath,
                targetPath,
                thumbnailWidth,
                thumbnailHeight,
                maxFileSize);
    }

    public static FileUploadInfo from(
            MultipartFile multipartFile,
            String itemName,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        return from(
                multipartFile,
                itemName,
                infoMap,
                uploadPath,
                targetPath,
                thumbnailWidth,
                thumbnailHeight,
                DEFAULT_MAX_FILE_SIZE);
    }

    /** 지정된 파일명과 바이트 상한으로 저장하고 Content-Type은 multipart 값에서 가져온다. */
    public static FileUploadInfo from(
            MultipartFile multipartFile,
            String itemName,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight,
            long maxFileSize)
            throws IOException {

        Objects.requireNonNull(multipartFile, "multipartFile");

        return from(
                multipartFile,
                itemName,
                multipartFile.getContentType(),
                infoMap,
                uploadPath,
                targetPath,
                thumbnailWidth,
                thumbnailHeight,
                maxFileSize);
    }

    public static FileUploadInfo from(
            MultipartFile multipartFile,
            String itemName,
            String contentType,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        return from(
                multipartFile,
                itemName,
                contentType,
                infoMap,
                uploadPath,
                targetPath,
                thumbnailWidth,
                thumbnailHeight,
                DEFAULT_MAX_FILE_SIZE);
    }

    /** 지정된 파일명, Content-Type, 바이트 상한으로 저장한다. */
    public static FileUploadInfo from(
            MultipartFile multipartFile,
            String itemName,
            String contentType,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight,
            long maxFileSize)
            throws IOException {

        Objects.requireNonNull(multipartFile, "multipartFile");
        // 웹 저장에서는 원본 이동이 끝난 뒤 MIME 탐지가 수행될 여지를 없앤다.
        String storedContentType =
                contentType == null || contentType.isBlank() ? MediaType.APPLICATION_OCTET_STREAM_VALUE : contentType;
        FileUploadInfo uploadInfo = null;
        try (InputStream input = multipartFile.getInputStream()) {
            uploadInfo = from(
                    input,
                    multipartFile,
                    itemName,
                    storedContentType,
                    multipartFile.getSize(),
                    maxFileSize,
                    infoMap,
                    uploadPath,
                    targetPath,
                    thumbnailWidth,
                    thumbnailHeight);
        } catch (IOException | RuntimeException failure) {
            // 스트림 닫기 실패도 이미 완성된 요청 산출물만 보상 정리한다.
            if (uploadInfo != null) {
                deleteArtifact(uploadInfo.thumbnailPath(), failure);
                deleteArtifact(uploadInfo.targetPath(), failure);
            }
            throw failure;
        }
        return uploadInfo;
    }

    /**
     * Connector 등에서 FileUploadInfo가 필요한 경우 사용할 수 있다.
     *
     * <p>
     * 일반 Connector 저장에는 FileContentInfo 사용을 권장한다.
     * </p>
     */
    public static FileUploadInfo from(
            InputStream input,
            String itemName,
            String contentType,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        return from(
                input, itemName, contentType, -1L, infoMap, uploadPath, targetPath, thumbnailWidth, thumbnailHeight);
    }

    public static FileUploadInfo from(
            InputStream input,
            String itemName,
            String contentType,
            long fileSize,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        return from(
                input,
                itemName,
                contentType,
                fileSize,
                DEFAULT_MAX_FILE_SIZE,
                infoMap,
                uploadPath,
                targetPath,
                thumbnailWidth,
                thumbnailHeight);
    }

    /** 지정된 바이트 상한으로 저장한다. 예상 크기가 음수이면 크기 일치 여부를 검사하지 않는다. */
    public static FileUploadInfo from(
            InputStream input,
            String itemName,
            String contentType,
            long fileSize,
            long maxFileSize,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        return from(
                input,
                null,
                itemName,
                contentType,
                fileSize,
                maxFileSize,
                infoMap,
                uploadPath,
                targetPath,
                thumbnailWidth,
                thumbnailHeight);
    }

    /**
     * 공통 생성 처리.
     *
     * <p>
     * 1. FileContentInfo가 원본 파일을 저장한다.
     * 2. 저장 완료 후 이미지 정보를 읽는다.
     * 3. 필요한 경우 Thumbnail을 생성한다.
     * </p>
     */
    private static FileUploadInfo from(
            InputStream input,
            MultipartFile multipartFile,
            String itemName,
            String contentType,
            long sourceFileSize,
            long maxFileSize,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath,
            int thumbnailWidth,
            int thumbnailHeight)
            throws IOException {

        FileContentInfo content = FileContentInfo.from(
                input, itemName, contentType, sourceFileSize, maxFileSize, infoMap, uploadPath, targetPath);

        // 공통 저장이 성공을 반환한 뒤에만 원본을 이번 호출이 생성한 결과로 취급한다.
        Path thumbnailPath = null;
        try {
            ImageInfo imageInfo = readImageInfo(content.targetPath(), content.contentType());
            try {
                thumbnailPath = createThumbnail(
                        content.targetPath(), imageInfo, thumbnailWidth, thumbnailHeight, multipartFile == null);
            } catch (IOException | RuntimeException failure) {
                if (multipartFile != null) {
                    throw failure;
                }
                // 독립 InputStream 사용자는 썸네일 생성 실패에도 원본을 유지하는 기존 계약을 따른다.
            }
            String previewStatus = resolvePreviewStatus(imageInfo, thumbnailPath);
            return new FileUploadInfo(
                    multipartFile,
                    content.itemName(),
                    content.itemExt(),
                    content.contentType(),
                    content.fileSize(),
                    content.checksumSha256(),
                    content.uploadPath(),
                    content.targetPath(),
                    content.infoMap(),
                    imageInfo.width(),
                    imageInfo.height(),
                    previewStatus,
                    thumbnailPath);
        } catch (IOException | RuntimeException failure) {
            // 독립 스트림의 저장 위치는 호출자가 관리하며, 기존 동작대로 오류만 전파한다.
            if (multipartFile != null) {
                deleteArtifact(thumbnailPath, failure);
                deleteArtifact(content.targetPath(), failure);
            }
            throw failure;
        }
    }

    /**
     * 이미지 전체를 BufferedImage로 디코딩하지 않고
     * ImageReader를 이용하여 기본 정보만 확인한다.
     */
    private static ImageInfo readImageInfo(Path path, String contentType) throws IOException {

        if (contentType == null || !contentType.startsWith("image/")) {

            return ImageInfo.EMPTY;
        }

        try (ImageInputStream imageInput = ImageIO.createImageInputStream(path.toFile())) {

            if (imageInput == null) {
                return ImageInfo.EMPTY;
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {
                return ImageInfo.EMPTY;
            }

            ImageReader reader = readers.next();

            try {

                reader.setInput(imageInput, true, true);

                int width = reader.getWidth(0);

                int height = reader.getHeight(0);

                return new ImageInfo(width, height, width > 0 && height > 0);

            } finally {

                reader.dispose();
            }
        }
    }

    /**
     * Thumbnail을 생성한다.
     */
    private static Path createThumbnail(
            Path sourcePath, ImageInfo imageInfo, int thumbnailWidth, int thumbnailHeight, boolean replaceExisting)
            throws IOException {

        if (sourcePath == null || imageInfo == null || !imageInfo.isSupported()) {

            return null;
        }

        if (thumbnailWidth <= 0 || thumbnailHeight <= 0) {

            return null;
        }

        long sourcePixels = (long) imageInfo.width() * imageInfo.height();
        long outputPixels = (long) thumbnailWidth * thumbnailHeight;

        if (sourcePixels > MAX_THUMBNAIL_PIXELS || outputPixels > MAX_OUTPUT_PIXELS) {
            return null;
        }

        Path absoluteSource = sourcePath.toAbsolutePath().normalize();

        Path parentPath = absoluteSource.getParent();

        if (parentPath == null) {
            return null;
        }

        /*
         * 원본보다 큰 Thumbnail을 만들지 않는다.
         */
        int width = Math.min(thumbnailWidth, imageInfo.width());

        int height = Math.min(thumbnailHeight, imageInfo.height());

        if (width <= 0 || height <= 0) {

            return null;
        }

        String thumbName = absoluteSource.getFileName().toString() + "_thumb.jpg";

        Path thumbnailPath = parentPath.resolve(thumbName).normalize();
        Path temporaryThumbnail = Files.createTempFile(parentPath, ".thumbnail-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temporaryThumbnail)) {
                Thumbnails.of(absoluteSource.toFile())
                        .size(width, height)
                        .imageType(BufferedImage.TYPE_INT_RGB)
                        .outputFormat("jpg")
                        .keepAspectRatio(true)
                        .toOutputStream(output);
            }
            // 독립 호출은 썸네일 교체를 허용한다. 웹 업로드는 해당 요청의 새 산출물만 확정한다.
            if (replaceExisting) {
                Files.move(temporaryThumbnail, thumbnailPath, StandardCopyOption.REPLACE_EXISTING);
            } else {
                Files.move(temporaryThumbnail, thumbnailPath);
            }
            return thumbnailPath;
        } catch (IOException | RuntimeException failure) {
            // 확정에 실패하면 소유가 증명된 임시 파일만 지운다.
            deleteArtifact(temporaryThumbnail, failure);
            throw failure;
        }
    }

    private static String resolvePreviewStatus(ImageInfo imageInfo, Path thumbnailPath) {

        if (imageInfo != null && imageInfo.isSupported()) {

            return "READY";
        }

        if (thumbnailPath != null) {
            return "READY";
        }

        return "NONE";
    }

    private static void deleteArtifact(Path path, Exception failure) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException | RuntimeException cleanupFailure) {
            if (cleanupFailure != failure) {
                failure.addSuppressed(cleanupFailure);
            }
        }
    }

    public MultipartFile multipartFile() {
        return multipartFile;
    }

    public Integer fileWidth() {
        return fileWidth;
    }

    public Integer fileHeight() {
        return fileHeight;
    }

    public String previewStatus() {
        return previewStatus;
    }

    public Path thumbnailPath() {
        return thumbnailPath;
    }

    private record ImageInfo(Integer width, Integer height, boolean supported) {

        private static final ImageInfo EMPTY = new ImageInfo(null, null, false);

        private boolean isSupported() {
            return supported && width != null && height != null;
        }
    }
}
