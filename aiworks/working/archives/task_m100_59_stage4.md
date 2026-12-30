# #59 단계 4 완료보고 — 저장 JSON 코덱과 청커 호환성

## 1. 승인·범위·판정

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 | #59 / m100 |
| 작성일 | 2026-10-02 |
| 작업 대상 | 작업지시자가 전달한 `local/task59` 작업 트리. 이번 문서 담당자는 Git 조회·조작을 하지 않음 |
| 승인 | 사용자 모든 단계·소스 변경 일괄 승인 및 단계 4 문서 한정 작성 지시 |
| 계획 | [수행계획서](../../plans/archives/task_m100_59.md), [구현계획서](../../plans/archives/task_m100_59_impl.md) 단계 4 |
| 실행 증거 | [청커 recovery 검증](../../tech/task_m100_59_chunker.md), [코덱 recovery 검증](../../tech/task_m100_59_codec.md) |
| 현재 상태 | **단계 1~3 완료, 단계 4 코덱·청커 실행 범위 완료 및 상위 담당자의 terminal 증거 reconcile 완료. 단계 5 대기** |
| 이번 쓰기 범위 | 본 보고서 및 두 계획서의 상태 문구만. 소스·테스트·빌드 설정 수정 없음 |

**단계 4 완료는 전체 테스트 또는 #59 최종 통합 성공 선언이 아니다.** 청커 전체 실행은 기존 실패 1개로 BUILD FAILED다. 코덱 담당 범위는 37/37 통과했다. 단계 5의 최소 7포맷 파이프라인·전체 빌드·graph 갱신·최종 보고 정리는 아직 남아 있다.

이 보고서는 담당자가 기록한 실제 실행 증거를 취합한 문서다. 이번 문서 작업에서 Gradle·formatter·XML 재집계·Git·graph를 새로 실행하지 않았다. 단계 1~3의 완료 상태는 작업지시자의 인계에 따르며 [단계 1](task_m100_59_stage1.md)·[단계 2](task_m100_59_stage2.md)·[단계 3](task_m100_59_stage3.md)의 이력과 실패를 대체하지 않는다.

## 2. 구현·검증 결과

### 2.1 청커

- 기존 partial `ChunkAccumulator` 및 `ParentChildStreamingChunker`의 비음수·유일·엄격 증가 order 검사와 성공 후 `lastOrder`/seen 갱신을 유지했다. recovery에서 의미를 재작성하지 않았다.
- **order 신규 30개**: 네 동기/native streaming 경로의 음수·중복·역행 거부, sparse/nonzero 정상 입력, 빈 Text/Break/불투명 Block, 실패 입력의 순서 미예약, heading child reset·target/max flush·Parent cache prune·finish 계약을 검증했다.
- **metadata 신규 40개**: 네 경로에 동일 payload/구조·위치·옵션을 공급하여 원본 metadata 추가 전후의 전체 `ChunkDTO.Info` 및 동기/native streaming 결과를 비교했다.
- 기본 `splitOnParentChange=true`와 명시적 false opt-out, 구조 경계에서 이전 overlap 차단, 동일 문맥 overlap 유지, Text 정확한 offset·끝 잔여분, Table header 반복·구조형 0/0, 반복 이미지 및 Parent 원문 재구성/fallback의 직접 기대값을 확인했다.
- 원본 metadata의 큰 본문 유사 값 및 역할/추적 키 충돌이 content·tokenCount·refs·IDs/orders·위치·index/type/parentIndex·역할 metadata를 바꾸지 않음을 검증했다. **Block metadata를 Chunk metadata로 복제하는 로직을 추가하지 않았다.**
- 변경 Java 4개에만 formatter를 적용했다. 공유 parser/core·의존성·새 프레임워크는 변경하지 않았다.

### 2.2 저장 JSON 코덱

- 실제 운영 경로와 동일한 **Gson `JsonUtil.objectToString(List<Block>)` writer → Jackson 3 `tools.jackson` 기반 `FlmBlockJsonCodec.readBlocks()`**를 검증했다. Jackson끼리 round-trip한 결과로 대신하지 않았다.
- Text/Table/Sheet/Image/Video/Audio/Break **7종 전체 payload·class/type/order/ID/parent/Location/metadata** 보존을 직접 확인했다.
- metadata·parent 없는 legacy, parent 있는 legacy, 누락/명시적 null metadata, metadata 포함 new JSON, 기존 type 누락 fallback을 검증했다. legacy 부모를 새로 추론하지 않는다.
- 모든 Text 타입과 TextAttrs, 두 Break 타입, null/missing media storeRef, null Location·누락 attributes, 혼합 7종 연속 order 배치, 배치 간 전방 부모 참조와 입력 비재정렬을 검증했다.
- 중첩 Map/List·문자·boolean·숫자 metadata 의미를 비교한다. 숫자의 concrete class 동일성은 요구하지 않는다.
- recovery에서 기존 테스트를 재사용·보강했다. **운영 `FlmBlockJsonCodec.java` 및 모듈 `build.gradle`은 변경하지 않았다.** 기존 의존성으로 컴파일·실행했다. DB/JPA/CLOB 배치 정책·order normalization·hierarchy inference도 변경하지 않았다.

## 3. 실제 실행 명령과 결과

아래는 청커·코덱 담당자의 **이미 실행된 명령**이며 이번 문서 담당자가 재실행한 명령이 아니다. 작업 위치는 `D:\now_works\now-msa`다. 상세 실행 순서·formatter·timestamp·한계는 각 기술 증거 문서를 참조한다.

### 청커 집중 실행

```powershell
.\gradlew.bat :now-ncf:now-ncf-chunker-default:test --tests '*ChunkOrderContractTest' --tests '*ChunkMetadataCompatibilityTest' --tests '*ProvenanceValidationTest' --tests '*ParentBlockHierarchyChunkingTest' --tests '*ParentChildStructuredContentPreservationTest' --console=plain
```

- **exit 0 / BUILD SUCCESSFUL**. XML 5개, tests 99 / failures 0 / errors 0 / skipped 0.
- 구성: order 30 + metadata 40 + 기존 provenance 19 + hierarchy 6 + structured preservation 4.

### 청커 두 모듈 전체 실행

```powershell
.\gradlew.bat :now-ncf:now-ncf-chunker:test :now-ncf:now-ncf-chunker-default:test --console=plain
```

- **exit 1 / BUILD FAILED**. chunker-default XML 13개, tests 141 / 통과 140 / failures 1 / errors 0 / skipped 0.
- `now-ncf-chunker:test`는 **NO-SOURCE**, XML 0개다. accumulator는 chunker-default 테스트에서 검증했으며 NO-SOURCE 자체를 통과로 표시하지 않는다.
- 유일한 실패: `com.nowone.ai.chunk.ParentChildSyncStreamingEquivalenceTest.chunkerNameAndVersionMatchSynchronous()`.
- `AssertionFailedError`: 기대 `"ParentChildDocumentChunker"`, 실제 `"ParentChildStreamingChunker"`, `ParentChildSyncStreamingEquivalenceTest.java:140`. 기준선과 동일한 기존 SPI name 실패이며 무관한 문제를 수정하지 않았다.

### 코덱 최종 집중 실행

```powershell
.\gradlew.bat :now-flm:now-flm-service-default:spotlessJavaCheck --init-script "now-flm/now-flm-service-default/src/test/codec-format.gradle" :now-flm:now-flm-service-default:compileTestJava --rerun :now-flm:now-flm-service-default:test --rerun --tests '*FlmBlockJsonCodecTest' --console=plain
```

- **exit 0 / BUILD SUCCESSFUL**, tests 37 / failures 0 / errors 0 / skipped 0. compileTestJava 및 focused test가 실제 실행되었다.
- 형식 check는 UP-TO-DATE였다. 변경 테스트 한 파일에만 formatter를 적용했던 임시 init script는 실행 후 삭제되어 최종 변경 파일에 남아 있지 않다. 위 명령은 당시 실행 이력이며 현재 그대로 재실행 가능한 script가 남아 있다고 주장하지 않는다.

### 코덱 모듈 전체 실행

```powershell
.\gradlew.bat :now-flm:now-flm-service-default:compileJava --rerun :now-flm:now-flm-service-default:test --rerun --console=plain
```

- **exit 0 / BUILD SUCCESSFUL**. production compileJava 및 필터 없는 test가 실제 실행되었다. XML 1개, tests 37 / failures 0 / errors 0 / skipped 0.
- focused와 전체는 **같은 37개**다. 74개 고유 테스트로 합산하지 않는다. 최초 UP-TO-DATE 실행은 신규 실행 성공 증거에서 제외하고, partial 36개 이후 보강한 최종 37개 실제 실행을 사용한다.

### 결과 경로

- 청커 XML: `now-ncf/now-ncf-chunker-default/build/test-results/test/`.
- 청커 HTML: `now-ncf/now-ncf-chunker-default/build/reports/tests/test/index.html`.
- 코덱 XML: `now-flm/now-flm-service-default/build/test-results/test/TEST-com.nowone.flm.service.ncf.FlmBlockJsonCodecTest.xml`.
- 코덱 HTML: `now-flm/now-flm-service-default/build/reports/tests/test/index.html`.

XML/HTML은 후속 실행으로 덮어써질 수 있다. 집중 실행 수치·실제 명령·timestamp는 [청커 증거](../../tech/task_m100_59_chunker.md) 및 [코덱 증거](../../tech/task_m100_59_codec.md)에 별도 기록되어 있다.

## 4. 기준선 비교와 수락 기준 연결

| 범위 | 구현 전 기준선 | 단계 4 실제 결과 | 판정 |
|---|---|---|---|
| chunker-default | 71개 / 통과 70 / 기존 실패 1 | 141개 / 통과 140 / 동일 실패 1 | +70(order 30 + metadata 40) 모두 통과, 신규 실패 0 |
| chunker | NO-SOURCE | NO-SOURCE | 테스트 성공으로 분류하지 않음 |
| FLM codec 모듈 | test NO-SOURCE | 37/37 통과 | 기존 검증 공백을 실제 writer→reader 테스트로 보완 |
| 전체 기준선 | 295개 / 실패 8 / BUILD FAILED | 단계 5 전체 재실행 대기 | 기존 8개 실패는 기준선 수치이며 현재 최종 전체 실패 수로 전재하지 않음 |

- **A4**: 청커 문서-global order 및 sparse/nonzero/실패 후 순서 계약, 코덱의 연속 배치 order·비재정렬 증거. 공식 Parser/FLM의 저장 정책은 변경하지 않았다.
- **A8**: 실제 Gson writer→Jackson 3 codec의 7종 payload·legacy/new metadata·parent 보존.
- **A10**: Default/ParentChild 네 경로의 전체 Chunk 결과 비교와 true/opt-out 경계.
- **A11**: Text offset·구조형 0/0·정상 overlap/header/반복 이미지·잔여 flush·Parent 재구성/fallback 직접값.
- **A13**: legacy decode/rechunk에서 없는 Block parent를 합성하지 않음. 새 hierarchy inference·미래 adapter는 추가하지 않음.
- **A14의 단계 4 증거**: 신규 통과·기존 실패·NO-SOURCE·실행/UP-TO-DATE를 구분. 최종 A1~A14 통합 매핑은 단계 5 소유다.

## 5. 한계·남은 단계·문서 일관성 확인

- 성공 후 order 갱신은 session 전체 transaction rollback이나 이미 방출된 streaming prefix rollback을 뜻하지 않는다.
- 코덱 검증은 실제 writer 함수의 JSON을 읽는 테스트이지 DB·저장 서비스·batch publisher의 end-to-end 기동 검증이 아니다. arbitrary 객체 직렬화·모든 숫자 정밀도·deep freeze·바이너리 호환을 보장하지 않는다.
- 청커 metadata fixture 검증은 포맷별 추출 정확성이나 실제 저장/복원 후 전체 파이프라인 검증을 대신하지 않는다. Video/Audio를 새 청킹 콘텐츠 대상으로 확장하지 않았다.
- **단계 5 남은 작업**: 최소 PDF·DOCX·HWPX·HTML·PPTX·XLSX·TXT의 Parse→Block→실제 저장 JSON→decode→Default/ParentChild Chunk 파이프라인 및 지원 streaming 비교, processing/rechunk 계약, 전체 빌드·테스트와 기준선 delta 분류, graph 갱신, 매뉴얼·단계 5/최종 보고·오늘 할일 정리 및 상위 최종 gate.
- 문서 일관성 확인: 두 기술 증거의 수치·실패 식별자·명령과 본 보고서를 대조하고, 단계 2·3 보고서 참조와 총 5단계 순서를 확인했다. 두 계획서에서는 현재 상태 및 이미 추가된 codec 테스트 상태 문구만 갱신하고 계약·검증 계획은 변경하지 않았다.
- 사용자 일괄 승인은 Git 커밋·push·merge·이슈 close 요청이 아니다. 이번 문서 작업에서 이들 작업 및 Git 조회도 수행하지 않았다. 후속 Git/이슈 조작은 별도 명시 요청이 필요하다.
