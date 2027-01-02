package com.nowone.cm.a2ui.impl;

import com.nowone.cm.a2ui.A2uiFavorites;
import com.nowone.cm.a2ui.A2uiPageException;
import com.nowone.cm.a2ui.A2uiPageException.Reason;
import com.nowone.cm.a2ui.A2uiPageRepository;
import com.nowone.cm.a2ui.A2uiPageService.Page;
import com.nowone.cm.a2ui.A2uiPageService.Status;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;
import tools.jackson.databind.ObjectMapper;

/** 개인 기록은 별도 디렉터리의 최신본 한 건만 유지한다. */
public final class DefaultA2uiFavorites implements A2uiFavorites {
    private final A2uiPageRepository store;
    private final ObjectMapper mapper;
    private static final String KEY = "navigation";

    public DefaultA2uiFavorites(ObjectMapper mapper, Path directory) {
        this.mapper = mapper;
        this.store = new FileA2uiPageRepository(mapper, directory, false);
    }

    private static boolean missing(String value) {
        return value == null || value.isBlank();
    }

    private State read(Page row) {
        return row == null
                ? new State(List.of(), List.of(), true)
                : mapper.treeToValue(row.spec().get("state"), State.class);
    }

    @Override
    public State apply(Owner owner, Action action, String page, Predicate<String> allowed) throws IOException {
        if (owner == null || missing(owner.user()) || missing(owner.company()) || missing(owner.client()))
            throw new A2uiPageException(Reason.FORBIDDEN);
        if (action == null) throw new A2uiPageException(Reason.INVALID);
        if (!Set.of(Action.LIST, Action.START, Action.STOP).contains(action)
                && (page == null || !page.matches("[a-z][a-z0-9-]{0,63}") || !allowed.test(page)))
            throw new A2uiPageException(Reason.FORBIDDEN);
        String scope = "nav-" + UUID.nameUUIDFromBytes(mapper.writeValueAsBytes(owner));
        State result;
        if (action == Action.LIST) {
            try {
                result = read(store.read(scope, KEY));
            } catch (A2uiPageException ex) {
                if (ex.reason() != Reason.NOT_FOUND) throw ex;
                result = read(null);
            }
        } else {
            result = read(store.update(scope, KEY, previous -> {
                State before = read(previous);
                State next = change(before, action, page, allowed);
                if (previous != null && before.equals(next)) return previous;
                tools.jackson.databind.node.ObjectNode spec =
                        mapper.createObjectNode().put("title", KEY);
                spec.set("state", mapper.valueToTree(next));
                return new Page(
                        KEY, KEY, previous == null ? 1 : previous.revision() + 1, spec, Status.DRAFT, null, null);
            }));
        }
        return new State(
                result.favorites().stream()
                        .filter(item -> allowed.test(item.page()))
                        .toList(),
                result.recent().stream().filter(allowed).toList(),
                result.recording());
    }

    private State change(State before, Action action, String page, Predicate<String> allowed) {
        List<Entry> favorites = new ArrayList<>(before.favorites());
        List<String> recent = new ArrayList<>(before.recent());
        boolean recording = before.recording();
        Entry existing = favorites.stream()
                .filter(item -> item.page().equals(page))
                .findFirst()
                .orElse(null);
        switch (action) {
            case ADD -> {
                if (existing == null) {
                    if (favorites.size() >= 50) throw new A2uiPageException(Reason.CONFLICT);
                    favorites.add(new Entry(page, false));
                }
            }
            case REMOVE -> favorites.remove(existing);
            case PIN, UNPIN, UP, DOWN -> {
                if (existing == null) throw new A2uiPageException(Reason.NOT_FOUND);
                int index = favorites.indexOf(existing);
                if (action == Action.PIN || action == Action.UNPIN) {
                    favorites.set(index, new Entry(page, action == Action.PIN));
                    favorites.sort(Comparator.comparing(Entry::pinned).reversed());
                } else {
                    int delta = action == Action.UP ? -1 : 1;
                    for (int other = index + delta; other >= 0 && other < favorites.size(); other += delta) {
                        Entry neighbor = favorites.get(other);
                        if (neighbor.pinned() != existing.pinned()) break;
                        if (allowed.test(neighbor.page())) {
                            Collections.swap(favorites, index, other);
                            break;
                        }
                    }
                }
            }
            case VISIT -> {
                if (recording) {
                    recent.remove(page);
                    recent.addFirst(page);
                    if (recent.size() > 20) recent.removeLast();
                }
            }
            case FORGET -> recent.remove(page);
            case STOP -> {
                recording = false;
                recent.clear();
            }
            case START -> recording = true;
            default -> throw new A2uiPageException(Reason.INVALID);
        }
        return new State(favorites, recent, recording);
    }
}
