package com.nowone.cm.a2ui.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.cm.a2ui.A2uiDraftService.Owner;
import com.nowone.cm.a2ui.A2uiDraftService.Target;
import com.nowone.cm.a2ui.A2uiPageException;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

class A2uiDraftServiceTest {
    @Test
    void separatesOwnersTargetsAndVersions(@TempDir Path directory) throws Exception {
        var mapper = new ObjectMapper();
        var repository = new FileA2uiPageRepository(mapper, directory);
        var drafts = new DefaultA2uiDraftService(repository, mapper);
        var owner = new Owner("a", "admin", "me");
        var fresh = new Target("cms-content", "CmsContent", "", "", "1");
        var values = Map.of("cntTitle", "initial", "cntBody", " original ");
        var first = drafts.save(owner, fresh, null, 0, values);
        var second = drafts.save(owner, fresh, null, 0, values);
        assertNotEquals(first.id(), second.id());
        assertEquals(2, drafts.list(owner, fresh).size());
        var edit = new Target("cms-content", "CmsContent", "content1", "rev1", "1");
        var draft = drafts.save(owner, edit, null, 0, values);
        var revised = drafts.save(owner, edit, draft.id(), draft.revision(), Map.of("cntTitle", "updated"));
        assertEquals(draft.id(), revised.id());
        assertEquals(1, drafts.list(owner, edit).size());
        assertEquals(revised, drafts.restore(owner, edit, revised.id(), revised.revision()));
        assertTrue(repository.list("a").isEmpty());
        for (var different : java.util.List.of(
                new Owner("b", "admin", "me"), new Owner("a", "other", "me"), new Owner("a", "admin", "other"))) {
            assertTrue(drafts.list(different, edit).isEmpty());
            assertThrows(A2uiPageException.class, () -> drafts.restore(different, edit, draft.id(), 2));
            assertThrows(A2uiPageException.class, () -> drafts.save(different, edit, draft.id(), 2, values));
        }
        for (var different : java.util.List.of(
                new Target("cms-content", "CmsContent", "content1", "rev2", "1"),
                new Target("cms-content", "CmsContent", "content1", "rev1", "2"),
                new Target("cms-content", "CmsContent", "content2", "rev1", "1"),
                new Target("cms-board", "CmsContent", "content1", "rev1", "1"),
                new Target("cms-content", "CmsBoard", "content1", "rev1", "1"))) {
            assertThrows(A2uiPageException.class, () -> drafts.restore(owner, different, draft.id(), 2));
            assertThrows(A2uiPageException.class, () -> drafts.save(owner, different, draft.id(), 2, values));
        }
        assertThrows(A2uiPageException.class, () -> drafts.save(owner, edit, null, 0, values));
        assertThrows(A2uiPageException.class, () -> drafts.restore(owner, edit, draft.id(), 1));
        assertThrows(A2uiPageException.class, () -> drafts.save(owner, edit, draft.id(), 1, values));
        assertThrows(
                A2uiPageException.class,
                () -> drafts.save(owner, edit, draft.id(), 2, Map.of("password", "do not save")));
        var reopened = new DefaultA2uiDraftService(new FileA2uiPageRepository(mapper, directory), mapper);
        assertEquals(revised, reopened.restore(owner, edit, draft.id(), 2));
        assertEquals(values, reopened.restore(owner, fresh, first.id(), 1).values());
    }
}
