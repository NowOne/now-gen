package com.nowone.web.mvc.upload.controller.abst;

import com.nowone.cm.dto.FileContentInfo;
import com.nowone.cm.util.DirectoryUtil;
import com.nowone.cm.util.UuidUtil;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileUploadInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.multipart.MultipartFile;

/**
 * 파일 업로드 컨트로러
 */
public abstract class AbstractFileUploadController {

    protected final Path uploadPath;

    protected final FileUploadService fileUploadService;

    protected final int thumbnailWidth;
    protected final int thumbnailHeight;

    private final long maxFileSize;

    public AbstractFileUploadController(
            FileUploadService fileUploadService, String path, int thumbnailWidth, int thumbnailHeight)
            throws IOException {
        this(fileUploadService, path, thumbnailWidth, thumbnailHeight, FileContentInfo.DEFAULT_MAX_FILE_SIZE);
    }

    /** 일반 업로드와 첨부 파일 저장에 같은 바이트 상한을 적용한다. */
    public AbstractFileUploadController(
            FileUploadService fileUploadService, String path, int thumbnailWidth, int thumbnailHeight, long maxFileSize)
            throws IOException {
        this.fileUploadService = fileUploadService;

        uploadPath = Paths.get(path).toAbsolutePath().normalize();

        Files.createDirectories(uploadPath);

        this.thumbnailWidth = thumbnailWidth;
        this.thumbnailHeight = thumbnailHeight;
        this.maxFileSize = maxFileSize;
    }

    protected FileInfo saveUpload(FileUploadInfo uploadInfo, HttpServletRequest request) {

        return fileUploadService.uploadFile(uploadInfo);
    }

    protected FileInfo saveAttach(FileUploadInfo uploadInfo, HttpServletRequest request) {

        return fileUploadService.uploadAttach(uploadInfo);
    }

    protected Path resolveExistingFile(Path root, String storageKey) throws IOException {
        Path realRoot = root.toRealPath();
        Path candidate = realRoot.resolve(storageKey).normalize();
        if (!candidate.startsWith(realRoot)) {
            throw new IOException("허용되지 않은 파일 경로입니다.");
        }
        Path realFile = candidate.toRealPath();
        if (!realFile.startsWith(realRoot) || !Files.isRegularFile(realFile)) {
            throw new IOException("허용되지 않은 파일입니다.");
        }
        return realFile;
    }

    protected void removeItem(String itemOid, HttpServletRequest request) {
        String fileOid = request == null ? null : request.getParameter("fileOid");
        FileInfo fileInfo = fileOid == null
                ? fileUploadService.removeFile(itemOid)
                : fileUploadService.cancelAttach(fileOid, itemOid);
        if (fileInfo == null || !itemOid.equals(fileInfo.itemOid())) {
            throw new IllegalStateException("서비스가 유효한 삭제 완료 결과를 반환하지 않았습니다.");
        }
    }

    protected ResponseEntity<Map<String, String>> removeFile(
            String itemOid, HttpServletRequest request, HttpServletResponse response, Model model) throws IOException {

        removeItem(itemOid, request);

        Map<String, String> returnMap = new HashMap<>();
        returnMap.put("itemOid", itemOid);

        return ResponseEntity.status(HttpStatus.OK).body(returnMap);
    }

    protected Map<String, Object> getParamMap(HttpServletRequest request) {
        Map<String, Object> paramMap = new HashMap<>();
        Map<String, String[]> requestMap = request.getParameterMap();

        for (Map.Entry<String, String[]> entry : requestMap.entrySet()) {
            String key = entry.getKey();
            String[] values = entry.getValue();

            if (values != null && values.length > 0) {
                String value = values[0];

                // null이 아니고, 공백을 제외한 실제 문자열이 존재하는 경우에만 Map에 추가
                if (value != null && !value.trim().isEmpty()) { // trim() 후 빈값 제외
                    paramMap.put(key, value.trim());
                }
            }
        }

        return paramMap;
    }

    protected ResponseEntity<Map<String, String>> uploadFile(
            MultipartFile file, HttpServletRequest request, HttpServletResponse response, Model model)
            throws IOException {

        String storedFilename = UuidUtil.v4ToBase64Url();

        Path targetPath =
                DirectoryUtil.createDateDir(uploadPath).resolve(storedFilename).normalize();

        Map<String, Object> paramMap = getParamMap(request);

        FileUploadInfo uploadInfo = FileUploadInfo.from(
                file, paramMap, uploadPath, targetPath, thumbnailWidth, thumbnailHeight, maxFileSize);

        try {
            return uploadResponse(saveUpload(uploadInfo, request));
        } catch (RuntimeException failure) {
            deleteArtifacts(uploadInfo, failure);
            throw failure;
        }
    }

    protected ResponseEntity<Map<String, String>> uploadAttach(
            MultipartFile file, HttpServletRequest request, HttpServletResponse response, Model model)
            throws IOException {

        String storedFilename = UuidUtil.v4ToBase64Url();

        Path targetPath = uploadPath.resolve(storedFilename).normalize();

        Map<String, Object> paramMap = getParamMap(request);

        FileUploadInfo uploadInfo = FileUploadInfo.from(
                file, paramMap, uploadPath, targetPath, thumbnailWidth, thumbnailHeight, maxFileSize);

        try {
            return uploadResponse(saveAttach(uploadInfo, request));
        } catch (RuntimeException failure) {
            deleteArtifacts(uploadInfo, failure);
            throw failure;
        }
    }

    private static ResponseEntity<Map<String, String>> uploadResponse(FileInfo fileInfo) {
        if (fileInfo == null || fileInfo.fileOid() == null || fileInfo.fileOid().isBlank()) {
            throw new IllegalStateException("서비스가 유효한 저장 완료 결과를 반환하지 않았습니다.");
        }
        Map<String, String> identifiers = new HashMap<>();
        identifiers.put("fileOid", fileInfo.fileOid());
        if (fileInfo.itemOid() != null && !fileInfo.itemOid().isBlank()) {
            identifiers.put("itemOid", fileInfo.itemOid());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(identifiers);
    }

    private static void deleteArtifacts(FileUploadInfo uploadInfo, RuntimeException failure) {
        for (Path artifact : new Path[] {uploadInfo.thumbnailPath(), uploadInfo.targetPath()}) {
            if (artifact == null) {
                continue;
            }

            try {
                Files.deleteIfExists(artifact);
            } catch (IOException | RuntimeException cleanupFailure) {
                if (cleanupFailure != failure) {
                    failure.addSuppressed(cleanupFailure);
                }
            }
        }
    }
}
