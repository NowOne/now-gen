# #59 청커 recovery 구현 및 실행 검증

## 1. 범위와 결론

- 이전 청커 lane의 terminal failed/task_status unknown 이후 남아 있던 변경을 이어받았다. 이전 lane을 살아 있는 실행으로 취급하거나 그 결과를 성공 증거로 사용하지 않았다.
- 사용자가 전달한 현재 작업 대상은 `local/task59`이며 모든 단계·소스 변경 승인 범위다. 이번 lane에서는 Git 조회/조작을 하지 않았으므로 브랜치·HEAD를 독립 재확인하지 않았다.
- `aiworks/plans/task_m100_59_impl.md` 단계 4의 청커 계약과 `aiworks/tech/task_m100_59_baseline.md`를 읽고, 기존 `ChunkAccumulator`/`ParentChildStreamingChunker`의 order 변경 및 `ChunkOrderContractTest`를 유지했다. 소스 의미를 재작성하지 않았다.
- 누락되어 기존 order 테스트가 참조하던 `ChunkMetadataCompatibilityTest`와 character splitter helper를 추가하고 metadata 비간섭·직접 기대값 검증을 완성했다.
- **집중 실행: 99개 모두 통과. 전체 chunker-default: 141개 중 140개 통과, 기존 NameVersion 실패 1개만 재현. 신규 회귀 실패 0개.** 전체 Gradle 명령은 **BUILD FAILED / exit 1**이며 전체 성공으로 표시하지 않는다.
- `now-ncf-chunker:test`는 **NO-SOURCE**다. 이 모듈의 accumulator는 chunker-default의 테스트에서 직접/Default 경로를 통해 검증했으며 NO-SOURCE 자체를 테스트 통과로 해석하지 않는다.
- FLM codec은 별도 recovery lane 소유이며 최종 포맷→저장→decode→chunk 파이프라인은 상위 통합 담당자 소유다. 이번 결과는 청커 범위의 증거다.

## 2. 실제 변경 및 확인

| 파일 | 처리 |
|---|---|
| `now-ncf/now-ncf-chunker/src/main/java/com/nowone/ncf/chunker/support/ChunkAccumulator.java` | 기존 비음수·유일·증가 검사 및 성공 후 seen/lastOrder 갱신을 유지. 변경 파일 한정 formatter 적용 |
| `now-ncf/now-ncf-chunker-default/src/main/java/com/nowone/ncf/chunk/impl/ParentChildStreamingChunker.java` | 기존 문서/session 전역 order 검사 및 성공 후 갱신을 유지. heading child reset/cache prune보다 먼저 검사하는 구조 유지. 변경 파일 한정 formatter 적용 |
| `now-ncf/now-ncf-chunker-default/src/test/java/com/nowone/ai/chunk/ChunkOrderContractTest.java` | 이전 lane의 30개 검증 유지. 변경 파일 한정 formatter 적용 |
| `now-ncf/now-ncf-chunker-default/src/test/java/com/nowone/ai/chunk/ChunkMetadataCompatibilityTest.java` | 신규 40개 검증 및 기존 order 테스트가 참조하는 `splitByCharacters` helper 추가 |
| `aiworks/tech/task_m100_59_chunker.md` | 이번 실행·XML 집계·실패 delta·한계 기록 |

### Order 계약: 30개

- Default 동기/native stream, ParentChild 동기/native stream에서 음수·중복·역행을 직접 거부한다.
- `0,1,2` 및 nonzero/sparse `5,9,20`을 받아 content·orders·tokenCount를 직접 확인한다. 신규 metadata 테스트도 네 경로에 sparse 입력을 공급한다.
- 빈 Text/Break/불투명 Block도 문서 order 검사를 우회하지 못한다.
- splitter가 order 20 입력에서 실패한 뒤 order 9 및 다시 order 20이 성공한다. 실패 입력이 순서를 앞당기거나 예약하지 않았음을 content·refs로 확인한다. accumulator 직접 경로도 포함한다.
- target/max flush 및 Parent flush/cache prune 이후 order 검사, finish 이후 accept/재finish 거부를 확인한다.
- heading child accumulator 교체 이후에도 이전 order를 거부하고 정상 heading/tail의 parent 내용·index·parentIndex를 직접 확인한다.

### Metadata 비간섭 및 직접 기대값: 40개

1. **경로 동등성 24개**: 네 경로 × `splitOnParentChange` true/false × wide/small/heading-reset 입력 조건.
   - Text/Heading/Table/Sheet/Image/Break/Video/Audio, 빈 Text, 마지막 residual을 포함한다.
   - 동일 payload/ID/parent/order/location에 빈 metadata와 중첩 Map/List/boolean metadata를 각각 공급한다.
   - metadata에는 큰 본문 유사 값과 `chunker`, `role`, `characterCount`, `parentBlockIds`, `childCount`, `parentContentSource` 충돌 키도 넣는다.
   - `ChunkDTO.Info` record 전체 비교로 content·tokenCount·BlockRef·IDs/orders·start/endLocation·index/type/parentIndex·청커 metadata가 모두 불변임을 검증한다.
   - 각 경로의 동기/native stream 상대 경로와도 전체 결과를 비교한다. 원본 `sourceOnly`/`format` metadata가 Chunk metadata 또는 content로 복제되지 않음을 명시적으로 확인한다.
2. **경계 직접값 8개**: 네 경로 × 기본 true/명시적 false.
   - 기존 3인자 Options 생성자의 기본 true를 사용한다.
   - true 기대값은 `AAA\n\nBBB`, `CCC\n\nDDD`다. 이전 parent의 overlap이 다음 parent 경계를 넘지 않는다.
   - false 기대값은 `AAA\n\nBBB`, `BBB\n\nCCC`, `CCC\n\nDDD`다. opt-out에서 정상 overlap은 유지한다.
   - 각 payload의 refs/IDs/orders/locations/tokens/index/type/parentIndex 및 역할·parent IDs metadata를 직접 확인한다. Parent는 원문 `AAA\n\nBBB\n\nCCC\n\nDDD`로 재구성되어 overlap이 중복되지 않고 `parentContentSource=BLOCK`이다.
3. **Text split 직접값 4개**: 네 경로에서 `abcdefghij` → `abcdef`(0..6), `efghij`(4..10), 빈 parent 경계 뒤 `XY`(0..2) residual.
   - content·정확한 offset·추적 위치·tokens·index/parentIndex·역할 metadata를 확인한다. Parent는 `abcdefghij\n\nXY`로 원문 재구성한다.
4. **구조형 직접값 4개**: 네 경로에서 Table header가 `H\nABCDE`, `H\nFGHIJ`에 반복되고, 서로 다른 이미지 ID의 `[IMAGE]` 두 개가 모두 남는다.
   - 구조형 refs는 0/0이다. 이미지 null Location은 그대로 유지하며 Table 위치를 Parent start/end로 유지한다.
   - Parent의 직접 기대값은 `H\nABCDE\n\nH\nFGHIJ\n\n[IMAGE]\n\n[IMAGE]`, `parentContentSource=CHILD_DEDUP`이다. fallback에서 반복 header/image가 삭제되지 않는다.

기존 `ProvenanceValidationTest` 19개, `ParentBlockHierarchyChunkingTest` 6개, `ParentChildStructuredContentPreservationTest` 4개도 집중 선택에 포함해 offset fail-fast·부모 경계·큰 구조형 payload 보존 회귀를 함께 실행했다. 공유 parser/core, 의존성, 프레임워크, Block→Chunk metadata 복사 로직을 추가하지 않았다.

## 3. 실제 명령과 결과

작업 디렉터리: `D:\now_works\now-msa`. 각 Gradle 실행 전 대상 부모 디렉터리의 `Test-Path -LiteralPath` 결과 True를 확인했다. 실행은 현재 partial changes 작업 트리 상태이며 Git revision 재확인은 하지 않았다.

### 3.1 변경 파일 한정 formatter

```powershell
.\gradlew.bat :now-ncf:now-ncf-chunker:spotlessJavaApply :now-ncf:now-ncf-chunker-default:spotlessJavaApply "-PspotlessIdeHook=D:/now_works/now-msa/now-ncf/now-ncf-chunker/src/main/java/com/nowone/ncf/chunker/support/ChunkAccumulator.java,D:/now_works/now-msa/now-ncf/now-ncf-chunker-default/src/main/java/com/nowone/ncf/chunk/impl/ParentChildStreamingChunker.java,D:/now_works/now-msa/now-ncf/now-ncf-chunker-default/src/test/java/com/nowone/ai/chunk/ChunkOrderContractTest.java,D:/now_works/now-msa/now-ncf/now-ncf-chunker-default/src/test/java/com/nowone/ai/chunk/ChunkMetadataCompatibilityTest.java" --console=plain
```

- **exit 0 / BUILD SUCCESSFUL**, 22초.
- IDE hook에서 지정한 네 파일에 `IS DIRTY`가 출력되고 실제 source formatting이 반영되었다. 일반 `spotlessJavaApply` task는 hook 모드에서 SKIPPED로 표시된다. 이는 테스트 skip이나 전체 모듈 format 실행 증거가 아니다.
- 다른 파일을 대상으로 formatter를 실행하지 않았다.

### 3.2 집중 테스트

```powershell
.\gradlew.bat :now-ncf:now-ncf-chunker-default:test --tests '*ChunkOrderContractTest' --tests '*ChunkMetadataCompatibilityTest' --tests '*ProvenanceValidationTest' --tests '*ParentBlockHierarchyChunkingTest' --tests '*ParentChildStructuredContentPreservationTest' --console=plain
```

- **exit 0 / BUILD SUCCESSFUL**, 37초. 두 청커 운영 소스 및 신규 테스트 컴파일 완료, test task 실제 실행.
- Python UTF-8 `xml.etree.ElementTree`로 `now-ncf/now-ncf-chunker-default/build/test-results/test/TEST-*.xml`을 집계했다. **XML 5개 / tests 99 / failures 0 / errors 0 / skipped 0**.
- suite timestamp 범위(UTC): `2026-10-01T21:25:28.146Z`~`2026-10-01T21:25:29.332Z`(한국시간 2026-10-02).

| 집중 suite | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| ChunkMetadataCompatibilityTest | 40 | 0 | 0 | 0 |
| ChunkOrderContractTest | 30 | 0 | 0 | 0 |
| ParentBlockHierarchyChunkingTest | 6 | 0 | 0 | 0 |
| ParentChildStructuredContentPreservationTest | 4 | 0 | 0 | 0 |
| ProvenanceValidationTest | 19 | 0 | 0 | 0 |
| **합계** | **99** | **0** | **0** | **0** |

### 3.3 두 청커 모듈 전체 테스트

```powershell
.\gradlew.bat :now-ncf:now-ncf-chunker:test :now-ncf:now-ncf-chunker-default:test --console=plain
```

- **exit 1 / BUILD FAILED**, 11초. chunker-default test task 실제 실행(UP-TO-DATE가 아님).
- chunker의 compileTestJava/processTestResources/test는 NO-SOURCE. XML 수 0.
- 동일 Python XML 집계: chunker-default **XML 13개 / tests 141 / failures 1 / errors 0 / skipped 0 / 통과 140**.
- suite timestamp 범위(UTC): `2026-10-01T21:26:30.975Z`~`2026-10-01T21:26:32.025Z`.

| 전체 suite | tests | failures |
|---|---:|---:|
| ChunkAccumulatorTest | 16 | 0 |
| ChunkConsistencyTest | 6 | 0 |
| ChunkMetadataCompatibilityTest | 40 | 0 |
| ChunkOrderContractTest | 30 | 0 |
| DefaultDocumentChunkerTest | 4 | 0 |
| DefaultStreamingChunkerTest | 2 | 0 |
| ParentBlockHierarchyChunkingTest | 6 | 0 |
| ParentChildDocumentChunkerTest | 2 | 0 |
| ParentChildStreamingChunkerTest | 2 | 0 |
| ParentChildStructuredContentPreservationTest | 4 | 0 |
| ParentChildSyncStreamingEquivalenceTest | 5 | 1 |
| ProvenanceValidationTest | 19 | 0 |
| StreamingChunkSubscriberTest | 5 | 0 |
| **합계** | **141** | **1** |

모든 전체 suite의 errors/skipped는 0이다. XML/HTML 경로:

- `now-ncf/now-ncf-chunker-default/build/test-results/test/`
- `now-ncf/now-ncf-chunker-default/build/reports/tests/test/index.html`

전체 실행이 집중 실행 XML/HTML을 덮어쓰므로 집중 수치·시각·suite별 결과는 위 표에 별도 보존했다. 별도 로그 파일을 만들지 않았으며 명령·결과는 이번 터미널 출력과 본 문서에 기록했다. 실행 중 Gradle native access/deprecation 경고는 있었지만 테스트 실행을 막지 않았다.

## 4. 기준선 비교 및 정확한 실패

| 항목 | 구현 전 기준선 | 이번 전체 실행 | delta |
|---|---:|---:|---:|
| chunker-default tests | 71 | 141 | +70(order 30 + metadata 40) |
| 통과 | 70 | 140 | +70 |
| failures | 1 | 1 | 0 |
| errors / skipped | 0 / 0 | 0 / 0 | 0 / 0 |
| chunker test | NO-SOURCE | NO-SOURCE | 동일 |

유일한 실패는 기준선과 클래스·메서드·기대값·실제값·소스 위치가 동일하다.

- 식별자: `com.nowone.ai.chunk.ParentChildSyncStreamingEquivalenceTest.chunkerNameAndVersionMatchSynchronous()`.
- XML testcase name: `chunkerNameAndVersionMatchSynchronous()`.
- 예외: `org.opentest4j.AssertionFailedError`.
- 기대값: `"ParentChildDocumentChunker"` / 실제값: `"ParentChildStreamingChunker"`.
- 위치: `ParentChildSyncStreamingEquivalenceTest.java:140`.
- XML: `TEST-com.nowone.ai.chunk.ParentChildSyncStreamingEquivalenceTest.xml`(tests 5, failures 1).

이는 기존 SPI name assertion 실패이며 신규 content/refs/parentIndex 회귀로 확대 해석하지 않는다. 사용자 지시에 따라 무관한 name/version 문제는 수정하지 않았다.

## 5. 한계 및 상위 인계

- `lastOrder`/seen 갱신은 입력 처리 성공 후에만 수행한다. 실패 이후 전체 내부 상태의 transaction rollback, 이미 방출된 streaming prefix rollback은 보장하지 않는다. 테스트는 순서 미예약을 검증하며 그 이상을 주장하지 않는다.
- metadata 비간섭은 기존 청킹 대상/정책 유지다. Video/Audio를 새 content 지원 대상으로 바꾸지 않고 혼합 입력의 기존 무출력 동작이 metadata 때문에 바뀌지 않음을 비교했다.
- 포맷별 원본 metadata의 정확성, 실제 JSON 저장/복원, FLM order 정책, 최종 포맷 파이프라인은 이번 청커 fixture 검증으로 대신하지 않는다. 별도 lane/상위 담당자가 판정한다.
- 전체 빌드/다른 모듈 테스트·Git·graphify·전체 모듈 formatter를 실행하지 않았다. 허용 범위 밖 문서나 shared parser/core/deps를 수정하지 않았다.
- 이번 청커 범위에서 모호한 source recovery 의미를 추측해 새 정책을 추가한 사항은 없다. 상위 최종 통합에서는 기존 NameVersion 실패를 유지한 BUILD FAILED 상태와 신규 70개 통과를 분리하여 보고해야 한다.
