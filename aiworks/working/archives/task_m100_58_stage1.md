# 단계 완료 보고서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 Stage 1

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 | #58 |
| 마일스톤 표기 / 브랜치 | m100 / local/task58 |
| 단계 | 1 — 공통 계층 검증과 관계 상태 계산 |
| 대상 모듈 | now-ncf-parser |
| 작성일 | 2026-09-30 |
| 상태 | 단계 1 구현·검증·그래프 갱신 및 결과 승인 완료. 2026-09-30 단계 1 커밋·단계 2 진행 승인. |

## 2. 승인 및 범위

- 수행계획서: `aiworks/plans/task_m100_58.md` 승인 완료.
- 구현계획서: `aiworks/plans/task_m100_58_impl.md`와 단계 1 소스·테스트 구현 승인 완료.
- 이번 단계는 공통 관계 검증과 상태 계산만 구현했다.
- Parser 완료·취소·예외 처리, 커스텀 Block 구조 복사, 포맷별 Heading/List/Table 생성, Chunk NPE 수정은 다음 단계의 범위이며 진행하지 않았다.
- 소스·테스트·문서는 작업지시자가 승인한 단계 1 커밋 대상으로 함께 관리한다. GitHub 이슈 수정·종료, merge·push는 수행하지 않았다.

## 3. 구현 내용

### 3.1 제한 설정

`BlockHierarchyLimits`를 추가했다. 불변 설정과 기존 기본 생성자를 유지하면서 resolver에 설정을 주입할 수 있다.

| 제한 | 기본값 | 처리 |
|---|---:|---|
| 부모 깊이 | 64 | Root=0. 64 허용, 65부터 정상 종료 검증에서 거부 |
| Heading level | 32 | parent 탐색 전에 초과를 거부. 명시적 부모가 있어도 검사 |
| List level | 63 | 0 기반. 초과를 거부하고 무음 clamp하지 않음 |

유효하지 않은 설정은 생성 시 거부한다. depth=0 설정은 Root만 허용하는 정책으로 지원한다.

### 3.2 문서/session 전체 관계 검증

`BlockHierarchyValidator`를 추가하고 `DefaultBlockHierarchyResolver.Session`에 연결했다.

- 수신 시 중복 ID/order, 공백 부모 ID, 자기참조를 거부한다.
- 직접 validator를 호출할 때는 ID 보완된 Canonical Block을 요구한다. Resolver는 기존 `block-{order}` 생성 규칙을 유지한다.
- 이미 제공된 ID/parent는 trim·재발급·임의 null 보정 없이 보존한다.
- 전방 부모 참조는 수신 시 허용하고 `finish()`에서 부모 존재를 확인한다.
- 반복형 경로 탐색과 계산된 깊이 재사용으로 순환 및 최대 깊이를 확인한다. 부모 체인을 재귀 호출하지 않는다.
- ID·order·parent·계산 상태만 보관하며 Block 본문·이미지 바이너리는 보관하지 않는다. 메모리 비용은 문서 관계 수에 비례한다.
- 검증에 실패한 수신은 ID/order 등록 및 계층 상태 갱신 전에 거부하여 기존 상태를 훼손하지 않는다.
- 각 `open()`은 별도 validator·state를 생성하므로 문서 간 ID·부모 상태를 공유하지 않는다.

### 3.3 공통 계층 상태

`BlockHierarchyState`로 기존 Heading 계산을 분리했다.

- TITLE을 만나면 Heading/List 상태를 초기화하고 새 TITLE 범위를 시작한다.
- Heading은 현재 목록에서 가장 가까운 낮은 level을 부모로 사용하고, 없으면 TITLE로 연결한다. 가짜 중간 Heading을 만들지 않는다.
- List 항목은 가장 가까운 낮은 listLevel 항목을 부모로 사용한다. 형제 항목은 같은 상위 항목 또는 Section 부모로 연결한다.
- 비목록 본문·Heading·TITLE·Break는 활성 List 항목 상태를 해제한다.
- PAGE_BREAK는 Heading/TITLE 상태를 유지한다.
- SECTION_BREAK는 Heading을 해제하고 TITLE만 유지한다. TITLE이 없으면 이후 본문은 Root 부모(null)다.
- UNKNOWN 입력의 null 부모를 임의의 Heading 관계로 보완하지 않는다.
- `NavigableMap.lowerEntry()`로 실제 존재하는 낮은 level을 탐색한다.

포맷별 `HeadingBlockHierarchy`의 공유 도구 연결은 이후 포맷 단계에서 수행한다. 이번 단계에서 모든 포맷의 중복 계산이 제거됐다고 주장하지 않는다.

## 4. 관련 파일

| 파일 | 변경 |
|---|---|
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyLimits.java` | 제한 설정·Heading/List 입력 검사 신규 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyValidator.java` | 문서/session 단위 관계 검증 신규 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/BlockHierarchyState.java` | TITLE/Heading/List/Break 공통 상태 신규 |
| `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/impl/DefaultBlockHierarchyResolver.java` | 설정·validator·state 조합 및 종료 검증 연결 |
| `now-ncf/now-ncf-parser/src/test/java/com/nowone/ncf/parser/structure/BlockHierarchyValidatorTest.java` | 관계 검증·전방 참조·깊이·문서 격리 테스트 신규 |
| `now-ncf/now-ncf-parser/src/test/java/com/nowone/ncf/parser/structure/DefaultBlockHierarchyResolverTest.java` | 기존 기대값 유지와 level·List·Break·payload 회귀 확장 |

계획서 승인 상태와 오늘 할일을 갱신했다. 저장소 밖의 선행 임시 재현 파일은 이번 소스 변경에 포함하지 않는다.

## 5. 검증 결과

### 5.1 동작별 실패 재현 → 수정 확인

중복 ID, 없는 전방 부모, 자기참조, 순환, 깊이 초과, 공백 부모, 중복 order, Heading/List 제한, List 직접 부모, SECTION_BREAK 및 UNKNOWN 동작을 공개 Resolver/Session 경로에서 순차 테스트했다.

각 결함을 테스트로 재현한 뒤 최소 구현을 추가하고 해당 테스트·관련 회귀를 실행했다. 초기 실패는 의도된 재현이며 최종 실행 결과와 구분한다.

### 5.2 최종 core 테스트

```bash
./gradlew :now-ncf:now-ncf-parser:test --console=plain
```

결과: **BUILD SUCCESSFUL. 총 61개 테스트 통과, 실패·오류·skip 없음.**

| 테스트 | 실행 | 실패 |
|---|---:|---:|
| BlockHierarchyValidatorTest | 27 | 0 |
| DefaultBlockHierarchyResolverTest | 19 | 0 |
| 기존 BackpressurePublisherTest | 13 | 0 |
| 기존 StreamingLevelTest | 2 | 0 |
| 합계 | 61 | 0 |

선행 core 17개에서 44개 검증 사례를 추가했다. 검증 사례 수에는 parameterized test의 각 입력이 포함된다.

주요 증거:

- 63·64·65·10,000 깊이 체인: Root=0과 최대 깊이를 확인했다. 10,001개 Block 체인은 StackOverflow 없이 제한 위반으로 거부했다.
- 2·3·1,000개 노드 순환: 정상 종료 시 순환 오류를 검출했다.
- 5,000개 자식이 공통 부모를 갖는 정상 관계: 모두 허용했다. 정량 실행 성능을 보장하는 결과는 아니다.
- 가상 입력 배치 사이의 Table 부모 참조: child/sibling이 먼저 도착하고 Table이 뒤에 도착해도 순서 변경 없이 정상 검증됐다.
- 명시적 부모가 있는 매우 큰 Heading/List level: 탐색 전에 거부됐고, 거부된 Block의 order를 재사용할 수 있었다.
- 문서 격리, 합성/제공 ID 충돌, payload·attributes·location 보존, 레벨 건너뛰기 및 두 Break 정책을 직접 기대값으로 확인했다.

### 5.3 빌드·소비 모듈 컴파일

```bash
./gradlew :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-parser-default:compileJava :now-ncf:now-ncf-processing:compileJava --console=plain
```

결과: **BUILD SUCCESSFUL.** parser 빌드와 parser-default·processing 소비 모듈 컴파일을 확인했다. 이후 테스트 보강 후 core 전체 테스트를 재실행해 위 61개 결과를 확인했다.

parser-default·chunker-default 전체 테스트는 이번 단계에서 재실행하지 않았다. 선행 6건·20건 실패를 해소했거나 전체 흐름이 통과했다고 기록하지 않는다.

### 5.4 정적 확인·그래프

- `git diff --check`: 통과.
- `graphify update .`: 최종 소스·테스트 변경 반영 완료. 3,188개 파일을 처리하여 48,675개 노드·92,477개 관계·4,344개 커뮤니티의 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다.
- graphify의 기존 추출 데이터 필수 label 누락 등 225건 경고가 표시됐다. 이 경고의 정정은 이번 이슈 범위가 아니다. 전체 노드 수가 HTML 시각화 한도 5,000개를 초과하여 `graph.html` 생성은 생략됐다.
- 단계 결과 보고 시 stage·commit·merge·push는 수행하지 않았다. 이후 2026-09-30 작업지시자가 단계 1 커밋과 단계 2 진행을 승인했다. merge·push 승인은 포함하지 않는다.

## 6. 남은 범위와 현재 사용상 제한

1. `BlockHierarchyProcessor`와 Streaming base는 아직 기존 finally/완료 이벤트 위치에서 `finish()`를 호출한다. 원래 예외 보존, DocumentCompleted 이전 검증, 취소 처리와 정확히 한 번 finish는 **단계 2**에서 수정한다.
2. 커스텀 Block 복사 SPI·불투명 객체 원본 보존은 아직 구현하지 않았다. **단계 2**의 검증 범위다.
3. 빈 HTML Heading의 고아 참조와 직접 포함 관계를 만드는 포맷별 수정은 아직 하지 않았다. 강화된 core 검증이 기존 포맷 결함을 종료 시 검출할 수 있으므로 **단계 3·4**까지 확인해야 한다.
4. 이미지 null storeRef NPE 및 Chunk 본문·provenance 통합 회귀는 **단계 5**에서 수행한다.
5. 이번 단계의 완료는 공통 계층 처리의 완료이며 Parse → Block → Chunk 전체 이슈 완료 또는 배포 가능성의 보장이 아니다.

## 7. 다음 단계 및 승인 요청

다음은 단계 2: **정상 완료 검증과 커스텀 Block 호환성**이다.

- 2026-09-30 작업지시자가 본 단계 결과, 단계 1 소스·테스트·보고서 및 작업 문서 커밋, 단계 2 구현을 승인했다.
- 단계 1 변경을 커밋한 뒤 단계 2를 진행한다.
- 단계 2 이후의 구현·커밋·이슈 종료에는 별도 승인이 필요하다.
