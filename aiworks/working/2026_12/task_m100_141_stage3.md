# #141 Stage 3 완료보고서 — 통합 검증·Graphify·최종 결과

- Issue: [GitHub #141](https://github.com/NowOne/now-msa/issues/141) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task141` · Worktree `../wt/task141/now-msa` · 기준 `feae5f1da`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 사전 일괄 승인(수행계획서 v1 §3, 구현계획서 v1)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `graphify`

## 1. 변경 범위 전체

| 종류 | 파일 | 커밋 |
|---|---|---|
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java` | `7262224e0` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/CmPathNode.java` | `7262224e0` |
| 소스 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/DateUtil.java` | `7262224e0` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeAssemblyPerformanceTest.java` (신규) | `c4054cac7` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/DateUtilTest.java` (신규) | `c4054cac7` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/DateFormatterCachePerformanceTest.java` (신규·확장) | `c4054cac7`, `7262224e0` |
| 테스트 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeUtilTest.java` (확장) | `c4054cac7`, `7262224e0` |
| 보고 | `aiworks/working/2026_12/task_m100_141_stage{1,2,3}.md` | 각 Stage 커밋 |

공개 API 시그니처, 의존성·빌드 설정, DBML, 다른 모듈은 변경하지 않았다. 새 테스트 파일은 Stage 2 이후 추가하지 않았다.

## 2. 통합 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. `spotlessCheck`·`test` 포함 |
| JUnit XML 합계 | PASS | 68건·실패 0·오류 0·건너뜀 0 |
| 회귀 기준선 대조 | PASS | 착수 기준선 51건 통과·실패 0 → 68건 통과·실패 0. 기존 건 결과 불변, 신규 17건 통과 |
| `:now-cm:now-cm-cmm:build --dry-run` | PASS | 종료 코드 0. 태스크 그래프는 `now-cm-cmm`만 포함, GenTest·생성 태스크 없음 |
| 허용 파일 대조 | PASS | `git status --porcelain`에서 미추적 계획서 2개만 확인. 소스·테스트 변경은 Stage 커밋에 포함되어 작업 트리에 남지 않음 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 코드 0. `graphify-out/graph.json`·`GRAPH_REPORT.md` 갱신(38638 노드, 92231 엣지), HTML 미생성 |
| 금지 동작 | NOT_RUN | `:now-cm:now-cm-gen:test`, `spotlessApply`, 저장소 전체 `build`, `git push`·`merge`, Issue 조작, 운영 DDL·운영 DB 접근 |

`graphify-out/`은 `.gitignore` 대상이므로 커밋 대상이 아니다. 구현계획서 §3의 승인 항목에 따라 해당 디렉터리에 자동 생성된 로컬 메타데이터·캐시 파일을 허용했고, 커밋하지 않았다.

## 3. 해결된 문제

- 트리 조립에서 간선마다 하위 트리를 다시 탐색하던 동작을 제거했다. 검증이 끝난 간선은 한 번씩만 연결한다. 적용 조건은 세 가지(표준 `CmPathNode`, null 아닌 표준 `ArrayList` 자식 목록, 목록 참조가 서로 다름)를 모두 만족할 때뿐이며, 하나라도 어기면 조립 전체가 기존 가상 `addChild` 경로로 돌아간다.
- 날짜 포매터 캐시가 사용자 패턴마다 무제한으로 쌓이던 동작을 128개 접근순 LRU로 제한했다. 고정 포매터 상수와 비캐시 `toTimeMillis(String, String)` 경로는 그대로다.

## 4. 남은 위험과 미검증 항목

- **측정값의 성격**: 합성 입력(별형·잎 우선 체인) 기준이며 운영 트래픽을 대표하지 않는다. 시간은 참고값이고 승인 게이트가 아니다. 체인 개선이 가장 큰 것은 잎 우선 입력이라는 인위적 형태 때문이다. 별형은 실행별 편차가 커 시간으로 개선을 단정하지 않는다.
- **로캘 규칙**: 포매터는 최초 사용 시점의 JVM 기본 FORMAT 로캘로 컴파일되고, 상한 초과로 퇴거된 뒤 재생성되면 그때의 기본 로캘을 사용한다. 같은 JVM에서 기본 로캘을 런타임에 바꾸는 환경에서는 퇴거 전후 결과가 달라질 수 있다. `DateUtil`에 주석으로 명시했다.
- **캐시 조회 지연**: 접근 순서 갱신이 모니터 안에서 수행되므로 동일 모니터 경합은 직렬화된다. 캐시 조회가 지연 경로에 병목이 되는지는 이번 측정 범위 밖이다.
- **미사용·다른 캐시**: `GsonMapDeserializer` 등 다른 캐시는 범위 밖이다.
- **미검증**: 외부 publish 소비자의 실제 동작, 저장소 전체 빌드와 운영 배포 환경의 클래스패스·성능 영향.

## 5. 승인 상태와 다음 단계

- Stage 1~3은 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`)으로 처리했다.
- 최종 결과보고서 승인을 요청한다. 승인 후 `local/devel` 통합, `devel` push, GitHub #141 종료는 각각 별도 승인 대상이다.
