package com.nowone.web.mvc.upload.controller;

import com.nowone.web.mvc.upload.FileAccessChecker;
import com.nowone.web.mvc.upload.FileUploadService;
import com.nowone.web.mvc.upload.controller.abst.AbstractFileUploadController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("http-upload") // 'http-upload' 프로필이 활성화될 때만 이 컨트롤러와 API가 등록됨
public class DefaultFileUploadController extends AbstractFileUploadController {
    private final FileAccessChecker fileAccessChecker;

    public DefaultFileUploadController(
            FileUploadService fileUploadService,
            FileAccessChecker fileAccessChecker,
            @Value("${file.upload.path:./uploads}") String path,
            @Value("${image.thumb.width:200}") int thumbnailWidth,
            @Value("${image.thumb.height:200}") int thumbnailHeight,
            @Value("${file.upload.max-size:104857600}") long maxFileSize)
            throws IOException {
        super(fileUploadService, path, thumbnailWidth, thumbnailHeight, maxFileSize);
        this.fileAccessChecker = fileAccessChecker;
    }

    /** 권한 검사와 저장 서비스에서 서로 다른 식별자를 선택하지 않도록 중복값과 공백을 거부한다. */
    protected Map<String, Object> accessParams(HttpServletRequest request, String... names) {
        return FileAccessParams.read(request, names);
    }

    protected void checkAccess(String type, Map<String, Object> params) {

        if (!fileAccessChecker.check(type, params)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @DeleteMapping(
            value = {"/api/upload/remove/{itemOid}", "/api/upload/{itemOid}"},
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> removeItem(
            @PathVariable("itemOid") String itemOid,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model)
            throws IOException {

        Map<String, Object> checkParams = accessParams(request, "fileOid");
        checkParams.put("itemOid", itemOid);
        checkAccess(FileAccessChecker.removeType, checkParams);

        return removeFile(itemOid, request, response, model);
    }

    @PostMapping(
            value = "/api/upload",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> upload(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model)
            throws IOException {
        Map<String, Object> checkParams = accessParams(request, "folderOid", "fileOid");

        checkAccess(FileAccessChecker.uploadType, checkParams);

        return uploadFile(file, request, response, model);
    }

    @PostMapping(
            value = "/api/attach",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> attach(
            @RequestParam("file") MultipartFile file,
            HttpServletRequest request,
            HttpServletResponse response,
            Model model)
            throws IOException {
        Map<String, Object> checkParams = accessParams(request, "fileOid");
        checkAccess(FileAccessChecker.attachType, checkParams);

        return uploadAttach(file, request, response, model);
    }
}
