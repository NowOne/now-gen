package com.nowone.cm.a2ui.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.a2ui.A2uiFavorites.*;
import com.nowone.cm.a2ui.A2uiPageException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

class A2uiFavoritesTest {
    /** 재시작, 고정·순서, 권한 회수와 거절 시 원본 유지, 다른 회사·사용자·클라이언트를 검사한다. */
    @Test
    void reopen(@TempDir Path directory) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        Owner me = new Owner("co", "client", "user");
        DefaultA2uiFavorites service = new DefaultA2uiFavorites(mapper, directory);
        service.apply(me, Action.ADD, "one", page -> true);
        service.apply(me, Action.ADD, "two", page -> true);
        service.apply(me, Action.ADD, "three", page -> true);
        service.apply(me, Action.UP, "two", page -> true);
        service.apply(me, Action.PIN, "three", page -> true);
        DefaultA2uiFavorites fresh = new DefaultA2uiFavorites(mapper, directory);
        assertEquals(
                List.of(new Entry("three", true), new Entry("two", false), new Entry("one", false)),
                fresh.apply(me, Action.LIST, null, page -> true).favorites());
        for (Owner other : List.of(
                new Owner("other", "client", "user"),
                new Owner("co", "different", "user"),
                new Owner("co", "client", "someone")))
            assertTrue(fresh.apply(other, Action.LIST, null, page -> true)
                    .favorites()
                    .isEmpty());
        assertThrows(A2uiPageException.class, () -> fresh.apply(me, Action.REMOVE, "two", page -> false));
        assertEquals(
                2,
                fresh.apply(me, Action.LIST, null, page -> !"two".equals(page))
                        .favorites()
                        .size());
        assertEquals(
                3, fresh.apply(me, Action.LIST, null, page -> true).favorites().size());
        assertEquals(
                2,
                fresh.apply(me, Action.REMOVE, "two", page -> true).favorites().size());
        for (int i = 0; i < 48; i++) fresh.apply(me, Action.ADD, "item" + i, page -> true);
        assertThrows(A2uiPageException.class, () -> fresh.apply(me, Action.ADD, "extra", page -> true));
        assertEquals(
                50, fresh.apply(me, Action.LIST, null, page -> true).favorites().size());
        for (int i = 0; i < 25; i++) fresh.apply(me, Action.VISIT, "p" + i, page -> true);
        assertEquals(
                20, fresh.apply(me, Action.LIST, null, page -> true).recent().size());
        assertEquals(
                19, fresh.apply(me, Action.FORGET, "p24", page -> true).recent().size());
        fresh.apply(me, Action.STOP, null, page -> true);
        assertTrue(service.apply(me, Action.VISIT, "p25", page -> true).recent().isEmpty());
        assertFalse(service.apply(me, Action.LIST, null, page -> true).recording());
        try (java.util.stream.Stream<Path> files = Files.walk(directory)) {
            assertEquals(
                    1, files.filter(path -> path.toString().endsWith(".json")).count());
        }
    }
}
