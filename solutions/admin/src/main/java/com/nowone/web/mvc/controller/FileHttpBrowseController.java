package com.nowone.web.mvc.controller;

import com.nowone.cm.constant.CmConst;
import com.nowone.cm.data.search.PageResult;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.data.search.SortOrderType;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.service.FlmFileFolderService;
import com.nowone.flm.service.FlmFileService;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** 현재 권한이 확인된 폴더와 파일의 표시용 필드만 조회한다. */
@RestController
public class FileHttpBrowseController {
    public record Folder(String oid, String name) {}

    public record FileView(
            String oid,
            String folderOid,
            String name,
            String itemOid,
            Integer version,
            Long size,
            String contentType,
            String status) {}

    public record FilePage(List<FileView> files, long totalCount) {}

    private final FileBrowseAccess fileBrowseAccess;
    private final FlmFileFolderService flmFileFolderService;
    private final FlmFileService flmFileService;

    public FileHttpBrowseController(
            FileBrowseAccess fileBrowseAccess,
            FlmFileFolderService flmFileFolderService,
            FlmFileService flmFileService) {
        this.fileBrowseAccess = fileBrowseAccess;
        this.flmFileFolderService = flmFileFolderService;
        this.flmFileService = flmFileService;
    }

    @GetMapping("/api/files/folders")
    public ResponseEntity<List<Folder>> folders() {
        CmUserInfo user = fileBrowseAccess.requireFileManager();
        List<Folder> folders = flmFileFolderService
                .list(SearchParam.builder()
                        .isAll(true)
                        .addColumn("ownerOid", user.getOid())
                        .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                        .addSort("folderName", SortOrderType.ASC)
                        .build())
                .stream()
                .filter(folder -> user.getOid().equals(folder.getOwnerOid())
                        && CmConst.ItemStatus.ENABLED.equals(folder.getItemStatus()))
                .map(folder -> new Folder(folder.getOid(), folder.getFolderName()))
                .toList();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(folders);
    }

    @GetMapping("/api/files/list")
    public ResponseEntity<FilePage> files(@RequestParam String folderOid, @RequestParam(defaultValue = "0") int page) {
        fileBrowseAccess.requireFolder(folderOid);
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        PageResult<FlmFile.DTO> result = flmFileService.listWithPage(SearchParam.builder()
                .needPage(true)
                .page(page)
                .size(20)
                .addColumn("folderOid", folderOid)
                .addColumn("itemStatus", CmConst.ItemStatus.ENABLED)
                .addSort("fileName", SortOrderType.ASC)
                .build());
        List<FileView> files = result.getList().stream()
                .map(file -> {
                    if (!folderOid.equals(file.getFolderOid())
                            || !CmConst.ItemStatus.ENABLED.equals(file.getItemStatus())) {
                        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                    }
                    return view(file);
                })
                .toList();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new FilePage(files, result.getTotalCount()));
    }

    @GetMapping("/api/files/meta/{fileId}")
    public ResponseEntity<FileView> file(@PathVariable String fileId) {
        fileBrowseAccess.requireFile(fileId);
        FlmFile.DTO file = flmFileService.get(fileId);
        if (file == null || !CmConst.ItemStatus.ENABLED.equals(file.getItemStatus())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(view(file));
    }

    private static FileView view(FlmFile.DTO file) {
        return new FileView(
                file.getOid(),
                file.getFolderOid(),
                file.getFileName(),
                file.getCurrentItemOid(),
                file.getCurrentVersionNo(),
                file.getFileSize(),
                file.getContentType(),
                file.getFileStatus());
    }
}
