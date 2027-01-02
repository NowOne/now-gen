package com.nowone.web.service.impl;

import com.nowone.cm.context.CmRequestContext;
import com.nowone.cm.context.CmScopedHelper;
import com.nowone.cm.dto.CmUserInfo;
import com.nowone.cm.service.LoggedInfoService;
import com.nowone.flm.cmm.dto.FlmFile;
import com.nowone.flm.service.FlmFileInterService;
import com.nowone.web.mvc.upload.*;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("http-upload")
public class FileShares {
    @FunctionalInterface
    public interface External {
        /** 회사별 외부 링크 발급 및 접근 허용 여부를 현재 설정에서 읽는다. */
        boolean enabled(String company);
    }

    public record Link(String token, String path, Instant expires) {}

    private record Grant(
            String company,
            String schema,
            String owner,
            String recipient,
            String file,
            String version,
            boolean external,
            Instant expires) {}

    private final Map<String, Grant> grants = new ConcurrentHashMap<>();
    private final FlmFileInterService flmFileInterService;
    private final FileUploadService fileUploadService;
    private final LoggedInfoService loggedInfoService;
    private final FileAccessChecker fileAccessChecker;
    private final Optional<External> external;
    private final FileSystemStorage storage;

    public FileShares(
            FlmFileInterService flmFileInterService,
            FileUploadService fileUploadService,
            LoggedInfoService loggedInfoService,
            FileAccessChecker fileAccessChecker,
            Optional<External> external,
            @Value("${file.upload.path:./uploads}") String root) {
        this.flmFileInterService = flmFileInterService;
        this.fileUploadService = fileUploadService;
        this.loggedInfoService = loggedInfoService;
        this.fileAccessChecker = fileAccessChecker;
        this.external = external;
        this.storage = new FileSystemStorage(Path.of(root));
    }

    private static ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    private CmRequestContext context() {
        CmRequestContext ctx = CmScopedHelper.ctx();
        if (ctx == null
                || ctx.getSchemaId().isBlank()
                || ctx.getCompOid() == null
                || ctx.getCompOid().isBlank()) throw denied();
        return ctx;
    }

    private String actor() {
        CmUserInfo user = loggedInfoService.loginUser();
        if (user == null
                || user.getOid() == null
                || user.getOid().isBlank()
                || !context().getCompOid().equals(user.getCompOid())) throw denied();
        return user.getOid();
    }

    private FlmFile.DTO current(String id) {
        FlmFile.DTO file = flmFileInterService.getFile(id);
        if (file == null
                || !"ENABLED".equals(file.getItemStatus())
                || file.getCurrentItemOid() == null
                || file.getCompOid() != null && !context().getCompOid().equals(file.getCompOid())) throw denied();
        return file;
    }

    @PostMapping("/api/files/shares/{fileId}")
    public synchronized Link issue(
            @PathVariable String fileId,
            @RequestParam(defaultValue = "") String recipient,
            @RequestParam(defaultValue = "false") boolean outside) {
        CmRequestContext ctx = context();
        String owner = actor();
        if ((outside ? !externalAllowed() : recipient == null || recipient.isBlank())
                || !fileAccessChecker.check(FileAccessChecker.downloadType, Map.of("fileId", fileId))) throw denied();
        FlmFile.DTO file = current(fileId);
        fileUploadService.getFileDownInfo(fileId);
        Instant now = Instant.now();
        grants.values().removeIf(entry -> !entry.expires().isAfter(now));
        if (grants.size() >= 10000) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        String token = UUID.randomUUID().toString();
        Instant expires = now.plusSeconds(86400);
        grants.put(
                token,
                new Grant(
                        ctx.getCompOid(),
                        ctx.getSchemaId(),
                        owner,
                        recipient,
                        fileId,
                        file.getCurrentItemOid(),
                        outside,
                        expires));
        return new Link(token, "/api/files/shares/" + token, expires);
    }

    private boolean externalAllowed() {
        return external.map(policy -> policy.enabled(context().getCompOid())).orElse(false);
    }

    private Grant find(String token) {
        Grant grant = grants.get(token);
        if (grant == null
                || !grant.company().equals(context().getCompOid())
                || !grant.schema().equals(context().getSchemaId())
                || !grant.expires().isAfter(Instant.now())) throw denied();
        return grant;
    }

    @DeleteMapping("/api/files/shares/{token}")
    public void revoke(@PathVariable String token) {
        Grant grant = find(token);
        if (!grant.owner().equals(actor())) throw denied();
        grants.remove(token, grant);
    }

    @GetMapping("/api/files/shares/{token}")
    public ResponseEntity<Resource> open(@PathVariable String token) throws IOException {
        Grant grant = find(token);
        if (grant.external() ? !externalAllowed() : !grant.recipient().equals(actor())) throw denied();
        FlmFile.DTO file = current(grant.file());
        if (!grant.version().equals(file.getCurrentItemOid())) throw denied();
        FileDownInfo original = fileUploadService.getFileDownInfo(grant.file());
        if (!"LOCAL".equals(original.storageType())
                || !grant.version().equals(current(grant.file()).getCurrentItemOid())
                || find(token) != grant) throw denied();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment")
                .header("X-Content-Type-Options", "nosniff")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(storage.requireFile(original.storageKey())));
    }
}
