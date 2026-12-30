package com.nowone.cm.context;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class CmScopeContextTest {

    @Test
    void scopeCopiesInputAndOnlySetValueCanMutateInternalState() {
        Map<String, String> source = new HashMap<>();
        source.put("name", "before");

        CmScopeContext.withRun(source, () -> {
            source.put("name", "outside mutation");

            assertEquals("before", CmScopeContext.getValue("name"));
            assertThrows(
                    UnsupportedOperationException.class,
                    () -> CmScopeContext.getMap().put("name", "direct"));

            CmScopeContext.setValue("name", "inside mutation");
            assertEquals("inside mutation", CmScopeContext.getValue("name"));
        });

        assertNull(CmScopeContext.getValue("name"));
    }

    @Test
    void reboundRunnableGetsAFreshSnapshotForEveryExecution() {
        AtomicReference<Runnable> rebound = new AtomicReference<>();
        List<String> observed = new ArrayList<>();
        CmScopeContext.withRun(
                Map.of("name", "before"),
                () -> rebound.set(CmScopeContext.rebind(() -> {
                    observed.add(CmScopeContext.getValue("name"));
                    CmScopeContext.setValue("name", "after");
                })));

        rebound.get().run();
        rebound.get().run();

        assertEquals(List.of("before", "before"), observed);
    }
}
