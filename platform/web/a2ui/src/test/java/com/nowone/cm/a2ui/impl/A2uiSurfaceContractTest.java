package com.nowone.cm.a2ui.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nowone.cm.a2ui.A2uiPageCommand;
import com.nowone.cm.a2ui.A2uiPageException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

class A2uiSurfaceContractTest {
    /** 실제 Express 컴파일 결과를 저장하고, 변조된 데이터 연결이 원본을 덮어쓰지 않도록 검사한다. */
    @Test
    void reopensCompiledSurfaceAndRejectsAnAlteredBinding(@TempDir Path data) throws Exception {
        var mapper = new ObjectMapper();
        Path ui = Path.of("../../../ui");
        try (var catalog = Files.newInputStream(ui.resolve("catalog/a2ui-admin.catalog.json"))) {
            var service = new DefaultA2uiPageService(
                    new FileA2uiPageRepository(mapper, data), new DefaultA2uiPageCatalog(mapper, catalog));
            var templates = mapper.readTree(
                    ui.resolve("runtime/src/data/templates.json").toFile());
            var surfaces =
                    mapper.readTree(ui.resolve("runtime/src/data/surfaces.json").toFile());
            String source = "share-code";
            var spec = (ObjectNode) templates.get(source);
            spec.set("surface", surfaces.get(source));
            spec.putObject("body")
                    .put("component", "Column")
                    .putArray("children")
                    .add("Grid_ShareCode");
            service.save(new A2uiPageCommand("a", "review", source, 0L, spec));
            assertEquals(spec, service.read("a", "review").published().spec());
            for (var pointer : java.util.List.of(
                    "/surface/createSurface/components/3", "/surface/createSurface/components/1/text", "/surface")) {
                var changed = spec.deepCopy();
                ((ObjectNode) changed.at(pointer)).put("action", "removeUser");
                assertThrows(
                        A2uiPageException.class,
                        () -> service.save(new A2uiPageCommand("a", "review", source, 1L, changed)));
                assertEquals(spec, service.read("a", "review").published().spec());
            }
        }
    }
}
