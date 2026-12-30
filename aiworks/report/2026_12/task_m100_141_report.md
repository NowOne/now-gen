# #141 최종 결과보고서 — 트리 조립·날짜 포매터 캐시 성능 검증

- Issue: [GitHub #141](https://github.com/NowOne/now-msa/issues/141) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task141` · Worktree `../wt/task141/now-msa` · 기준 `feae5f1da`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `HIGH`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

평가(`docs/evaluation/reports/projects/now-cm-cmm/2026-12-02.md`)에서 F-05로 확인된 트리 조립의 반복 탐색과 날짜 포매터 캐시 무제한 증가를 측정하고, 근거가 확인된 두 곳만 수정했다.

| 목표 | 결과 |
|---|---|
| 대표 입력에서 조립 시간·캐시 증가 측정 | 달성. 합성 별형·잎 우선 체인 100/500/1,000과 날짜 패턴 시나리오로 측정 |
| 병목이 확인되면 중복 탐색·캐시 범위만 조정 | 달성. 두 후보 모두 근거 확인 후 최소 변경 적용. 확인되지 않은 후보 없음 |
| 순환 방지·날짜 변환 계약 유지 | 달성. 공개 `addChild`·`setChildren` 불변, 대체 경로 회귀 8건 포함 모듈 68건 통과·실패 0 |

## 2. 측정 결과와 변경

### 2.1 트리 조립 (F-05)

Stage 1 기준선에서 확인한 탐색량은 계산 모델이며 계측 카운터가 아니다.

| 형태 / N | 기존 하위 방문(모델) | 기존 형제 비교(모델) | Stage 1 중앙값(ns) | Stage 2 중앙값(ns) |
|---|---:|---:|---:|---:|
| STAR 100 | 100 | 4,950 | 146,729 | 207,000 |
| STAR 500 | 500 | 124,750 | 1,102,833 | 1,017,750 |
| STAR 1,000 | 1,000 | 499,500 | 2,969,771 | 1,740,792 |
| CHAIN 100 | 4,950 | 0 | 603,416 | 148,395 |
| CHAIN 500 | 124,750 | 0 | 4,851,541 | 229,792 |
| CHAIN 1,000 | 499,500 | 0 | 17,761,625 | 433,000 |

변경 후 추가 하위 탐색은 모든 크기에서 0회다. 시간은 참고값이며 승인 게이트가 아니다. 별형은 실행별 편차가 커 시간으로 개선을 단정하지 않는다.

변경 내용: `TreeUtil.toTreeList`가 ID 인덱스 생성 → 순환 검증 → 전체 자식 초기화 → 입력 순서 연결 순서를 유지하되, 유효 노드가 정확히 `CmPathNode`이고 자식 목록이 null 아닌 정확한 `ArrayList`이며 목록 참조가 서로 다를 때만 검증된 간선을 한 번씩 직접 연결한다. 하나라도 어기면 조립 전체가 기존 가상 `addChild` 경로로 돌아간다. `CmPathNode`에는 패키지 전용 `appendValidatedChild`만 추가했고 공개 `addChild`·`setChildren`은 불변이다.

### 2.2 날짜 포매터 캐시 (F-05)

| 시나리오 | Stage 1 | Stage 2 |
|---|---:|---:|
| 고정 8종 반복 (격리 JVM) | 0→8 | 0→8 |
| 고유 1,000종 (격리 JVM) | 0→**1,000** | 0→**128** |
| 고유 1,000종 (모듈 빌드) | 8→1,008 | 8→128 |

변경 내용: `FORMATTER_CACHE`를 128개 접근순 `LinkedHashMap`으로 바꾸고, 조회·생성·퇴거를 동일 모니터에서 처리하며 포매터 컴파일과 포매팅·파싱은 잠금 밖에서 수행한다. 상수 포매터 3종과 비캐시 `toTimeMillis(String, String)`은 그대로다. 잘못된 패턴은 캐시하지 않고 기존 예외를 그대로 전달한다.

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java` | +32/-1 | `7262224e0` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/CmPathNode.java` | +5/-0 | `7262224e0` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/DateUtil.java` | +40/-7 | `7262224e0` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeAssemblyPerformanceTest.java` | 신규 | `c4054cac7` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/DateUtilTest.java` | 신규 | `c4054cac7` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/DateFormatterCachePerformanceTest.java` | 신규 후 확장 | `c4054cac7`, `7262224e0` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeUtilTest.java` | 확장 | `c4054cac7`, `7262224e0` |
| `aiworks/working/2026_12/task_m100_141_stage{1,2,3}.md` | 신규 | 각 Stage 커밋 |
| `aiworks/plans/2026_12/task_m100_141{,_impl}.md`, `aiworks/todos/2026_12/todo_20261202.md` | 신규·갱신 | Stage 3 커밋 |

공개 API 시그니처, 의존성·빌드 설정, DBML, 다른 모듈 변경 없음.

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. JUnit 68건·실패 0·오류 0·건너뜀 0 |
| `:now-cm:now-cm-cmm:build --dry-run --offline` | PASS | 종료 코드 0. GenTest·생성 태스크 없음 |
| 회귀 기준선 | PASS | 51건 → 68건, 실패 0. 기존 건 결과 불변, 신규 17건 통과 |
| 공유 목록 순환 케이스 | PASS | 제품 변경 전후 동일하게 `IllegalArgumentException("Adding child would create a circular tree: C")` |
| 대체 경로 회귀 | PASS | 하위 클래스의 가상 `addChild` 호출, 공유 목록 조립·순환 거부, 가변 `LinkedList` 조립, 불변 목록의 기존 `UnsupportedOperationException` |
| 캐시 상한·퇴거 회귀 | PASS | 128 상한, 접근 순서, 재접근 생존, 퇴거 후 동일 결과, 무효 패턴 미등록, 동시 접근 상한 |
| `git diff --check` | PASS | 공백 오류 없음 |
| Graphify 갱신 | PASS | 종료 코드 0, 38638 노드, HTML 미생성 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL | NOT_RUN | 금지 동작 |

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "#141 수행계획서 v1을 Batch 모드로 승인", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋, Graphify 로컬 부산물 범위 | 작업지시자 "승인", 2026-12-02 |
| Stage 1 | 기준선·합성 입력 측정 및 계약 검증 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 확인된 후보의 최소 변경과 비교 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서 2회이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **측정의 대표성**: 합성 입력 기준이며 운영 트래픽을 대표하지 않는다. 체인의 큰 개선은 잎 우선 입력이라는 인위적 형태 때문이다. 별형은 실행별 편차가 커 시간으로 개선을 단정하지 않는다.
- **로캘 규칙**: 포매터는 최초 사용 시점의 JVM 기본 FORMAT 로캘로 컴파일되고, 상한 초과로 퇴거된 뒤 재생성되면 그때의 기본 로캘을 사용한다. 같은 JVM에서 기본 로캘을 런타임에 바꾸는 환경에서는 퇴거 전후 결과가 달라질 수 있다. `DateUtil`에 주석으로 명시했다.
- **캐시 조회 지연**: 접근 순서 갱신이 모니터 안에서 수행되므로 동일 모니터 경합은 직렬화된다. 캐시 조회가 지연 경로 병목이 되는지는 측정 범위 밖이다.
- **미사용·다른 캐시**: `GsonMapDeserializer` 등 다른 캐시는 범위 밖이다.
- **미검증**: 외부 publish 소비자의 실제 동작, 저장소 전체 빌드, 운영 배포 환경의 성능·동작 영향.

## 7. 최종 판정

Stage 1~3의 수락 기준을 충족했고 신규 테스트 실패·회귀 초과 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 측정 대표성·로캘 규칙·외부 소비자 영향은 미검증 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #141 종료 (별도 승인)
