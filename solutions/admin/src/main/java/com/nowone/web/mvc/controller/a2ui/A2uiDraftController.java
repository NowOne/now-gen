package com.nowone.web.mvc.controller.a2ui;

import com.nowone.cm.a2ui.A2uiDraftService;
import com.nowone.cm.a2ui.A2uiDraftService.Draft;
import com.nowone.cm.a2ui.A2uiDraftService.Owner;
import com.nowone.cm.a2ui.A2uiDraftService.Target;
import com.nowone.cm.a2ui.A2uiPageCatalog;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.service.CmAccessChecker;
import com.nowone.cm.service.CmClientResolver;
import com.nowone.cm.service.LoggedInfoService;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.aot.hint.annotation.RegisterReflectionForBinding;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** 요청에서는 화면과 편집 버전만 받는다. 사용자, 회사, Client와 저장 허용 항목은 서버에서 정한다. */
@RestController
@RegisterReflectionForBinding({Draft.class, Owner.class, Target.class})
public class A2uiDraftController {
    public record Command(Target target, String id, long revision, Map<String, String> values, boolean automatic) {}

    public record Summary(String id, long revision, Target target) {}

    private final LoggedInfoService logged;
    private final CmClientResolver clients;
    private final CmAccessChecker access;
    private final A2uiPageCatalog catalog;
    private final A2uiDraftService drafts;
    private final JsonNode policies;

    public A2uiDraftController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService logged,
            CmClientResolver clients,
            CmAccessChecker access,
            A2uiPageCatalog catalog,
            A2uiDraftService drafts,
            ObjectMapper mapper,
            Environment environment) {
        this(logged, clients, access, catalog, drafts, mapper, environment, java.util.Optional.empty());
    }

    @org.springframework.beans.factory.annotation.Autowired
    public A2uiDraftController(
            @Qualifier("securityLoggedInfoService") LoggedInfoService logged,
            CmClientResolver clients,
            CmAccessChecker access,
            A2uiPageCatalog catalog,
            A2uiDraftService drafts,
            ObjectMapper mapper,
            Environment environment,
            java.util.Optional<com.nowone.cm.service.AttachmentMedia> attachmentMedia) {
        this.media = attachmentMedia.orElse(null);
        this.logged = logged;
        this.clients = clients;
        this.access = access;
        this.catalog = catalog;
        this.drafts = drafts;
        this.reader = mapper;
        String configured = environment.getProperty("ssx.web.drafts", "");
        this.policies = mapper.readTree(configured.isBlank() ? "{}" : configured);
    }

    private final com.nowone.cm.service.AttachmentMedia media;

    private final ObjectMapper reader;

    private void checkFiles(Owner owner, Target target, java.util.Map<String, String> values, boolean save)
            throws IOException {
        if (!"CmsContent".equals(target.model())) return;
        java.util.Set<String> ids = new java.util.HashSet<>();
        ids.add(values.getOrDefault("attachmentOid", ""));
        ids.add(values.getOrDefault("ogImageMediaOid", ""));
        String body = values.getOrDefault("bodyMediaOids", "");
        if (!body.isBlank()) ids.addAll(java.util.List.of(reader.readValue(body, String[].class)));
        ids.remove("");
        if (ids.size() > 64 || !ids.isEmpty() && media == null) throw denied();
        for (String id : ids) {
            if (save) media.hold(id, owner.user(), owner.client());
            else media.editor(id, owner.user());
        }
    }

    @org.springframework.transaction.annotation.Transactional(rollbackFor = IOException.class)
    @PostMapping("/adm/api/drafts/{action:list|save|restore}")
    public ResponseEntity<?> apply(
            HttpServletRequest request, @PathVariable String action, @RequestBody Command command) throws IOException {
        var user = logged.loginUser();
        var target = command.target();
        if (user == null || !request.isUserInRole("ADMIN") || target == null || target.page() == null) throw denied();
        JsonNode policy = policies.path(target.page());
        if (!policy.path("model").asString("").equals(target.model())
                || !policy.path("schema").asString("").equals(target.schema())
                || !policy.path("fields").isArray()
                || (command.automatic() && policy.path("autoSeconds").asInt(0) <= 0)) throw denied();
        Set<String> fields = new HashSet<>();
        for (var field : policy.path("fields")) fields.add(field.asString());
        try {
            if (!access.check(user.getOid(), catalog.sourcePath(target.page()))) throw denied();
            var owner = new Owner(user.getCompOid(), clients.resolve(user.getOid(), null), user.getOid());
            Object result = switch (action) {
                case "list" ->
                    drafts.list(owner, target).stream()
                            .map(entry -> new Summary(entry.id(), entry.revision(), entry.target()))
                            .toList();
                case "save" -> {
                    if (command.values() == null
                            || !fields.containsAll(command.values().keySet())) throw denied();
                    if ("CmsContent".equals(target.model())
                            && command.values().values().stream()
                                    .anyMatch(v -> v != null
                                            && v.toLowerCase(java.util.Locale.ROOT)
                                                    .matches("(?s).*data:(image/|application/pdf).*"))) throw denied();
                    checkFiles(owner, target, command.values(), true);
                    yield drafts.save(owner, target, command.id(), command.revision(), command.values());
                }
                case "restore" -> {
                    var entry = drafts.restore(owner, target, command.id(), command.revision());
                    if (!fields.containsAll(entry.values().keySet())) throw denied();
                    checkFiles(owner, target, entry.values(), false);
                    yield entry;
                }
                default -> throw denied();
            };
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(result);
        } catch (A2uiPageException error) {
            var status = switch (error.reason()) {
                case REVISION_CONFLICT, SOURCE_CHANGED, CONFLICT -> HttpStatus.CONFLICT;
                case NOT_FOUND -> HttpStatus.NOT_FOUND;
                case INVALID -> HttpStatus.BAD_REQUEST;
                default -> HttpStatus.FORBIDDEN;
            };
            throw new ResponseStatusException(status);
        }
    }

    private static ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
}
