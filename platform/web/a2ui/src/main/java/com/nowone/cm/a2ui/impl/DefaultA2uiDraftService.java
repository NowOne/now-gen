package com.nowone.cm.a2ui.impl;

import com.nowone.cm.a2ui.A2uiDraftService;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageException.Reason;
import com.nowone.cm.a2ui.A2uiPageRepository;
import com.nowone.cm.a2ui.A2uiPageService.Page;
import com.nowone.cm.a2ui.A2uiPageService.Status;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;
import tools.jackson.databind.ObjectMapper;

/** 기존 파일 저장소의 원자적 교체와 버전 이력을 독립된 개인 작업 공간에서 사용한다. */
public final class DefaultA2uiDraftService implements A2uiDraftService {
    private static final Pattern SECRET =
            Pattern.compile("password|passwd|secret|credential|token|apikey", Pattern.CASE_INSENSITIVE);
    private final A2uiPageRepository store;
    private final ObjectMapper mapper;

    public DefaultA2uiDraftService(A2uiPageRepository store, ObjectMapper mapper) {
        this.store = store;
        this.mapper = mapper;
    }

    private String scope(Owner owner) {
        if (owner == null || missing(owner.company()) || missing(owner.client()) || missing(owner.user()))
            throw new A2uiPageException(Reason.FORBIDDEN);
        return "draft-" + UUID.nameUUIDFromBytes(mapper.writeValueAsBytes(owner));
    }

    private static boolean missing(String value) {
        return value == null || value.isBlank();
    }

    private static void check(Target target) {
        if (target == null
                || missing(target.page())
                || missing(target.model())
                || missing(target.schema())
                || target.oid() == null
                || target.version() == null
                || (!target.oid().isBlank() && missing(target.version()))) throw new A2uiPageException(Reason.INVALID);
    }

    private Draft draft(Page page) {
        return mapper.treeToValue(page.spec().get("draft"), Draft.class);
    }

    private void matches(Page page, Target target, long revision) {
        if (page == null || page.revision() != revision || !draft(page).target().equals(target))
            throw new A2uiPageException(Reason.REVISION_CONFLICT);
    }

    @Override
    public List<Draft> all(Owner owner) throws IOException {
        return store.list(scope(owner)).stream().map(this::draft).toList();
    }

    @Override
    public List<Draft> list(Owner owner, Target target) throws IOException {
        check(target);
        return store.list(scope(owner)).stream()
                .map(this::draft)
                .filter(entry -> entry.target().page().equals(target.page())
                        && entry.target().model().equals(target.model())
                        && entry.target().oid().equals(target.oid()))
                .toList();
    }

    @Override
    public Draft save(Owner owner, Target target, String id, long revision, Map<String, String> values)
            throws IOException {
        check(target);
        if (values == null
                || values.isEmpty()
                || values.size() > 128
                || values.keySet().stream()
                        .anyMatch(k -> !k.matches("[a-zA-Z][a-zA-Z0-9_]{0,99}")
                                || SECRET.matcher(k).find())
                || values.values().stream().anyMatch(Objects::isNull)
                || mapper.writeValueAsBytes(values).length > 65536) throw new A2uiPageException(Reason.INVALID);
        // 기존 초안은 전달된 키와 저장된 대상·버전으로 검증한다. 새 원본은 이전 초안을 보존한다.
        String key = id != null
                ? id
                : target.oid().isEmpty()
                        ? "new-" + UUID.randomUUID()
                        : "edit-"
                                + UUID.nameUUIDFromBytes(mapper.writeValueAsBytes(List.of(
                                        target.page(),
                                        target.model(),
                                        target.oid(),
                                        target.version(),
                                        target.schema())));
        Page saved = store.update(scope(owner), key, current -> {
            if (id != null || revision != 0L || current != null) matches(current, target, revision);
            var draft = new Draft(key, Math.incrementExact(revision), target, Map.copyOf(values));
            var spec = mapper.createObjectNode().put("title", target.page());
            spec.set("draft", mapper.valueToTree(draft));
            return new Page(key, target.page(), draft.revision(), spec, Status.DRAFT, null, null);
        });
        return draft(saved);
    }

    @Override
    public Draft restore(Owner owner, Target target, String id, long revision) throws IOException {
        check(target);
        Page stored = store.read(scope(owner), id);
        matches(stored, target, revision);
        return draft(stored);
    }
}
