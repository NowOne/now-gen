# #166 Stage 3 — 한정 회귀 검증 및 Graphify 갱신

- **Issue / 마일스톤 / 브랜치:** NowOne/now-msa #166 / V1.0.0 (`m100`) / `local/task166`
- **기준:** 수행·구현계획서 v2, Stage 2 커밋 `0df8d3ff8`.
- **승인 근거:** 작업지시자 `승인`(2026-12-04 13:59:53 +09:00 확인)으로 `graphify-out/`에 Git이 무시하는 로컬 산출물만 쓰도록 §5 범위를 한정 추가했다. HTML 생성 및 그래프 산출물 커밋은 금지했다.

| 명령 | 종료 코드 | 결과 |
| --- | --- | --- |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0 | 노드 39,642개, 엣지 93,838개. `graph.json`, `GRAPH_REPORT.md`, 매니페스트와 내부 상태·캐시는 모두 Git 무시 경로에만 생성. HTML 없음 |
| `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.TreeSelfChildrenCountQueryTest -x :now-cm:now-cm-webui:minifyJS` | 0 | Gradle `UP-TO-DATE`. 현 소스의 Stage 2 JUnit 2건, 실패·오류·건너뜀 각각 0 |
| `./gradlew :now-cm:now-cm-data-jpa:test` | 0 | Gradle `UP-TO-DATE`. Stage 0 JUnit 기준선 40건, 실패·오류·건너뜀 각각 0 |
| `git diff --check`, `git diff --cached --check` | 0 | 공백 오류 없음. 소스·빌드 설정 변경 없음, Stage 3 커밋은 단계 보고서로 제한 |

- Gradle 명령은 다시 실행했지만 두 테스트 작업은 최신 상태로 판정되어 새 테스트 실행을 강제하지 않았다. 기존 JUnit XML의 시험명과 합계를 확인했다. 실행 로그에 압축·자산 재생성·GenTest 작업이 없었다.
- 관리자 모듈 Java 파일과 빌드 설정이 Stage 2 이후 동일하여 Stage 2의 `spotlessJavaCheck` 종료 코드 0을 재사용했다. H2 검증은 운영 SQL 방언이나 전체 관리자 애플리케이션 검증이 아니다.
- Graphify가 SQL 추출기 의존성 누락과 일부 파일의 부분 추출을 경고했다. 명령은 종료 코드 0으로 그래프를 갱신했으며, 경고는 SQL 동작 검증 결과가 아니다.
- 로그: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task166-stage3.sMBhFN/`의 `graphify.log`, `graph-artifacts.log`, `admin-test.log`, `jpa-test.log`, `exits.log`, `junit.log`.
