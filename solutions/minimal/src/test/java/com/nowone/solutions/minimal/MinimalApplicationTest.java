package com.nowone.solutions.minimal;

import static org.assertj.core.api.Assertions.assertThat;

import com.nowone.solutions.access.SolutionServer;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class MinimalApplicationTest {
    /** 인증 누락과 잘못된 계정은 401, 인증된 독자는 관리 요청에 403, 편집자는 200을 받아야 한다. */
    @Test
    void enforcesRoleAtHttpBoundary() throws Exception {
        try (SolutionServer server = new SolutionServer(MinimalApplication.class)) {
            assertThat(server.login(null).get("/api/me").statusCode()).isEqualTo(401);
            assertThat(server.login("unknown").get("/api/me").statusCode()).isEqualTo(401);
            SolutionServer.Session reader = server.login("reader");
            HttpResponse<String> account = reader.get("/api/me");
            assertThat(account.statusCode()).isEqualTo(200);
            assertThat(account.body()).contains("reader").doesNotContain("password");
            assertThat(reader.get("/api/manage/status").statusCode()).isEqualTo(403);
            assertThat(server.login("editor").get("/api/manage/status").statusCode())
                    .isEqualTo(200);
        }
    }
}
