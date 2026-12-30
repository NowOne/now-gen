# Stage 3 완료 — 최종 회귀 및 로컬 Graphify 검증

- **Issue / 마일스톤:** NowOne/now-msa #167 (상위 #165), V1.0.0 (`m100`)
- **브랜치 / 직전 Stage 커밋:** `local/task167` / `e1d88c1e4`
- **실행일 / 분류:** 2026-12-04, HIGH / Full, `BUG_FIX`, `TEST`
- **승인 근거:** [수행계획서 v1](../../plans/2026_12/task_m100_167.md)의 Batch Stage 1~3 및 [구현계획서 v1](../../plans/2026_12/task_m100_167_impl.md). Stage 2 대조 후 작업지시자 메시지 `승인`으로 Stage 3 착수.
- **추가 승인:** 파일 예산 확인을 위해 일시 중단한 뒤 작업지시자 메시지 `승인`(2026-12-04)으로 재개했다. #167 v1의 `max_files: 30`에서 Git 무시 로컬 `graphify-out/` 산출물만 제외하고 기존 검증 증거로 Stage 3을 완료하도록 승인받았다. 두 v1 문서 원본, §5 허용 경로, 나머지 상한 및 최종 승인 게이트는 변경하지 않았다.

## 검증 결과

| 명령 | 종료 코드 / 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-data-jpa:test --dry-run` | 0, 생성 작업 없음 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --dry-run` | 0, 생성 작업 없음 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck --dry-run` | 0, 생성 작업 없음 |
| `./gradlew :now-cm:now-cm-data-jpa:spotlessJavaCheck` | 0, Palantir 검사 통과 |
| `./gradlew :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest` | 0, 대상 10건 통과 |
| `./gradlew :now-cm:now-cm-data-jpa:test` | 0, 모듈 전체 50건 통과 |
| `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 0, 로컬 그래프 갱신 |
| `git diff --check` | 0 |

대상 JUnit XML은 모듈 테스트 전에 별도로 보존했다. 모듈을 마지막에 실행했고 최종 XML의 50개 테스트 ID가 Stage 2와 동일하며 대상 10건을 모두 포함함을 확인했다. 모든 JUnit 실행에서 실패·오류·건너뜀은 0건이다. `GenTest` 및 자산 재생성은 없었다. 보존 경로 `task167-stage3.ND0ZpM/`에는 각 명령 로그(`*-dry.log`, `spotless.log`, `targeted.log`, `module.log`, `graphify.log`), `targeted-xml/`, `module-xml/` 및 Graphify 전후 상태가 있다.

Graphify는 노드 39,722개와 간선 94,060개를 추출했다. `graph.json`, `GRAPH_REPORT.md`, 캐시와 매니페스트 등 2,903개 파일이 모두 Git 무시 `graphify-out/`에 있고 HTML 파일은 없음을 확인했다. SQL 파서 미설치 및 일부 파일의 부분 추출 경고가 있었으며, 이는 테스트 결과와 별개인 그래프 탐색 범위의 한계다. Graphify 파일은 커밋하지 않는다.

## 재개 시 확인 범위

기존 증거를 재검토하고 승인된 두 v1 문서의 Git blob 해시, Stage 2 기준 커밋과 JPA 소스·테스트·빌드 파일이 이전 검증 시점과 동일함을 확인했다. 따라서 Gradle과 Graphify는 다시 실행하지 않았다. 최종 문서까지 예정된 Git 변경 경로는 §5 허용 목록의 10개이며, 예외 대상이 아닌 로컬 상태 파일까지 포함해도 11개로 상한 30개 이하다. Stage 3에서 소스·테스트·의존성 변경은 없다.
