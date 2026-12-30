# #141 Stage 2 완료보고서 — 확인된 후보의 최소 변경

- Issue: [GitHub #141](https://github.com/NowOne/now-msa/issues/141) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task141` · Worktree `../wt/task141/now-msa` · Stage 1 커밋 `c4054cac7`
- 상태: `STAGE_IMPLEMENTING` (Stage 2/3) · Batch 사전 일괄 승인 범위
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

Stage 1에서 근거가 확인된 두 후보만 수정했다. 새 파일은 만들지 않았고, 대체 경로 회귀 테스트는 승인된 기존 `TreeUtilTest.java`에 넣었다.

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/TreeUtil.java` | +32/-1 | 유효 노드가 정확히 `CmPathNode`이고 자식 목록이 null 아닌 정확한 `ArrayList`이며 참조가 모두 다를 때만 직접 연결 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/tree/CmPathNode.java` | +5/-0 | 패키지 전용 `appendValidatedChild` 추가. 공개 `addChild`·`setChildren`은 불변 |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/util/DateUtil.java` | +40/-7 | 두 문자열 패턴 경로를 128개 접근순 LRU로 제한 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/tree/TreeUtilTest.java` | +91/-0 | 하위 클래스·공유 목록·가변 비표준 목록·불변 목록의 기존 계약 회귀 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/util/DateFormatterCachePerformanceTest.java` | +80/-1 | 128 상한·접근 순서·재접근 생존·퇴거 후 동일 결과·무효 패턴 미등록·동시 접근 상한 단언 |

## 2. 구현 내용

### 2.1 트리

- `TreeUtil.toTreeList`의 순서를 유지한다. ID 인덱스 생성 → 순환 검증 → 전체 자식 초기화 → 입력 순서 연결.
- `canAppendDirectly`가 세 조건을 모두 만족할 때만 직접 연결한다.
  1. 노드의 클래스가 정확히 `CmPathNode`(하위 클래스·다른 `PathNode` 구현은 제외)
  2. 자식 목록이 null이 아니고 클래스가 정확히 `ArrayList`
  3. 자식 목록 참조가 서로 다름(동일성 집합으로 대조)
- 조건 중 하나라도 어기면 **전체 조립**을 기존 가상 `parent.addChild(node)` 경로로 되돌린다. 하위 클래스가 재정의한 `addChild`가 호출되는 것도 이 경로에서 보장된다.
- `CmPathNode.appendValidatedChild`는 검증이 끝난 간선을 목록에 한 번만 추가한다. 공개 `addChild`의 null 무시·자기/하위 순환 거부·동일 자식 중복 방지·부모와 동일 ID 자식 무시·동일 ID 형제 허용 동작은 그대로다.

### 2.2 날짜 포매터 캐시

- `FORMATTER_CACHE`를 접근 순서 `LinkedHashMap`(상한 128)으로 바꾸고, 적중 시 접근 순서를 갱신한다. 가득 차면 가장 오래 접근하지 않은 항목을 제거한 뒤 등록한다.
- 조회·생성·퇴거를 동일 모니터에서 처리하고, 포매터 컴파일과 포매팅·파싱은 잠금 밖에서 수행한다. 컴파일 중 다른 스레드가 등록했다면 그 포매터를 재사용한다.
- 상수 포매터 3종과 비캐시 `toTimeMillis(String, String)`은 그대로다. 잘못된 패턴은 캐시하지 않고 기존 예외를 그대로 전달한다. null 패턴의 `NullPointerException`도 유지된다.
- 로캘 규칙을 주석으로 명시했다. 포매터는 최초 사용 시점의 JVM 기본 FORMAT 로캘로 컴파일되고, 퇴거 후 재생성되면 그때의 기본 로캘을 사용한다. 같은 JVM에서 기본 로캘을 바꾸면 퇴거 전후 결과가 달라질 수 있다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| 공유 목록 회귀(제품 변경 전) | PASS | 종료 코드 0, JUnit 1건. 예외 메시지 `Adding child would create a circular tree: C`, 실패 시점 공유 목록에 `B`만 존재 |
| 집중 테스트 4개 클래스 | PASS | 종료 코드 0, JUnit 22건·실패 0·오류 0·건너뜀 0 |
| 격리 JVM 고유 패턴 1,000종 | PASS | 종료 코드 0, JUnit 1건. 캐시 0→128 |
| 모듈 빌드 최초 | FAIL | 종료 코드 1. 줄바꿈 1곳 `spotlessJavaCheck` 지적, 테스트 미실행 |
| 줄바꿈 수동 수정 후 동일 빌드 | PASS | 종료 코드 0, JUnit 68건·실패 0·오류 0·건너뜀 0 |
| 동일 명령 재측정 | PASS | 종료 코드 0, JUnit 22건·실패 0 |
| 오케스트레이터 재검증 | PASS | `./gradlew :now-cm:now-cm-cmm:build --offline` 종료 코드 0, `BUILD SUCCESSFUL in 8s`, JUnit 68건·실패 0·오류 0·건너뜀 0 |
| 허용 범위 대조 | PASS | `git diff --stat` 5개 파일, +239/-9. `build/` 산출물 미표시 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, Graphify, 커밋 미실행 |

### 3.1 전후 비교

트리 중앙값(ns, 참고값). MODEL 값은 계측 카운터가 아니라 계산 모델이며 전후 동일하다.

| 형태 / N | Stage 1 집중 | Stage 2 집중 | Stage 2 재측정 | MODEL (기존 하위 방문 / 형제 비교 / 간선 / 변경 후 연결 / 추가 탐색) |
|---|---:|---:|---:|---|
| STAR 100 | 146,729 | 211,062 | 207,000 | 100 / 4,950 / 100 / 100 / 0 |
| STAR 500 | 1,102,833 | 955,437 | 1,017,750 | 500 / 124,750 / 500 / 500 / 0 |
| STAR 1,000 | 2,969,771 | 1,483,625 | 1,740,792 | 1,000 / 499,500 / 1,000 / 1,000 / 0 |
| CHAIN 100 | 603,416 | 142,645 | 148,395 | 4,950 / 0 / 99 / 99 / 0 |
| CHAIN 500 | 4,851,541 | 215,166 | 229,792 | 124,750 / 0 / 499 / 499 / 0 |
| CHAIN 1,000 | 17,761,625 | 433,375 | 433,000 | 499,500 / 0 / 999 / 999 / 0 |

잎 우선 체인은 큰 폭에서 개선이 뚜렷하다. 별형은 실행별 편차가 커 일관된 개선으로 판단하지 않는다. 시간은 참고값이며 승인 게이트가 아니다.

### 3.2 캐시 엔트리

| 실행 | 고정 8종 | 고유 1,000종 |
|---|---|---|
| Stage 1 격리 | 0→8 | **0→1,000** |
| Stage 2 격리 | — | **0→128** |
| Stage 2 집중 | 0→8 | 8→128 |
| Stage 2 빌드 | 0→8 | 8→128 |

상한 128이 모든 실행에서 지켜진다.

## 4. 위험·미해결·다음 단계

- 위험: 체인 개선은 잎 우선 입력이라는 인위적 형태에서 가장 크게 나타난다. 실제 메뉴 분포는 다를 수 있다.
- 위험: 별형은 시간 편차가 커 개선 여부를 시간으로 단정하지 않는다. 개선의 근거는 탐색 제거 구조와 체인 결과다.
- 위험: 포매터 퇴거 후 재생성 시점의 기본 FORMAT 로캘을 사용한다. 런타임에 기본 로캘을 바꾸는 환경에서는 퇴거 전후 결과가 달라질 수 있다. 주석과 최종 보고서에 명시한다.
- 미해결: `LinkedHashMap` 접근 순서 갱신은 모니터 안에서 수행되므로 동일 모니터 경합은 직렬화된다. 캐시 조회가 지연 경로에 있어 병목이 되는지는 이번 측정 범위 밖이다.
- 미해결: `GsonMapDeserializer` 등 다른 캐시는 범위 밖이다.
- 다음 단계: Stage 3 — 모듈 빌드 재실행, 회귀 기준선 대조, 허용 범위 대조, Graphify 갱신, 최종 결과보고서.

## 5. 승인 상태

Stage 2는 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
