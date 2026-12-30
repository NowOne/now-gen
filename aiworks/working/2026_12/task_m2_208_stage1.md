# #208 Stage 1 — 요청 컨텍스트의 불필요한 세션 생성 제거

- GitHub #208 · `m2` · `local/task208` · Batch. 변경: `CmRequestContextFilter`와 해당 모듈 테스트.
- 기존 세션만 한 번 조회한다. 세션이 없으면 요청 컨텍스트에 추적용 요청 ID를 쓰며 `NO_SCHEMA`를 보존한다. 기존 세션의 ID·회사·스키마, 로그아웃·로그인 같은 다음 단계의 명시적 세션 처리 및 요청 종료 시 정리 계약은 변경하지 않았다. 실제 서버 로그인은 실행하지 않았다.

## 검증 근거

| 검증 | 종료·근거 |
|---|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest' --offline --console=plain` | `0`, 신규 테스트 10건, 실패·오류·건너뜀 각 `0`. 포맷만 정규화한 뒤 재호출에서도 `0`(`UP-TO-DATE`), 동일 JUnit XML 확인. |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 테스트 파일 한 개만 정규화한 뒤 `0`. |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | `0`, 그래프·보고서 갱신, HTML 미생성. 일부 SQL·Groovy 파일 추출 경고는 남음. 로그 `task208-stage1-graphify.log`. |

대상 모듈 `build/` 아래 `stage1-focused-test.log`, `stage1-normalize-test.log`, `stage1-normalized-focused-test.log`, `stage1-normalized-spotless-check.log`와 `test-results/test/TEST-com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest.xml`을 근거로 삼았다. 제외 경로 테스트 접근 오류와 줄바꿈 혼용의 두 중단 지점을 각각 승인받아 복구했다. 첫 중단은 [중단 기록](../../report/2026_12/task_m2_208_report.md)에 남겼으며, 후속 보고 초안은 Worktree에서 보존한다.
