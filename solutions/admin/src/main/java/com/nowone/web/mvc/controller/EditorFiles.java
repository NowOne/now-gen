package com.nowone.web.mvc.controller;

import com.nowone.cm.a2ui.A2uiDraftService;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.data.search.SearchParam;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.AttachmentMedia;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.constant.FlmConst;
import com.nowone.flm.cmm.dto.FlmAttach;
import com.nowone.flm.cmm.dto.FlmFileItem;
import com.nowone.flm.persistence.FlmAttachRepository;
import com.nowone.flm.service.AttachmentHold;
import com.nowone.flm.service.FlmAttachService;
import com.nowone.flm.service.FlmFileItemService;
import com.nowone.web.mvc.upload.FileAccessChecker;
import com.nowone.web.mvc.upload.FileSystemStorage;
import com.nowone.web.mvc.upload.FileUploadService;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** 첨부 그룹마다 단일 원본만 허용한다. 회사 스키마, 업무 권한과 검사 상태를 매번 확인한다. */
@Service
@Profile("http-upload")
public class EditorFiles implements AttachmentMedia {
    private final FlmAttachService groups;
    private final FlmAttachRepository repository;
    private final FlmFileItemService items;
    private final FileUploadService uploads;
    private final FileAccessChecker access;
    private final LoggedInfoService login;
    private final CmAccessChecker menus;
    private final FileSystemStorage storage;

    public EditorFiles(
            FlmAttachService groups,
            FlmAttachRepository repository,
            FlmFileItemService items,
            FileUploadService uploads,
            FileAccessChecker access,
            LoggedInfoService login,
            @Qualifier("cmAccessChecker") CmAccessChecker menus,
            @Value("${file.upload.path:./uploads}") String root)
            throws IOException {
        this.groups = groups;
        this.repository = repository;
        this.items = items;
        this.uploads = uploads;
        this.access = access;
        this.login = login;
        this.menus = menus;
        this.storage = new FileSystemStorage(Path.of(root));
    }

    private static ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "파일의 소유자, 검사 상태와 접근 권한을 확인하세요.");
    }

    private String actor() {
        CmUserInfo user = login.loginUser();
        if (user == null
                || user.getCompOid() == null
                || !user.getCompOid().equals(CmScopedHelper.ctx().getCompOid())
                || !menus.check(user.getOid(), "/adm/cms-content")
                || !menus.check(user.getOid(), "/adm/flm-attach")) throw denied();
        return user.getOid();
    }

    @Override
    public File editor(String id, String user) {
        if (!actor().equals(user)) throw denied();
        return read(id, user);
    }

    @Override
    public File published(String id) {
        return read(id, null);
    }

    @Override
    public void verifyPublication(String id, String author) {
        FlmAttach.DTO group = repository.getForUpdate(id);
        if (group == null
                || author == null
                || !author.equals(group.getInsertUser())
                || !menus.check(author, "/adm/cms-content")
                || !menus.check(author, "/adm/flm-attach")) throw denied();
        published(id);
    }

    private File read(String id, String user) {
        if (id == null || !id.matches("[a-zA-Z0-9_-]{1,50}")) throw denied();
        FlmAttach.DTO group = groups.get(id);
        if (group == null) throw denied();
        boolean temporary = "TEMP".equals(group.getBizType()) && "DISABLED".equals(group.getItemStatus());
        if (!(user != null && temporary)
                && !("CMS".equals(group.getBizType()) && "ENABLED".equals(group.getItemStatus()))) throw denied();
        List<FlmFileItem.DTO> active = groups.activeItems(id);
        if (active.size() != 1) throw denied();
        FlmFileItem.DTO item = active.getFirst();
        if (!id.equals(item.getFileOid())
                || !"READY".equals(item.getUploadStatus())
                || !group.getInsertUser().equals(item.getInsertUser())) throw denied();
        if (user != null
                && (!user.equals(item.getInsertUser())
                        || !access.check(
                                FileAccessChecker.attachDownType, Map.of("fileId", item.getOid(), "fileOid", id))))
            throw denied();
        FlmConst.ScanStatus.forUpload(item.getScanStatus());
        uploads.getAttachDownInfo(item.getOid());
        try {
            Path original = storage.requireFile(item.getStorageKey());
            Path thumb = item.getThumbnailPath() == null
                    ? null
                    : storage.findThumbnail(item.getThumbnailPath()).orElse(null);
            String type = item.getImageWidth() != null && item.getImageWidth() > 0
                    ? item.getContentType()
                    : "application/octet-stream";
            return new File(id, item.getItemName(), item.getFileSize(), type, original, thumb, temporary);
        } catch (IOException missing) {
            throw denied();
        }
    }

    @Override
    @Transactional
    public void hold(String id, String user, String client) {
        FlmAttach.DTO group = repository.getForUpdate(id);
        if (editor(id, user).temporary()) {
            if (client == null || client.isBlank()) throw denied();
            String marker = "draft:" + client;
            if (group.getBizTitle() != null
                    && group.getBizTitle().startsWith("draft:")
                    && !marker.equals(group.getBizTitle())) throw denied();
            if (!marker.equals(group.getBizTitle()))
                repository.edit(group.toBuilder().bizTitle(marker).build());
        }
    }

    public record Info(String id, String name, long size, boolean image, boolean temporary) {}

    public Info info(String id) {
        File file = editor(id, actor());
        return new Info(id, file.name(), file.size(), file.image(), file.temporary());
    }

    public File thumbnail(String id) {
        return editor(id, actor());
    }

    public List<Info> images(String name) {
        String user = actor();
        return items
                .list(SearchParam.builder()
                        .isAll(true)
                        .addColumn("insertUser", user)
                        .addColumn("itemStatus", "ENABLED")
                        .build())
                .stream()
                .filter(item -> item.getItemName() != null
                        && item.getItemName()
                                .toLowerCase(java.util.Locale.ROOT)
                                .contains(name.toLowerCase(java.util.Locale.ROOT))
                        && item.getImageWidth() != null
                        && item.getImageWidth() > 0)
                .map(FlmFileItem.DTO::getFileOid)
                .distinct()
                .map(id -> {
                    try {
                        return info(id);
                    } catch (RuntimeException denied) {
                        return null;
                    }
                })
                .filter(info -> info != null && info.image())
                .limit(40)
                .toList();
    }
}

@Service
class EditorDraftHold implements AttachmentHold {
    private final A2uiDraftService drafts;

    EditorDraftHold(A2uiDraftService drafts) {
        this.drafts = drafts;
    }

    @Override
    public boolean retained(FlmAttach.DTO group) {
        if (!"TEMP".equals(group.getBizType())
                || group.getBizTitle() == null
                || !group.getBizTitle().startsWith("draft:")) return false;
        try {
            A2uiDraftService.Owner owner = new A2uiDraftService.Owner(
                    CmScopedHelper.ctx().getCompOid(), group.getBizTitle().substring(6), group.getInsertUser());
            String id = group.getOid();
            return drafts.all(owner).stream()
                    .filter(d -> "CmsContent".equals(d.target().model()))
                    .map(A2uiDraftService.Draft::values)
                    .anyMatch(v -> id.equals(v.get("attachmentOid"))
                            || id.equals(v.get("ogImageMediaOid"))
                            || v.getOrDefault("bodyMediaOids", "").contains("\"" + id + "\""));
        } catch (IOException failure) {
            return true;
        }
    }
}
