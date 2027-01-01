package com.nowone.web.mvc.controller;

import com.nowone.cm.exception.CmException;
import com.nowone.cms.service.CmsStaffAccess;
import com.nowone.cms.service.CmsStaffFiles;
import com.nowone.cms.service.CmsStaffPosts;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileInfo;
import com.nowone.web.mvc.upload.FileUploadInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import com.nowone.web.mvc.upload.controller.abst.AbstractFileUploadController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** 직원 첨부는 업로드 시 작성 권한을, 다운로드 시 현재 게시본의 열람 권한을 확인한다. */
@RestController
@Profile("http-upload")
@ConditionalOnClass(name = "com.nowone.cms.service.CmsStaffFiles")
@RequestMapping("/staff/boards")
public class StaffFileController extends AbstractFileUploadController {
    private final CmsStaffAccess cmsStaffAccess;
    private final CmsStaffPosts cmsStaffPosts;
    private final StaffFileTransfer staffFileTransfer;

    public StaffFileController(
            FileUploadService uploads,
            CmsStaffAccess cmsStaffAccess,
            CmsStaffPosts cmsStaffPosts,
            StaffFileTransfer staffFileTransfer,
            @Value("${file.upload.path:./uploads}") String path,
            @Value("${file.upload.max-size:104857600}") long maxFileSize)
            throws IOException {
        super(uploads, path, 0, 0, maxFileSize);
        this.cmsStaffAccess = cmsStaffAccess;
        this.cmsStaffPosts = cmsStaffPosts;
        this.staffFileTransfer = staffFileTransfer;
    }

    @Override
    protected Map<String, Object> getParamMap(HttpServletRequest request) {
        // 기존 첨부 그룹과 항목 식별자를 클라이언트가 지정할 수 없다.
        return Map.of();
    }

    @Override
    protected FileInfo saveAttach(FileUploadInfo uploadInfo, HttpServletRequest request) {
        return staffFileTransfer.upload(uploadInfo, request.getParameter("board"));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CmsStaffFiles.Info> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("board") String board,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model)
            throws IOException {
        try {
            if (board.isBlank()
                    || !board.equals(request.getParameter("board"))
                    || request.getParameterValues("board").length != 1)
                return ResponseEntity.badRequest().build();
            cmsStaffAccess.requireCreate(board, CmsStaffAccess.Item.POST);
            String id = uploadAttach(file, request, response, model).getBody().get("fileOid");
            return ResponseEntity.status(201)
                    .cacheControl(CacheControl.noStore())
                    .body(new CmsStaffFiles.Info(id, file.getOriginalFilename()));
        } catch (CmException denied) {
            return ResponseEntity.status(403).build();
        } catch (IllegalArgumentException invalid) {
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/file")
    public ResponseEntity<FileSystemResource> download(
            @RequestParam("board") String board, @RequestParam("oid") String oid, @RequestParam("file") String file) {
        try {
            CmsStaffPosts.Post post = cmsStaffPosts.get(board, oid);
            FileDownInfo info =
                    post != null && file.equals(post.fileOid()) ? staffFileTransfer.file(board, oid, file) : null;
            if (info != null) {
                Path original = resolveExistingFile(uploadPath, info.storageKey());
                return ResponseEntity.ok()
                        .cacheControl(CacheControl.noStore())
                        .contentType(MediaType.APPLICATION_OCTET_STREAM)
                        .header(
                                "Content-Disposition",
                                ContentDisposition.attachment()
                                        .filename(info.fileName(), StandardCharsets.UTF_8)
                                        .build()
                                        .toString())
                        .header("X-Content-Type-Options", "nosniff")
                        .header("X-Robots-Tag", "noindex, noarchive")
                        .header("Content-Security-Policy", "default-src 'none'; sandbox")
                        .body(new FileSystemResource(original));
            }
        } catch (CmException | IllegalArgumentException | IOException denied) {
            // 파일 존재 여부와 저장 경로를 노출하지 않는다.
        }
        return ResponseEntity.status(404).cacheControl(CacheControl.noStore()).build();
    }
}
