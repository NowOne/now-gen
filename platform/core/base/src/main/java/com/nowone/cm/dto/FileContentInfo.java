package com.nowone.cm.dto;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * 파일 콘텐츠의 저장 결과.
 *
 * <p>
 * MultipartFile, Connector, S3, Google Drive 등 파일의 출처와 관계없이
 * InputStream으로 전달된 콘텐츠를 동일한 방식으로 저장하기 위한
 * 공통 클래스이다.
 * </p>
 *
 * <p>
 * 대용량 파일을 고려하여 InputStream 전체를 메모리에 적재하지 않고
 * targetPath에 스트리밍 방식으로 저장한다.
 * </p>
 *
 * <p>
 * 주요 역할:
 * </p>
 *
 * <ul>
 *     <li>InputStream을 임시 파일에 스트리밍 저장</li>
 *     <li>저장과 동시에 실제 파일 크기 계산</li>
 *     <li>저장과 동시에 SHA-256 계산</li>
 *     <li>저장 완료 후 targetPath로 이동</li>
 *     <li>파일 확장자와 Content-Type 정규화 (Content-Type은 클라이언트 제공 값 우선)</li>
 * </ul>
 *
 * <p>
 * 저장 경계의 검증기가 아니며 파일명 안전성, 경로의 루트 격리, 확장자나 MIME 허용목록을 보장하지 않는다.
 * 저장 크기 상한 미지정 시 기본값은 100MB(104857600바이트)이며, 상한을 해제하는 값은 없다.
 * 명시적인 상한은 양수여야 하며, 웹 업로드 계층은 설정에서 읽은 상한을 전달한다.
 * 이미지 분석, Thumbnail, Preview 생성은 담당하지 않는다.
 * </p>
 *
 * <p>
 * InputStream은 필드로 보관하지 않는다.
 * Stream의 close 책임은 호출자에게 있다.
 * </p>
 */
public class FileContentInfo {

    /** 파일 저장의 기본 상한(100MB, 104857600바이트). 상한을 해제하는 값은 없다. */
    public static final long DEFAULT_MAX_FILE_SIZE = 104857600L;

    private static final int COPY_BUFFER_SIZE = 8192;

    private final String itemName;

    private final String itemExt;

    private final String contentType;

    private final long fileSize;

    private final String checksumSha256;

    private final Path uploadPath;

    private final Path targetPath;

    private final Map<String, Object> infoMap;

    protected FileContentInfo(
            String itemName,
            String itemExt,
            String contentType,
            long fileSize,
            String checksumSha256,
            Path uploadPath,
            Path targetPath,
            Map<String, Object> infoMap) {

        this.itemName = Objects.requireNonNull(itemName, "itemName");

        this.itemExt = normalizeExtension(itemExt);

        this.contentType = normalizeContentType(contentType);

        this.fileSize = fileSize;

        this.checksumSha256 = checksumSha256;

        this.uploadPath = uploadPath;

        this.targetPath = Objects.requireNonNull(targetPath, "targetPath");

        this.infoMap = infoMap == null ? Collections.emptyMap() : Collections.unmodifiableMap(new HashMap<>(infoMap));
    }

    /** 예상 크기는 검사하지 않고 기본 상한(100MB)으로 저장한다. */
    public static FileContentInfo from(
            InputStream input,
            String itemName,
            String contentType,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath)
            throws IOException {

        return from(input, itemName, contentType, -1L, infoMap, uploadPath, targetPath);
    }

    /** 예상 크기를 선택적으로 검사하며 기본 상한(100MB)으로 저장한다. */
    public static FileContentInfo from(
            InputStream input,
            String itemName,
            String contentType,
            long sourceFileSize,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath)
            throws IOException {

        return from(
                input, itemName, contentType, sourceFileSize, DEFAULT_MAX_FILE_SIZE, infoMap, uploadPath, targetPath);
    }

    /**
     * 입력을 저장하고 저장 결과를 반환한다. 크기 상한을 초과하면 복사를 중단하고 임시 파일을 정리한다.
     *
     * @param input 호출자가 관리하는 입력 스트림
     * @param itemName 원본 파일명
     * @param contentType 클라이언트가 제공한 Content-Type
     * @param sourceFileSize 기대 크기(바이트). 음수이면 일치 여부를 검사하지 않는다.
     * @param maxFileSize 최대 허용 크기(바이트, 상한 포함). 양수여야 하며 상한을 해제하는 값은 없다.
     * @param infoMap 부가 정보
     * @param uploadPath 결과에 기록할 업로드 경로
     * @param targetPath 실제 저장할 경로
     * @return 저장 결과
     * @throws IllegalArgumentException 크기 상한이 0 이하이거나 원본 파일명이 비어 있는 경우
     * @throws IOException 저장에 실패하거나 크기 검사를 통과하지 못한 경우. 상한 초과 시 상한과 중단 시점까지 읽은 크기를 포함한다.
     */
    public static FileContentInfo from(
            InputStream input,
            String itemName,
            String contentType,
            long sourceFileSize,
            long maxFileSize,
            Map<String, Object> infoMap,
            Path uploadPath,
            Path targetPath)
            throws IOException {

        Objects.requireNonNull(input, "input");

        validateItemName(itemName);

        Objects.requireNonNull(targetPath, "targetPath");

        String itemExt = resolveExtension(itemName);

        /*
         * 먼저 파일을 안전하게 저장한다.
         */
        StoreResult storeResult = store(input, targetPath, sourceFileSize, maxFileSize);

        /*
         * targetPath가 실제 존재하는 상태에서 Content-Type을 확인한다.
         */
        String resolvedContentType = resolveContentType(contentType, targetPath);

        return new FileContentInfo(
                itemName,
                itemExt,
                resolvedContentType,
                storeResult.fileSize(),
                storeResult.checksumSha256(),
                uploadPath,
                targetPath,
                infoMap);
    }

    /**
     * 기본 상한(100MB)으로 임시 파일에 저장한 후 targetPath로 이동한다.
     */
    protected static StoreResult store(InputStream input, Path targetPath, long sourceFileSize) throws IOException {
        return store(input, targetPath, sourceFileSize, DEFAULT_MAX_FILE_SIZE);
    }

    /**
     * 명시적인 상한을 적용해 임시 파일에 저장한 후 targetPath로 이동한다.
     *
     * @throws IllegalArgumentException 크기 상한이 0 이하인 경우
     */
    protected static StoreResult store(InputStream input, Path targetPath, long sourceFileSize, long maxFileSize)
            throws IOException {

        if (maxFileSize <= 0L) {
            throw new IllegalArgumentException("maxFileSize must be positive: " + maxFileSize);
        }

        Path absoluteTarget = targetPath.toAbsolutePath().normalize();

        Path parent = absoluteTarget.getParent();

        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path tempPath = createTempPath(parent);

        MessageDigest digest = createSha256Digest();

        long fileSize;

        try {

            fileSize = copyWithLimit(input, tempPath, digest, maxFileSize);

            validateFileSize(sourceFileSize, fileSize);

            moveToTarget(tempPath, absoluteTarget);

        } catch (IOException | RuntimeException e) {
            deleteTempFile(tempPath, e);
            throw e;
        }

        String checksum = HexFormat.of().formatHex(digest.digest());

        return new StoreResult(fileSize, checksum);
    }

    /** 예상 크기는 검사하지 않고 기본 상한(100MB)으로 저장한다. */
    protected static StoreResult store(InputStream input, Path targetPath) throws IOException {

        return store(input, targetPath, -1L);
    }

    private static long copyWithLimit(InputStream input, Path tempPath, MessageDigest digest, long maxFileSize)
            throws IOException {
        byte[] buffer = new byte[COPY_BUFFER_SIZE];
        long fileSize = 0;
        try (DigestOutputStream output = new DigestOutputStream(Files.newOutputStream(tempPath), digest)) {
            while (true) {
                long remaining = maxFileSize - fileSize;
                // 상한을 초과하는 첫 바이트까지만 읽고, 초과분이 든 버퍼는 쓰지 않는다.
                int readLimit = remaining < buffer.length ? (int) remaining + 1 : buffer.length;
                int read = input.read(buffer, 0, readLimit);
                if (read == -1) {
                    return fileSize;
                }
                if (read > remaining) {
                    String actualSize = Long.toUnsignedString(fileSize + read);
                    throw new IOException("File size limit exceeded. limit=" + maxFileSize + ", actual=" + actualSize);
                }
                output.write(buffer, 0, read);
                fileSize += read;
            }
        }
    }

    /** 임시 파일 정리 실패가 원래 저장 예외를 덮어쓰지 않도록 suppressed exception으로 보존한다. */
    protected static void deleteTempFile(Path tempPath, Throwable originalFailure) {
        try {
            Files.deleteIfExists(tempPath);
        } catch (IOException | RuntimeException cleanupFailure) {
            originalFailure.addSuppressed(cleanupFailure);
        }
    }

    /**
     * targetPath와 동일한 디렉터리에 임시 파일을 생성한다.
     */
    protected static Path createTempPath(Path parent) throws IOException {

        if (parent != null) {

            return Files.createTempFile(parent, ".upload-", ".tmp");
        }

        return Files.createTempFile(".upload-", ".tmp");
    }

    /**
     * 검증된 임시 파일을 최종 위치로 이동한다.
     */
    protected static void moveToTarget(Path source, Path target) throws IOException {

        try {

            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);

        } catch (AtomicMoveNotSupportedException e) {

            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    protected static void validateFileSize(long sourceFileSize, long actualFileSize) throws IOException {

        if (sourceFileSize < 0L) {
            return;
        }

        if (sourceFileSize == actualFileSize) {
            return;
        }

        throw new IOException("File size mismatch. expected=" + sourceFileSize + ", actual=" + actualFileSize);
    }

    protected static String resolveContentType(String contentType, Path path) throws IOException {

        if (contentType != null && !contentType.isBlank()) {

            return normalizeContentType(contentType);
        }

        String detected = Files.probeContentType(path);

        return normalizeContentType(detected);
    }

    protected static String resolveExtension(String itemName) {

        if (itemName == null) {
            return null;
        }

        int index = itemName.lastIndexOf('.');

        if (index < 0 || index == itemName.length() - 1) {

            return null;
        }

        return normalizeExtension(itemName.substring(index + 1));
    }

    protected static String normalizeExtension(String extension) {

        if (extension == null || extension.isBlank()) {

            return null;
        }

        String value = extension.trim();

        if (value.startsWith(".")) {
            value = value.substring(1);
        }

        return value.toLowerCase(Locale.ROOT);
    }

    protected static String normalizeContentType(String contentType) {

        if (contentType == null || contentType.isBlank()) {

            return null;
        }

        return contentType.trim().toLowerCase(Locale.ROOT);
    }

    protected static void validateItemName(String itemName) {

        if (itemName == null || itemName.isBlank()) {

            throw new IllegalArgumentException("itemName is required");
        }
    }

    protected static MessageDigest createSha256Digest() {

        try {

            return MessageDigest.getInstance("SHA-256");

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException("SHA-256 is not supported", e);
        }
    }

    public String itemName() {
        return itemName;
    }

    public String itemExt() {
        return itemExt;
    }

    public String contentType() {
        return contentType;
    }

    public long fileSize() {
        return fileSize;
    }

    public String checksumSha256() {
        return checksumSha256;
    }

    public Path uploadPath() {
        return uploadPath;
    }

    public Path targetPath() {
        return targetPath;
    }

    public Map<String, Object> infoMap() {
        return infoMap;
    }

    protected record StoreResult(long fileSize, String checksumSha256) {}
}
