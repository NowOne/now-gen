package com.nowone.web.mvc.upload.controller;

import com.nowone.cm.action.CmActionRegistry;
import com.nowone.web.mvc.upload.DocumentConverter;
import com.nowone.web.mvc.upload.FileAccessChecker;
import com.nowone.web.mvc.upload.FileDownInfo;
import com.nowone.web.mvc.upload.FileUploadService;
import com.nowone.web.mvc.upload.controller.abst.AbstractFileStreamController;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@Profile("http-upload") // 'http-upload' 프로필이 활성화될 때만 이 컨트롤러와 API가 등록됨
public class DefaultFileDownloadController extends AbstractFileStreamController {

    private final FileAccessChecker fileAccessChecker;
    private final Optional<DocumentConverter> converter;

    public record Attachment(String itemOid, String name, long size) {}

    public record InternalLink(String path) {}

    public DefaultFileDownloadController(
            FileUploadService fileUploadService,
            FileAccessChecker fileAccessChecker,
            CmActionRegistry<FileDownInfo, InputStream> cmActionRegistry,
            @Value("${file.upload.path:./uploads}") String path)
            throws IOException {

        this(fileUploadService, fileAccessChecker, cmActionRegistry, path, Optional.empty());
    }

    @Autowired
    public DefaultFileDownloadController(
            FileUploadService fileUploadService,
            FileAccessChecker fileAccessChecker,
            CmActionRegistry<FileDownInfo, InputStream> cmActionRegistry,
            @Value("${file.upload.path:./uploads}") String path,
            Optional<DocumentConverter> converter)
            throws IOException {
        super(fileUploadService, cmActionRegistry, path, "/api/files/stream/");
        this.converter = converter;
        this.fileAccessChecker = fileAccessChecker;
    }

    /** 권한 검사와 저장 서비스에서 서로 다른 식별자를 선택하지 않도록 중복값과 공백을 거부한다. */
    protected Map<String, Object> accessParams(HttpServletRequest request, String... names) {
        return FileAccessParams.read(request, names);
    }

    protected void checkAccess(String fileId) {
        Map<String, Object> checkParams = Map.of("fileId", fileId);
        if (!fileAccessChecker.check(FileAccessChecker.downloadType, checkParams)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    protected void checkAccessAttach(String fileId, HttpServletRequest request) {

        Map<String, Object> checkParams = accessParams(request, "fileOid");
        checkParams.put("fileId", fileId);
        if (!fileAccessChecker.check(FileAccessChecker.attachDownType, checkParams)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @GetMapping("/api/files/download/{fileId}")
    public ResponseEntity<StreamingResponseBody> download(@PathVariable("fileId") String fileId) throws IOException {
        checkAccess(fileId);
        return downloadFile(fileId, false);
    }

    @GetMapping("/api/files/download/{fileId}/{selector}/{value}")
    public ResponseEntity<StreamingResponseBody> revision(
            @PathVariable String fileId, @PathVariable String selector, @PathVariable long value) throws IOException {
        checkAccess(fileId);
        if (value < 1 || !("version".equals(selector) && value <= Integer.MAX_VALUE || "at".equals(selector)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        FileDownInfo info = "version".equals(selector)
                ? fileUploadService.revision(fileId, (int) value, null)
                : fileUploadService.revision(fileId, null, value);
        if (info == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return downloadFile(info, false);
    }

    /** 변환기는 신뢰된 서버 빈으로만 제공하며, 원본과 독립된 공개 URL을 발급하지 않는다. */
    @GetMapping("/api/files/preview/{fileId}")
    public ResponseEntity<byte[]> preview(@PathVariable String fileId) throws IOException {
        checkAccess(fileId);
        DocumentConverter selected = converter.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        FileDownInfo file = fileUploadService.getFileDownInfo(fileId);
        try (InputStream input = getInputStream(file)) {
            DocumentConverter.Result result = selected.convert(file.fileName(), input);
            checkAccess(fileId);
            if (!file.equals(fileUploadService.getFileDownInfo(fileId)))
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            if (!MediaType.APPLICATION_PDF_VALUE.equalsIgnoreCase(result.mediaType())) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
            }
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            getContentDisposition(result.fileName(), true).toString())
                    .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(result.content());
        }
    }

    @GetMapping("/api/files/thumb/{fileId}")
    public ResponseEntity<Resource> thumbnail(@PathVariable("fileId") String fileId) throws IOException {
        checkAccess(fileId);
        return thumbnamilFile(fileId);
    }

    @GetMapping("/api/files/view/{fileId}")
    public ResponseEntity<StreamingResponseBody> view(@PathVariable("fileId") String fileId) throws IOException {
        checkAccess(fileId);
        return downloadFile(fileId, true);
    }

    @GetMapping("/api/files/stream/{fileId}")
    public ResponseEntity<StreamingResponseBody> stream(
            @PathVariable("fileId") String fileId,
            @RequestHeader(value = HttpHeaders.RANGE, required = false) String rangeHeader)
            throws IOException {
        checkAccess(fileId);
        return streamMedia(fileId, rangeHeader);
    }

    @GetMapping("/api/attach/view/{fileId}")
    public ResponseEntity<StreamingResponseBody> viewAttach(
            @PathVariable("fileId") String fileId, HttpServletRequest request) throws IOException {
        checkAccessAttach(fileId, request);
        return attachFile(fileId, true);
    }

    @GetMapping("/api/attach/download/{fileId}")
    public ResponseEntity<StreamingResponseBody> downloadAttach(
            @PathVariable("fileId") String fileId, HttpServletRequest request) throws IOException {
        checkAccessAttach(fileId, request);
        return attachFile(fileId, false);
    }

    /** 목록에는 경로와 저장소 키를 노출하지 않는다. 항목별 검사 판정도 적용한다. */
    @GetMapping("/api/attach/list/{fileOid}")
    public ResponseEntity<List<Attachment>> listAttachments(@PathVariable String fileOid) {
        List<Attachment> items = fileAccessChecker.readableAttachmentIds(fileOid).stream()
                .map(fileUploadService::getAttachDownInfo)
                .map(file -> new Attachment(file.fileId(), file.fileName(), file.fileSize()))
                .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(items);
    }

    /** 공유 URL은 권한을 부여하지 않는다. 받은 사람도 원본 조회 시 다시 검사한다. */
    @GetMapping("/api/attach/share/{fileId}")
    public ResponseEntity<InternalLink> shareAttachment(@PathVariable String fileId, HttpServletRequest request) {
        checkAccessAttach(fileId, request);
        fileUploadService.getAttachDownInfo(fileId);
        String path = UriComponentsBuilder.fromPath(request.getContextPath())
                .pathSegment("api", "attach", "download", fileId)
                .build()
                .encode()
                .toUriString();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new InternalLink(path));
    }

    @GetMapping("/api/attach/thumb/{fileId}")
    public ResponseEntity<Resource> thumbnailAttachment(@PathVariable String fileId, HttpServletRequest request)
            throws IOException {
        checkAccessAttach(fileId, request);
        return thumbnailFile(fileUploadService.getAttachDownInfo(fileId));
    }

    @GetMapping("/api/attach/convert/{fileId}")
    public ResponseEntity<byte[]> convertAttachment(@PathVariable String fileId, HttpServletRequest request)
            throws IOException {
        checkAccessAttach(fileId, request);
        DocumentConverter selected = converter.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        FileDownInfo file = fileUploadService.getAttachDownInfo(fileId);
        try (InputStream input = getInputStream(file)) {
            var result = selected.convert(file.fileName(), input);
            checkAccessAttach(fileId, request);
            if (!file.equals(fileUploadService.getAttachDownInfo(fileId)))
                throw new ResponseStatusException(HttpStatus.CONFLICT);
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore())
                    .header(
                            HttpHeaders.CONTENT_DISPOSITION,
                            getContentDisposition(result.fileName(), false).toString())
                    .header(X_CONTENT_TYPE_OPTIONS, "nosniff")
                    .contentType(MediaType.parseMediaType(result.mediaType()))
                    .body(result.content());
        }
    }
}
