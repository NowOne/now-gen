package com.nowone.cm.a2ui.impl;

import com.nowone.cm.a2ui.A2uiPageCommand;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageException.Reason;
import com.nowone.cm.a2ui.A2uiPageRepository;
import com.nowone.cm.a2ui.A2uiPageService;
import com.nowone.cm.a2ui.A2uiPageValidator;
import java.io.IOException;
import java.util.List;
import tools.jackson.databind.JsonNode;

/** 저장 방식과 무관하게 최초 등록, 원본 고정, 버전 충돌, 카탈로그 검증을 적용한다. */
public final class DefaultA2uiPageService implements A2uiPageService {
    private final A2uiPageRepository a2uiPageRepository;
    private final A2uiPageValidator a2uiPageValidator;

    public DefaultA2uiPageService(A2uiPageRepository a2uiPageRepository, A2uiPageValidator a2uiPageValidator) {
        this.a2uiPageRepository = a2uiPageRepository;
        this.a2uiPageValidator = a2uiPageValidator;
    }

    @Override
    public Page read(String company, String slug) throws IOException {
        return a2uiPageRepository.read(company, slug);
    }

    @Override
    public List<Page> list(String company) throws IOException {
        return a2uiPageRepository.list(company);
    }

    @Override
    public Page save(A2uiPageCommand command) throws IOException {
        return write(command, Status.PUBLISHED);
    }

    @Override
    public Page draft(A2uiPageCommand command) throws IOException {
        return write(command, Status.DRAFT);
    }

    @Override
    public Page copy(String company, String slug, String target, long current) throws IOException {
        Page selected = read(company, slug);
        if (selected.revision() != current) throw new A2uiPageException(Reason.REVISION_CONFLICT);
        return draft(new A2uiPageCommand(company, target, selected.source(), 0, selected.spec()));
    }

    @Override
    public Page unpublish(String company, String slug, long current) throws IOException {
        return a2uiPageRepository.update(company, slug, page -> {
            if (page == null || page.revision() != current || page.published() == null)
                throw new A2uiPageException(Reason.CONFLICT);
            return new Page(
                    slug, page.source(), Math.incrementExact(current), page.spec(), Status.UNPUBLISHED, null, null);
        });
    }

    /** 같은 메뉴의 다른 조회 원본으로 저장된 페이지가 바뀌지 않도록 한다. */
    private static String firstSource(JsonNode spec) {
        return spec.has("format") ? spec.at("/widgets/0/dataSource").asString("") : "";
    }

    private Page write(A2uiPageCommand command, Status status) throws IOException {
        a2uiPageValidator.validate(command.source(), command.spec());
        return a2uiPageRepository.update(command.company(), command.slug(), previous -> {
            if (previous != null && command.revision() == 0) throw new A2uiPageException(Reason.SLUG_EXISTS);
            if ((previous == null ? 0 : previous.revision()) != command.revision())
                throw new A2uiPageException(Reason.REVISION_CONFLICT);
            if (previous != null
                    && (!previous.source().equals(command.source())
                            || !firstSource(previous.spec()).equals(firstSource(command.spec()))))
                throw new A2uiPageException(Reason.SOURCE_CHANGED);
            Page live = status == Status.DRAFT && previous != null ? previous.published() : null;
            return new Page(
                    command.slug(),
                    command.source(),
                    Math.incrementExact(command.revision()),
                    command.spec(),
                    status,
                    live == null ? null : live.spec(),
                    live == null ? null : live.revision());
        });
    }

    @Override
    public List<Long> history(String company, String slug) throws IOException {
        return a2uiPageRepository.history(company, slug);
    }

    @Override
    public Page version(String company, String slug, long revision) throws IOException {
        Page current = read(company, slug);
        if (current.revision() == revision) return current;
        if (revision <= 0 || current.revision() < revision) throw new A2uiPageException(Reason.NOT_FOUND);
        Page version = a2uiPageRepository.version(company, slug, revision);
        if (!current.source().equals(version.source()) || revision != version.revision())
            throw new A2uiPageException(Reason.CONFLICT);
        return version;
    }

    @Override
    public Page restore(String company, String slug, long revision, long current) throws IOException {
        if (revision >= current) throw new A2uiPageException(Reason.CONFLICT);
        Page selected = version(company, slug, revision);
        return save(new A2uiPageCommand(company, slug, selected.source(), current, selected.spec()));
    }
}
