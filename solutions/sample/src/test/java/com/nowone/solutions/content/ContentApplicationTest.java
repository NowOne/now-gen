package com.nowone.solutions.content;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.cm.constant.CmConst;
import com.nowone.cms.persistence.CmsBoardRepository;
import com.nowone.cms.service.CmsBoardService;
import com.nowone.flm.cmm.dto.FlmFileFolder;
import com.nowone.flm.service.FlmFileFolderService;
import com.nowone.solutions.access.SolutionServer;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.aopalliance.intercept.MethodInterceptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.aop.framework.Advised;

class ContentApplicationTest {
    /** 독자와 CSRF 누락은 쓰기를 막고, 편집자가 생성한 게시판과 폴더는 같은 키로 읽혀야 한다. 기존 폴더와 이름이 충돌하면 양쪽 모두 롤백한다. */
    @Test
    void createsBoardAndFolderAtomically() throws Exception {
        String endpoint = "/api/manage/spaces";
        String body = "{\"name\":\"개발 자료\"}";
        try (SolutionServer server = new SolutionServer(
                ContentApplication.class,
                "--spring.profiles.active=demo",
                "--spring.datasource.url=jdbc:unsupported:must-not-be-used")) {
            SolutionServer.Session reader = server.login("reader");
            SolutionServer.Session editor = server.login("editor");
            String readerToken =
                    reader.get("/api/me").headers().firstValue("X-CSRF-TOKEN").orElseThrow();
            String editorToken =
                    editor.get("/api/me").headers().firstValue("X-CSRF-TOKEN").orElseThrow();
            assertThat(reader.post(endpoint, body, readerToken).statusCode()).isEqualTo(403);
            assertThat(editor.post(endpoint, body, null).statusCode()).isEqualTo(403);
            assertThat(editor.post(endpoint, "{\"name\":\" \"}", editorToken).statusCode())
                    .isEqualTo(400);
            assertThat(server.bean(CmsBoardService.class).countAll()).isZero();
            assertThat(server.bean(FlmFileFolderService.class).countAll()).isZero();

            HttpResponse<String> created = editor.post(endpoint, body, editorToken);
            assertThat(created.statusCode()).isEqualTo(201);
            String location = created.headers().firstValue("Location").orElseThrow();
            assertThat(location).startsWith("/api/spaces/");
            String oid = location.substring(location.lastIndexOf('/') + 1);
            assertThat(server.bean(CmsBoardService.class).get(oid).getOwnerUserOid())
                    .isEqualTo("editor");
            assertThat(server.bean(FlmFileFolderService.class).get(oid).getFolderName())
                    .isEqualTo("개발 자료");
            HttpResponse<String> stored = reader.get(location);
            assertThat(stored.statusCode()).isEqualTo(200);
            assertThat(stored.body()).isEqualTo(created.body()).contains("개발 자료", oid);
            assertThat(reader.get("/api/spaces/missing").statusCode()).isEqualTo(404);
            var conflict = editor.post(endpoint, body, editorToken);
            assertThat(conflict.statusCode()).isEqualTo(409);
            String requestId = conflict.headers().firstValue("X-Request-ID").orElseThrow();
            assertThat(requestId)
                    .matches("[a-f0-9-]{36}")
                    .isNotEqualTo(created.headers().firstValue("X-Request-ID").orElseThrow());
            assertThat(server.bean(CmsBoardService.class).countAll()).isOne();
            assertThat(server.bean(FlmFileFolderService.class).countAll()).isOne();
            FlmFileFolderService folders = server.bean(FlmFileFolderService.class);
            FlmFileFolder.DTO unrelated = folders.add(FlmFileFolder.DTO
                    .builder()
                    .folderName("기존 폴더")
                    .folderType("NORMAL")
                    .ownerOid("reader")
                    .itemStatus(CmConst.ItemStatus.DISABLED)
                    .build());
            assertThat(editor.post(endpoint, "{\"name\":\"기존 폴더\"}", editorToken)
                            .statusCode())
                    .isEqualTo(409);
            assertThat(server.bean(CmsBoardService.class).countAll()).isOne();
            assertThat(folders.countAll()).isEqualTo(2);
            assertThat(folders.get(unrelated.getOid()).getItemStatus()).isEqualTo(CmConst.ItemStatus.DISABLED);
        }
    }

    /** 두 세션의 동명 요청이 모두 사전 검사를 통과한 경우 DB의 유일 제약으로 한 쌍만 저장하고 나머지는 409를 반환한다. */
    @Test
    void concurrentSpaceCreationKeepsOneBoardAndFolder() throws Exception {
        try (SolutionServer server = new SolutionServer(ContentApplication.class, "--spring.profiles.active=demo");
                ExecutorService executor = Executors.newFixedThreadPool(2)) {
            CyclicBarrier barrier = new CyclicBarrier(2);
            // 별도 DB와 프록시를 가진 이 테스트 서버에서만 실제 INSERT 직전에 두 트랜잭션을 맞춘다.
            Advised repository = (Advised) server.bean(CmsBoardRepository.class);
            repository.addAdvice(0, (MethodInterceptor) invocation -> {
                if (invocation.getMethod().getName().equals("add")) {
                    barrier.await(5, TimeUnit.SECONDS);
                }
                return invocation.proceed();
            });
            Future<HttpResponse<String>> first = executor.submit(() -> create(server, "동시 등록"));
            Future<HttpResponse<String>> second = executor.submit(() -> create(server, " 동시 등록 "));
            HttpResponse<String> one = first.get(20, TimeUnit.SECONDS);
            HttpResponse<String> two = second.get(20, TimeUnit.SECONDS);
            assertThat(new Integer[] {one.statusCode(), two.statusCode()}).containsExactlyInAnyOrder(201, 409);
            HttpResponse<String> saved = one.statusCode() == 201 ? one : two;
            String location = saved.headers().firstValue("Location").orElseThrow();
            String oid = location.substring(location.lastIndexOf('/') + 1);
            CmsBoardService boards = server.bean(CmsBoardService.class);
            assertThat(boards.countAll()).isOne();
            assertThat(boards.get(oid).getBoardSlug()).matches("[0-9a-f]{64}");
            FlmFileFolderService folders = server.bean(FlmFileFolderService.class);
            assertThat(folders.countAll()).isOne();
            assertThat(folders.get(oid).getFolderName()).isEqualTo("동시 등록");
        }
    }

    private HttpResponse<String> create(SolutionServer server, String name) throws Exception {
        SolutionServer.Session editor = server.login("editor");
        String token =
                editor.get("/api/me").headers().firstValue("X-CSRF-TOKEN").orElseThrow();
        return editor.post("/api/manage/spaces", "{\"name\":\"" + name + "\"}", token);
    }

    /** 기관 민원 서식과 기업 사내 자료실은 같은 조립으로 실행하되 상대 주소로 조회할 수 없다. */
    @Test
    void separatesPublicAgencyAndEnterprise(@TempDir Path root) throws Exception {
        String agency = "--spring.datasource.url=jdbc:h2:file:" + root.resolve("agency");
        String company = "--spring.datasource.url=jdbc:h2:file:" + root.resolve("company");
        String baseline =
                "--spring.sql.init.schema-locations=classpath:db/h2/V001__content.sql,classpath:db/h2/V002__staff_board.sql,classpath:db/h2/V003__staff_comment.sql";
        String initialize = "--spring.sql.init.mode=always";
        String forms;
        String personnel;
        try (SolutionServer municipal = new SolutionServer(ContentApplication.class, agency, initialize, baseline);
                SolutionServer enterprise =
                        new SolutionServer(ContentApplication.class, company, initialize, baseline)) {
            forms = publish(municipal, "시민 민원 신청서 양식");
            personnel = publish(enterprise, "사내 인사 발령 자료");
            assertThat(municipal.login("reader").get(personnel).statusCode()).isEqualTo(404);
            assertThat(enterprise.login("reader").get(forms).statusCode()).isEqualTo(404);
        }
        try (SolutionServer reopened = new SolutionServer(ContentApplication.class, agency);
                Connection connection = reopened.bean(DataSource.class).getConnection();
                java.sql.Statement statement = connection.createStatement();
                ResultSet history = statement.executeQuery(
                        "select version,installed_at from content_schema_history order by version")) {
            assertThat(history.next()).isTrue();
            assertThat(history.getInt(1)).isEqualTo(1);
            assertThat(history.getTimestamp(2)).isNotNull();
            assertThat(history.next()).isTrue();
            assertThat(history.getInt(1)).isEqualTo(2);
            assertThat(history.getTimestamp(2)).isNotNull();
            assertThat(history.next()).isTrue();
            assertThat(history.getInt(1)).isEqualTo(3);
            assertThat(history.getTimestamp(2)).isNotNull();
            assertThat(history.next()).isFalse();
            assertThat(reopened.login("reader").get(forms).body()).contains("시민 민원 신청서 양식");
            assertThat(reopened.login("reader").get(personnel).statusCode()).isEqualTo(404);
        }
    }

    private String publish(SolutionServer server, String name) throws Exception {
        SolutionServer.Session editor = server.login("editor");
        String token =
                editor.get("/api/me").headers().firstValue("X-CSRF-TOKEN").orElseThrow();
        String body = "{\"name\":\"" + name + "\"}";
        HttpResponse<String> created = editor.post("/api/manage/spaces", body, token);
        assertThat(created.statusCode()).isEqualTo(201);
        String location = created.headers().firstValue("Location").orElseThrow();
        SolutionServer.Session reader = server.login("reader");
        assertThat(reader.get(location).body()).contains(name);
        String readToken =
                reader.get("/api/me").headers().firstValue("X-CSRF-TOKEN").orElseThrow();
        assertThat(reader.post("/api/manage/spaces", body, readToken).statusCode())
                .isEqualTo(403);
        return location;
    }
}
