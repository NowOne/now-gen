package com.nowone.cm.a2ui.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.nowone.cm.a2ui.A2uiPageService.Page;
import com.nowone.cm.a2ui.A2uiPageService.Status;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

class FileA2uiPageRepositoryTest {

    /** 현재본과 과거 숫자 버전만 내림차순으로 반환하며 다른 회사와 임시 파일의 이름은 섞이지 않는다. */
    @Test
    void listsOnlyEarlierCanonicalRevisionsForTheCompany(@TempDir Path root) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        FileA2uiPageRepository repository = new FileA2uiPageRepository(mapper, root);
        JsonNode spec = mapper.createObjectNode().put("title", "페이지");
        Page first = new Page("demo", "source", 1, spec, Status.PUBLISHED, null, null);
        repository.update("A", "demo", previous -> first);
        repository.update("B", "demo", previous -> first);
        repository.update("A", "demo", previous -> new Page("demo", "source", 11, spec, Status.DRAFT, spec, 1L));
        // 회사 A의 UTF-8 경로는 41이다. 보관본 목록은 각 JSON을 역직렬화하지 않고 파일명으로 결정한다.
        Path history = root.resolve("41/history/page-demo");
        for (String name : List.of(
                "2.json", "10.json", "11.json", "12.json", "03.json", "4.tmp", "0.json", "1000000000000000000.json")) {
            Files.createFile(history.resolve(name));
        }
        assertEquals(List.of(11L, 10L, 2L, 1L), repository.history("A", "demo"));
        assertEquals(List.of(1L), repository.history("B", "demo"));
        assertEquals(first, repository.version("A", "demo", 1));
        assertEquals(first, repository.read("A", "demo").published());
    }
}
