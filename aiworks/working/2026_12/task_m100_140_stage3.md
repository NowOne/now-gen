# #140 Stage 3 완료보고서 — 통합 검증·Graphify·최종 결과

- Issue: [GitHub #140](https://github.com/NowOne/now-msa/issues/140) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task140` · Worktree `../wt/task140/now-msa` · 기준 `ef23da5e5ee357f74dd2afdd50b27d3b98798499`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `graphify`

## 1. 변경 범위 전체

| 종류 | 파일 | 커밋 |
|---|---|---|
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/HtmlEscapeUtil.java` (신규) | `e6228db9d` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/impl/AdminLTEPathNodeService.java` | `e6228db9d` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java` | `e6228db9d` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/HtmlEscapeUtilTest.java` (신규) | `e6228db9d` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/AdminLTEPathNodeServiceTest.java` (신규) | `e6228db9d` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeUtilTest.java` | `e6228db9d` |
| 보고 | `aiworks/working/2026_12/task_m100_140_stage1.md` | `e6228db9d` |
| 보고 | `aiworks/working/2026_12/task_m100_140_stage2.md` | `9e990e174` |
| 보고 | `aiworks/working/2026_12/task_m100_140_stage3.md` (본 문서) | Stage 3 커밋 |

`now-cm-webui` 템플릿, `now-cm-webmvc` 소스, `now-am` 메뉴 저장 로직, DBML, 의존성 버전, 보안 설정은 변경하지 않았다.

## 2. 통합 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 6s`. `spotlessCheck`·`test` 포함 |
| `./gradlew :now-cm:now-cm-cmm:test --offline --rerun-tasks` (Stage 1) | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 8s`. JUnit XML 합계 40건, 실패 0, 오류 0, 건너뜀 0 |
| `./gradlew :now-cm:now-cm-webmvc:compileJava --offline` (Stage 2) | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 10s` |
| `./gradlew :now-mvc-server:now-admin-mvc-server:compileJava --offline` (Stage 2) | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 33s`, 100개 태스크 |
| 직접 렌더 출력 확인 (Stage 2) | PASS | 스크립트 제목 이스케이프, `javascript:` 링크 대체, 정상 링크·아이콘·번역 키·중첩 구조 유지 |
| 회귀 기준선 대조 | PASS | 기준선 30건 통과·실패 0 → Stage 종료 40건 통과·실패 0. 기존 30건 결과 불변, 신규 10건 추가 |
| 허용 파일 대조 | PASS | `git status --porcelain`에서 소스 변경 6개 외 착수 전 미추적 문서 3개만 확인. `build/` 산출물 미표시 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0. `graphify-out/graph.json`·`GRAPH_REPORT.md` 갱신(38405 노드, 91733 엣지, 2023 커뮤니티), HTML 미생성. `HtmlEscapeUtil`·`HtmlEscapeUtilTest` 노드 반영 확인 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 저장소 전체 `build`, `git push`·`merge`, Issue 조작, 운영 DDL·운영 DB 접근 |

`graphify-out/`은 `.gitignore` 대상이므로 커밋 대상이 아니다.

## 3. 해결된 문제

관리자 메뉴 HTML 생성 지점에 이스케이프와 링크 허용 정책이 없다 F-01을 해결했다.

- 제목은 요소 텍스트로, 아이콘과 번역 키는 속성 값으로 인코딩된다.
- 링크는 관리자 내부 상대 경로만 허용하고 `javascript:`·`data:`·`vbscript:`·스킴 URL·프로토콜 상대 URL·제어문자·공백 포함 경로는 안전한 대체값 `#`으로 바뀐다.
- 정상 메뉴의 이름·아이콘·번역 키·중첩 구조·링크 출력은 유지된다.

## 4. 남은 위험과 미검증 항목

- **외부 소비자 영향**: `now-cm-cmm`은 외부 publish 대상이라 다른 저장소·배포물의 소비자가 `render` 결과 문자열을 그대로 쓰는 경로가 있을 수 있다. 정상 값 출력은 바이트 동일하고 거부된 값만 `#`으로 바뀌므로 정상 동작에는 영향이 없다. `render` 출력을 파싱에 신뢰하는 소비자가 있다면 재검토가 필요하다.
- **미검증**: 실제 브라우저 화면 렌더링 확인, 관리자 서버 기동 후 화면 확인, 메뉴 데이터 쓰기 권한과 운영 배포 방어 정책, 전이 의존성 취약점 스캔, 외부 소비자 컴파일·배포 호환성. 관리자 서버 전체 테스트는 부작용과 기존 기준선 실패가 있어 **미실행**으로 남겼다.
- **동작 변경 1건**: `getPath`가 빈 문자열을 반환하면 새 정책은 `href="#"`을 만들고 기존은 빈 `href`를 출력했다. 안전한 방향이며 테스트로 고정했다.
- 평가 보고서 F-01의 "운영 영향 미확인" 항목은 이번 작업으로 코드 결함은 해소됐지만 운영 영향 확인은 그대로 미검증 상태다.

## 5. 승인 상태와 다음 단계

- Stage 1~3은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`)으로 처리했다.
- 최종 결과보고서 승인을 요청한다. 승인 후 `local/devel` 통합, `devel` push, GitHub #140 종료는 각각 별도 승인 대상이다.
