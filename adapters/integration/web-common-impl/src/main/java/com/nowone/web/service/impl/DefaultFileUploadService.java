package com.nowone.web.service.impl;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.service.FlmArtifactRemoval;
import com.nowone.flm.service.FlmFileInterService;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileScanner;
import com.nowone.web.mvc.upload.FileUploadInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service("defaultFileUploadService")
public class DefaultFileUploadService implements FileUploadService, FlmArtifactRemoval {

    public final FlmFileInterService flmFileInterService;
    private final LoggedInfoService loggedInfoService;
    private final Path uploadRoot;

    private final Optional<FileScanner> fileScanner;

    public DefaultFileUploadService(
            FlmFileInterService flmFileInterService, LoggedInfoService loggedInfoService, String uploadRoot) {
        this(flmFileInterService, loggedInfoService, uploadRoot, Optional.empty());
    }

    @Autowired
    public DefaultFileUploadService(
            FlmFileInterService flmFileInterService,
            LoggedInfoService loggedInfoService,
            @Value("${file.upload.path:./uploads}") String uploadRoot,
            Optional<FileScanner> fileScanner) {
        this.fileScanner = fileScanner;
        this.flmFileInterService = flmFileInterService;
        this.loggedInfoService = loggedInfoService;
        this.uploadRoot = Path.of(uploadRoot).toAbsolutePath().normalize();
    }

    @Override
    public FileInfo uploadFile(FileUploadInfo uploadInfo) {
        String folderOid = (String) uploadInfo.infoMap().get("folderOid");
        FlmFileItem.DTO item = uploadItem(uploadInfo);
        FlmFile.DTO saved = flmFileInterService.saveFile(folderOid, item, false);
        return new FileInfo(
                saved.getOid(),
                saved.getCurrentItemOid(),
                uploadInfo.targetPath().getFileName().toString(),
                uploadInfo,
                Map.of());
    }

    @Override
    public FileInfo removeFile(String itemOid) {
        CmUserInfo user = loggedInfoService.loginUser();
        return removeTemporaryItem(flmFileInterService.getAttachItem(itemOid), user);
    }

    @Override
    public FileInfo cancelAttach(String fileOid, String itemOid) {
        CmUserInfo user = loggedInfoService.loginUser();
        if (user == null
                || !validTemporaryId(fileOid)
                || !validTemporaryId(itemOid)
                || flmFileInterService.getFile(fileOid) != null) {
            throw new IllegalArgumentException("취소 가능한 임시 첨부 식별자가 아닙니다.");
        }
        FlmFileItem.DTO item = flmFileInterService.getAttachItem(itemOid);
        if (item == null) {
            // 존재하지 않는 ID도 비활성 항목으로 예약해 늦은 업로드가 살아나지 못하게 한다.
            item = flmFileInterService.saveAttach(FlmFileItem.DTO
                    .builder()
                    .oid(itemOid)
                    .fileOid(fileOid)
                    .compOid(user.getCompOid())
                    .insertUser(user.getOid())
                    .updateUser(user.getOid())
                    .versionNo(1)
                    .itemName("Cancelled temporary upload")
                    .fileSize(0L)
                    .sourceType(FlmConst.SourceType.UPLOAD)
                    .storageType(FlmConst.StorageType.LOCAL)
                    .storageKey(cancelledStorageKey(itemOid))
                    .uploadStatus(FlmConst.UploadStatus.FAILED)
                    .scanStatus(FlmConst.ScanStatus.SKIPPED)
                    .parseStatus(FlmConst.ParseStatus.SKIPPED)
                    .itemStatus(CmConst.ItemStatus.DISABLED)
                    .build());
        }
        if (item == null || !fileOid.equals(item.getFileOid()) || !itemOid.equals(item.getOid())) {
            throw new IllegalArgumentException("임시 첨부 그룹 또는 항목이 다릅니다.");
        }
        return removeTemporaryItem(item, user);
    }

    private FileInfo removeTemporaryItem(FlmFileItem.DTO item, CmUserInfo user) {
        if (item == null
                || user == null
                || !user.getOid().equals(item.getInsertUser())
                || !FlmConst.StorageType.LOCAL.equals(item.getStorageType())
                || flmFileInterService.getFile(item.getFileOid()) != null) {
            throw new IllegalArgumentException("삭제 가능한 임시 첨부 항목이 아닙니다.");
        }
        boolean marker = FlmConst.UploadStatus.FAILED.equals(item.getUploadStatus())
                && cancelledStorageKey(item.getOid()).equals(item.getStorageKey());
        try {
            if (!marker) {
                // 저장 대상이 모두 유효한지 메타데이터를 변경하기 전에 확인한다.
                resolveLocalArtifact(item.getStorageKey());
                if (item.getThumbnailPath() != null) {
                    resolveLocalArtifact(item.getThumbnailPath());
                }
            }
            if (CmConst.ItemStatus.ENABLED.equals(item.getItemStatus())) {
                // DB 실패 시 물리 파일은 그대로다. 비활성 행에는 재시도할 경로가 보존된다.
                FlmFileItem.DTO removed = flmFileInterService.removeAttach(item.toBuilder()
                        .updateUser(user.getOid())
                        .deleteUser(user.getOid())
                        .build());
                if (removed == null
                        || !item.getOid().equals(removed.getOid())
                        || !CmConst.ItemStatus.DISABLED.equals(removed.getItemStatus())) {
                    throw new IllegalStateException("임시 첨부 삭제 결과를 확인할 수 없습니다.");
                }
            } else if (!CmConst.ItemStatus.DISABLED.equals(item.getItemStatus())) {
                throw new IllegalArgumentException("삭제 가능한 임시 첨부 상태가 아닙니다.");
            }
            if (!marker) {
                deleteLocalArtifact(item.getStorageKey());
                if (item.getThumbnailPath() != null) {
                    deleteLocalArtifact(item.getThumbnailPath());
                }
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        return new FileInfo(item.getFileOid(), item.getOid(), item.getStorageKey(), null, Map.of());
    }

    private static boolean validTemporaryId(String oid) {
        return oid != null && oid.matches("[A-Za-z0-9_-]{1,50}");
    }

    private static String cancelledStorageKey(String itemOid) {
        return ".temporary-upload-cancelled/" + itemOid;
    }

    /** 저장소 범위를 벗어나거나 심볼릭 링크를 통한 삭제를 허용하지 않는다. */
    private Path resolveLocalArtifact(String storageKey) throws IOException {
        if (storageKey == null || storageKey.isBlank()) {
            throw new IOException("저장소 키가 없습니다.");
        }
        Path relative = Path.of(storageKey);
        if (relative.isAbsolute()) {
            throw new IOException("절대 저장소 경로는 허용되지 않습니다.");
        }
        Path root = uploadRoot.toRealPath();
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root) || target.equals(root)) {
            throw new IOException("허용되지 않은 파일 경로입니다.");
        }
        // 첫 삭제가 완료됐거나 재시도하는 중이면 없는 물리 파일은 이미 제거된 상태다.
        if (Files.notExists(target, LinkOption.NOFOLLOW_LINKS)) {
            return null;
        }
        if (Files.isSymbolicLink(target) || !target.toRealPath().startsWith(root) || !Files.isRegularFile(target)) {
            throw new IOException("허용되지 않은 파일입니다.");
        }
        return target;
    }

    @Override
    public void deleteExpired(FlmFileItem.DTO item) {
        if (!CmConst.ItemStatus.DISABLED.equals(item.getItemStatus())
                || !FlmConst.StorageType.LOCAL.equals(item.getStorageType())
                || !FlmConst.SourceType.UPLOAD.equals(item.getSourceType())
                || flmFileInterService.getFile(item.getFileOid()) != null) {
            throw new IllegalArgumentException("정리 대상 임시 업로드가 아닙니다.");
        }
        try {
            deleteLocalArtifact(item.getStorageKey());
            if (item.getThumbnailPath() != null) {
                deleteLocalArtifact(item.getThumbnailPath());
            }
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    private void deleteLocalArtifact(String storageKey) throws IOException {
        Path target = resolveLocalArtifact(storageKey);
        if (target != null) {
            Files.deleteIfExists(target);
        }
    }

    @Override
    public FileDownInfo getFileDownInfo(String fileOid) {
        FlmFile.DTO fileDTO = flmFileInterService.getFile(fileOid);
        requireDownloadable(fileDTO.getItem());

        return new FileDownInfo(
                fileOid,
                fileDTO.getFileName(),
                fileDTO.getFileExt(),
                fileDTO.getItem().getStorageType(),
                fileDTO.getItem().getStorageBucket(),
                fileDTO.getItem().getStorageKey(),
                fileDTO.getItem().getTextContent(),
                fileDTO.getThumbnailPath(),
                fileDTO.getContentType(),
                fileDTO.getFileSize());
    }

    @Override
    public FileDownInfo getAttachDownInfo(String itemOid) {
        FlmFileItem.DTO itemDTO = flmFileInterService.getAttachItem(itemOid);
        requireDownloadable(itemDTO);

        return new FileDownInfo(
                itemOid,
                itemDTO.getItemName(),
                itemDTO.getItemExt(),
                itemDTO.getStorageType(),
                itemDTO.getStorageBucket(),
                itemDTO.getStorageKey(),
                itemDTO.getTextContent(),
                itemDTO.getThumbnailPath(),
                itemDTO.getContentType(),
                itemDTO.getFileSize());
    }

    @Override
    public FileInfo uploadAttach(FileUploadInfo uploadInfo) {
        String tempId = (String) uploadInfo.infoMap().get("tempId");
        String fileOid = (String) uploadInfo.infoMap().get("fileOid");
        if (fileOid != null && flmFileInterService.getFile(fileOid) != null) {
            throw new IllegalArgumentException("일반 파일 식별자는 임시 첨부에 사용할 수 없습니다.");
        }
        if (tempId != null && !validTemporaryId(tempId)) {
            throw new IllegalArgumentException("임시 파일 식별자가 올바르지 않습니다.");
        }
        FlmFileItem.DTO item = uploadItem(uploadInfo).toBuilder()
                .oid(tempId)
                .versionNo(1)
                .parseStatus(FlmConst.ParseStatus.SKIPPED)
                .build();
        FlmFileItem.DTO saved = flmFileInterService.saveAttach(item);
        if (!item.getStorageKey().equals(saved.getStorageKey())) {
            try {
                // 이미 저장된 임시 ID의 재전송에서 새로 만든 파일만 정리한다.
                Files.deleteIfExists(uploadInfo.targetPath());
                if (uploadInfo.thumbnailPath() != null) {
                    Files.deleteIfExists(uploadInfo.thumbnailPath());
                }
            } catch (IOException failure) {
                throw new UncheckedIOException(failure);
            }
        }
        return new FileInfo(
                saved.getFileOid(),
                saved.getOid(),
                uploadInfo.targetPath().getFileName().toString(),
                uploadInfo,
                Map.of());
    }

    private void requireDownloadable(FlmFileItem.DTO item) {
        String result = FlmConst.ScanStatus.forUpload(item.getScanStatus());
        if (fileScanner.isPresent() && !FlmConst.ScanStatus.CLEAN.equals(result)) {
            throw new IllegalArgumentException("검사 완료된 파일만 조회할 수 있습니다.");
        }
    }

    private String inspect(Path file) {
        if (fileScanner.isEmpty()) return FlmConst.ScanStatus.SKIPPED;
        try (InputStream input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            FileScanner.Result result = fileScanner.get().inspect(input);
            if (result != FileScanner.Result.CLEAN) {
                throw new IllegalArgumentException(
                        result == FileScanner.Result.INFECTED ? "위험 파일을 등록할 수 없습니다." : "파일 검사 결과를 확인할 수 없습니다.");
            }
            return FlmConst.ScanStatus.CLEAN;
        } catch (IOException failure) {
            throw new UncheckedIOException("파일 검사 실패", failure);
        }
    }

    private FlmFileItem.DTO uploadItem(FileUploadInfo uploadInfo) {
        CmUserInfo user = loggedInfoService.loginUser();
        if (user == null) {
            throw new IllegalArgumentException("로그인 사용자 정보가 없습니다.");
        }
        Path uploadPath = uploadInfo.uploadPath();
        Path thumbnail = uploadInfo.thumbnailPath();
        return FlmFileItem.DTO
                .builder()
                .compOid(user.getCompOid())
                .insertUser(user.getOid())
                .updateUser(user.getOid())
                .fileOid((String) uploadInfo.infoMap().get("fileOid"))
                .storageKey(uploadPath.relativize(uploadInfo.targetPath()).toString())
                .thumbnailPath(
                        thumbnail == null
                                ? null
                                : uploadPath.relativize(thumbnail).toString())
                .itemName(uploadInfo.itemName())
                .itemExt(uploadInfo.itemExt())
                .contentType(uploadInfo.contentType())
                .scanStatus(inspect(uploadInfo.targetPath()))
                .fileHash(uploadInfo.checksumSha256())
                .fileSize(uploadInfo.fileSize())
                .imageWidth(uploadInfo.fileWidth())
                .imageHeight(uploadInfo.fileHeight())
                .sourceType(FlmConst.SourceType.UPLOAD)
                .itemStatus(CmConst.ItemStatus.ENABLED)
                .build();
    }
}
