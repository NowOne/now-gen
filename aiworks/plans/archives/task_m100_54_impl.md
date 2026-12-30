# 구현 계획서 - SHEET·IMAGE 블록 청킹 무음 유실 제거

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #54 |
| 이슈 제목 | SHEET·IMAGE 블록의 무음 유실을 제거하거나 명시적으로 진단한다. |
| 대상 도메인 | now-cm |
| 대상 모듈 | now-cm-parser |
| 마일스톤 | V1.0.0 (m100) |
| 작업 브랜치 | local/task54 |
| 우선순위 | P1 |
| 참조 계획서 | `aiworks/plans/task_m100_54.md` (승인 완료) |
| 참조 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` |

## 2. 목표

`ChunkAccumulator#createParts()`가 `SHEET`·`IMAGE`를 `List.of()`로 반환해 청크에서 조용히 사라지게 하는 분기를 제거하고, 두 블록을 structured part로 직렬화하여 본문과 `BlockRef`(order/blockId)에 보존한다. `PAGE_BREAK`·`SECTION_BREAK`는 계속 제외한다. 일반·Parent-Child·일반 streaming·Parent-Child streaming이 모두 `ChunkAccumulator`를 경유하므로 단일 수정으로 공통 적용하고, 회귀 테스트로 네 경로의 내용 보존과 동기/스트리밍 동등성을 검증한다.

## 3. 참조 문서

| 문서 | 경로 | 내용 |
|---|---|---|
| 수행 계획서 | `aiworks/plans/task_m100_54.md` | 전체 작업 계획 및 수락 기준 |
| 개발 매뉴얼 | `docs/manual/parser-chunker-developer-manual.md` | 5장 블록 모델, 10장 청킹, 11장 SHEET·IMAGE 제한 사항, 16장 테스트 지침, 19장 변경 확인 목록 |
| 청킹 코어 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/` | `ChunkAccumulator`, `DefaultDocumentChunker`, `ParentChildDocumentChunker`, `DefaultStreamingChunker`, `ParentChildStreamingChunker`, `ParentChunkContentBuilder` |
| 블록 모델 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/model/BlockDTO.java` | `SheetBlock`, `ImageBlock`, `BreakBlock`, `Location`, `TableRow` |
| 시트 모델 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/model/SheetDTO.java` | `CellValue`(row, column, type, value, displayValue, formula) |
| 청크 모델 | `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/model/ChunkDTO.java` | `Info`, `BlockRef`, `Options` |

## 4. 설계 요약 및 제약

- **수정 지점 단일화**: `ChunkAccumulator`만 수정한다. `createParts()`의 `IMAGE`·`SHEET` 분기를 `createImageParts()`·`createSheetParts()` 호출로 바꾸고, 제외 목록은 `PAGE_BREAK`·`SECTION_BREAK`로 축소한다. 네 청킹 구현체의 공개 시그니처와 정책은 변경하지 않는다.
- **직렬화 규격(결정적)**:
  - **SHEET**: 첫 줄 `[SHEET] {sheetName}`(sheetName이 null/blank이면 `[SHEET]`). 이후 `sheetBlock.cells()`를 `row` 오름차순, 같은 `row`는 `column` 오름차순으로 정렬하여 셀 값(`displayValue`가 non-blank이면 그것, 아니면 `value`)을 탭(`\t`)으로 이어 한 행씩 렌더링한다. `BLANK` 또는 값이 모두 blank인 셀은 제외한다. 셀이 하나도 없으면 `[SHEET] {sheetName}` 또는 `[SHEET]` 마커만 남긴다.
  - **IMAGE**: `[IMAGE]` 마커를 기본으로 하고 존재하는 메타만 `key=value`로 이어 붙인다. 순서는 `name`, `altText`, `contentType`, `resourceId`, `location`. `location`은 non-null 필드만 `pageNo=`, `slideNo=`, `sheetName=`, `sectionNo=`, `rowNo=`, `columnNo=`로 표현한다. `ImageBlock.data()`(binary)는 절대 포함하지 않는다.
  - 두 직렬화 모두 결과가 non-blank이면 최소 1개의 part를 생성하여 `appendPart()`의 blank skip으로 인한 무음 유실을 막는다.
- **크기 분할**: 직렬화 텍스트가 `maxTokens`를 초과하면 기존 `structuredParts(block, text)`를 호출하여 `splitText()` 기반으로 분할한다. TABLE 처리와 동일한 경로를 재사용한다.
- **Provenance**: `structuredPart(block, text)`를 재사용해 `SourceRange(block, 0, 0)`으로 기록한다. 결과적으로 청크 `blockRefs`에 SHEET/IMAGE의 `order`·`blockId`가 포함되고, `blockOrders`·`blockIds`에도 반영된다.
- **Parent-Child**: `ParentChunkContentBuilder.canRebuildFromSource()`는 refs의 블록이 모두 `TextBlock`일 때만 true이므로, SHEET/IMAGE가 포함된 parent는 `CHILD_DEDUP` fallback으로 본문을 구성한다. 내용 보존은 보장되고 중복 제거는 기존 로직에 위임한다.
- **제외 유지**: `PAGE_BREAK`·`SECTION_BREAK`는 본문 정보가 없으므로 계속 `List.of()`를 반환한다.
- **계약 불변**: `BlockDTO`·`ChunkDTO`·`DocumentBlock` 및 청커 인터페이스 시그니처는 변경하지 않는다. `now-cm-parser`는 포맷 라이브러리에 의존하지 않는다(매뉴얼 17장).
- **테스트 기반**: 현재 `now-cm/now-cm-parser/src/test`는 존재하지 않는다. 루트 `build.gradle`의 공통 `testImplementation`(JUnit Jupiter, AssertJ 등)과 `useJUnitPlatform()`이 적용되는지 단계 1에서 확인하고, 필요 시 모듈 테스트 의존성만 추가한다.
- **테스트 위치**: `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/` 아래에 accumulator 단위 테스트와 청커 경로 테스트를 둔다. 인라인 fixture builder로 `BlockDTO`를 직접 생성해 외부 포맷 의존 없이 결정적으로 검증한다.

## 5. 단계별 계획

### 단계 1: 현행 유실 재현 및 직렬화 규격 고정

**목표**: SHEET·IMAGE가 청크에서 사라지는 현행 동작을 재현하는 실패 테스트를 만들고, 단계 2~4에서 구현할 직렬화 규격을 테스트로 먼저 고정한다.

**작업 내용**:

1. 테스트 기반 확인
   - `now-cm/now-cm-parser/src/test/java/...` 경로 생성 및 모듈 `build.gradle`의 테스트 설정이 루트 공통 설정으로 동작하는지 확인(필요 시 `testImplementation` 최소 추가).
   - `now-cm/now-cm-parser/build.gradle`에 테스트 의존성이 이미 상속되는지 `./gradlew :now-cm:now-cm-parser:dependencies --configuration testRuntimeClasspath`로 확인.
2. fixture 헬퍼 추가
   - `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ChunkTestFixtures.java`
   - `SheetBlock`(sheetName + `CellValue` 여러 개), `ImageBlock`(메타 + binary data), `TextBlock`, `TableBlock`, `BreakBlock` 생성 헬퍼 제공.
3. 현행 유실 재현 테스트(실패 상태로 고정)
   - `ChunkAccumulatorTest`: `SHEET` 단독 → 청크 0개, `IMAGE` 단독 → 청크 0개를 명시하는 재현 테스트 작성.
   - 이후 단계에서 기대값을 “청크 1개 이상 + 내용 포함”으로 전환할 수 있도록 테스트 메서드와 fixture를 분리해 둔다.
4. 직렬화 규격 확정
   - SHEET/IMAGE 직렬화 기대 문자열(마커, 필드 순서, 정렬, 빈 셀 제외, binary 제외)을 테스트 주석·단언으로 문서화.
   - 규격은 수행 계획서 4장과 매뉴얼 11장 권장 정책을 따른다.

**산출물**:
- `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ChunkTestFixtures.java` 추가
- `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ChunkAccumulatorTest.java` 추가(재현 테스트)
- 필요 시 `now-cm/now-cm-parser/build.gradle` 테스트 의존성 최소 추가

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:compileTestJava` 통과
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 SHEET/IMAGE 재현 테스트가 현행 동작(청크 0개)을 명확히 보여준다.
- 직렬화 규격이 테스트 주석·단언으로 고정되어 있다.

**커밋 경계**:
- 테스트 기반·fixture·재현 테스트를 하나의 커밋으로 `local/task54`에 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_54_stage1.md` 작성 후 작업지시자 승인 요청

---

### 단계 2: SHEET structured part 직렬화 구현

**목표**: `ChunkAccumulator#createParts()`의 `SHEET` 분기를 `createSheetParts()`로 연결하고, 시트 데이터를 손실 없이 structured part로 직렬화한다.

**작업 내용**:

1. `createParts()` 분기 수정
   - `case PAGE_BREAK, SECTION_BREAK, IMAGE, SHEET -> List.of();`를 `case PAGE_BREAK, SECTION_BREAK -> List.of();`와 `case SHEET -> createSheetParts(block);`로 분리한다(IMAGE는 단계 3).
2. `createSheetParts(DocumentBlock)` 구현
   - `block instanceof BlockDTO.SheetBlock sheet`가 아니면 `List.of()`.
   - `[SHEET] {sheetName}` 헤더(값 없으면 `[SHEET]`) 생성.
   - `cells`를 `row` 오름차순·`column` 오름차순으로 정렬하고, `displayValue` 우선·`value` 차선으로 셀 텍스트를 탭 구분 한 줄로 렌더링. `BLANK`·blank 셀 제외.
   - 셀이 모두 비어도 헤더 마커가 non-blank이므로 part를 생성한다.
   - 결과 텍스트를 `structuredParts(sheet, text)`로 넘겨 `maxTokens` 초과 시 분할한다.
3. SHEET 테스트 구현
   - SHEET 단독 → 청크 ≥ 1, 본문에 `[SHEET]`·sheetName·셀 표시값 포함.
   - 셀 정렬 결정성(입력 순서 뒤섞여도 row/column 정렬), 빈 셀 제외.
   - `blockRefs`에 SHEET order·blockId 포함, offset 0/0.
   - `maxTokens` 초과 시트 데이터 분할(각 청크 `maxTokens` 이하).
   - 단계 1의 재현 테스트를 성공 기대값으로 전환.

**산출물**:
- `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/support/ChunkAccumulator.java` 수정(SHEET)
- `ChunkAccumulatorTest.java` 확장(SHEET)

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 SHEET 단독·정렬·빈 셀·BlockRef·분할 테스트가 통과한다.
- 기존 `TextBlock`·`TableBlock` 테스트가 회귀 없이 통과한다.

**커밋 경계**:
- `ChunkAccumulator` SHEET 구현과 해당 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_54_stage2.md` 작성 후 작업지시자 승인 요청

---

### 단계 3: IMAGE structured part 직렬화 구현

**목표**: `ChunkAccumulator#createParts()`의 `IMAGE` 분기를 `createImageParts()`로 연결하고, 이미지 메타를 binary 없이 structured part로 직렬화한다.

**작업 내용**:

1. `createParts()` 분기 수정
   - `case IMAGE -> createImageParts(block);`를 추가한다.
2. `createImageParts(DocumentBlock)` 구현
   - `block instanceof BlockDTO.ImageBlock image`가 아니면 `List.of()`.
   - `[IMAGE]` 마커에 `name`·`altText`·`contentType`·`resourceId`·`location` 중 non-blank 값만 `key=value`로 순서 고정하여 이어 붙인다.
   - `image.data()`는 직렬화에 포함하지 않는다.
   - 결과 텍스트를 `structuredParts(image, text)`로 넘겨 `maxTokens` 초과 시 분할한다.
3. IMAGE 테스트 구현
   - IMAGE 단독 → 청크 ≥ 1, `[IMAGE]`·name·altText·contentType·resourceId 포함.
   - binary `data`가 청크 본문에 포함되지 않음.
   - `location` 필드가 있을 때만 위치 정보 포함.
   - 메타가 모두 없어도 `[IMAGE]` 마커 part 생성(무음 유실 없음).
   - `blockRefs`에 IMAGE order·blockId 포함, offset 0/0.
   - `maxTokens` 초과 시 분할.
4. 제외 유지 테스트
   - `PAGE_BREAK`·`SECTION_BREAK` 단독·혼합 입력에서 청크가 생성되지 않음을 검증한다.

**산출물**:
- `ChunkAccumulator.java` 수정(IMAGE, 제외 목록)
- `ChunkAccumulatorTest.java` 확장(IMAGE, break 제외)

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 실행 시 IMAGE 단독·메타·binary 제외·BlockRef·분할·break 제외 테스트가 통과한다.
- `PAGE_BREAK`·`SECTION_BREAK`가 청크를 만들지 않는다.

**커밋 경계**:
- IMAGE 구현과 해당 테스트, break 제외 테스트를 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_54_stage3.md` 작성 후 작업지시자 승인 요청

---

### 단계 4: 네 청킹 경로 회귀 및 동기/스트리밍 동등성 검증

**목표**: SHEET/IMAGE 보존이 일반·Parent-Child·일반 streaming·Parent-Child streaming 네 경로에 공통 적용되고, 동기/스트리밍 결과가 동등함을 회귀 테스트로 확인한다.

**작업 내용**:

1. 경로별 테스트 추가
   - `DefaultDocumentChunkerTest`: SHEET/IMAGE + TextBlock 혼합 문서에서 block order 순서 보존, 본문에 시트/이미지 내용 포함.
   - `ParentChildDocumentChunkerTest`: child에 SHEET/IMAGE 내용 포함, parent 본문이 `CHILD_DEDUP` fallback으로 내용을 보존(중복 없이)하는지 검증.
   - `ParentChildStreamingChunkerTest`: 동일 입력을 세션에 순차 주입했을 때 동기 `ParentChildDocumentChunker`와 child/parent 내용이 동등한지 검증.
   - 일반 streaming(`DefaultStreamingChunker`)과 동기(`DefaultDocumentChunker`) 결과 동등성 검증.
2. 혼합·경계 회귀
   - TextBlock→SHEET→IMAGE→TABLE 교차 문서에서 `blockOrders`·`blockIds`·`blockRefs` 순서와 offset 규약(Text는 실제 offset, 구조형은 0/0) 유지 확인.
   - SHEET/IMAGE 직렬화가 `maxTokens` 경계에서 분할되어도 provenance가 유지되는지 확인.
3. 회귀 확인
   - 기존 `TextBlock`·`TableBlock` 청킹 결과와 offset 규약이 변경되지 않음을 확인한다.

**산출물**:
- `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/DefaultDocumentChunkerTest.java` 추가
- `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ParentChildDocumentChunkerTest.java` 추가
- `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ParentChildStreamingChunkerTest.java` 추가
- `ChunkTestFixtures.java` 확장(혼합·대용량 fixture)

**수용 기준(검증)**:
- `./gradlew :now-cm:now-cm-parser:test` 전체 통과.
- 네 경로에서 SHEET/IMAGE 내용이 보존되고 동기/스트리밍 결과가 동등하다.
- 기존 Text/Table 동작과 offset 규약이 유지된다.

**커밋 경계**:
- 경로별 회귀 테스트와 fixture 확장을 하나의 커밋으로 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_54_stage4.md` 작성 후 작업지시자 승인 요청

---

### 단계 5: 매뉴얼·문서 갱신 및 최종 빌드 검증

**목표**: 변경된 동작을 매뉴얼에 반영하고 지정 Gradle 검증과 parser build를 통과시킨 뒤 문서·작업 상태를 마무리한다.

**작업 내용**:

1. 매뉴얼 갱신
   - `docs/manual/parser-chunker-developer-manual.md` 11장의 “현재 구현” 코드와 제한 사항 표를 변경 후 동작(SHEET/IMAGE 직렬화, PAGE_BREAK/SECTION_BREAK만 제외)에 맞게 수정한다.
   - 19장 변경 확인 목록의 “SHEET·IMAGE가 의도적으로 처리 또는 제외되는가?” 항목이 새 정책을 반영하도록 정리한다.
2. 지정 Gradle 검증 실행
   - `./gradlew :now-cm:now-cm-parser:test`
   - `./gradlew :now-cm:now-cm-parser:build`
   - `./gradlew :now-cm:now-cm-parser-default:build`
3. graphify 갱신
   - `graphify update .`
4. 문서·작업 상태 갱신
   - 단계 완료 보고서: `aiworks/working/task_m100_54_stage5.md`
   - 최종 결과 보고서: `aiworks/report/task_m100_54_report.md`
   - 오늘 할일: `aiworks/todos/todo_20260911.md`의 #54 상태 갱신
5. 커밋 정리
   - 타스크 브랜치(`local/task54`)에서 단계별 소스 커밋과 `_stage{N}.md`를 함께 커밋하고, 최종 보고서·할일 갱신도 커밋한다.
   - merge 전 `git status`로 미커밋 파일이 없는지 확인한다.

**산출물**:
- `docs/manual/parser-chunker-developer-manual.md` 갱신
- Gradle 검증 실행 결과
- `aiworks/working/task_m100_54_stage5.md`
- `aiworks/report/task_m100_54_report.md`
- `aiworks/todos/todo_20260911.md` 갱신

**수용 기준(검증)**:
- 위 3개 Gradle 명령이 모두 통과한다.
- 매뉴얼 11장·19장이 변경 후 코드와 일치한다.
- 수행 계획서 `aiworks/plans/task_m100_54.md`의 수락 기준(SHEET/IMAGE 표현, binary 제외, 제외 유지, 크기 분할, 네 경로 동등성, 회귀)이 모두 테스트로 검증되었음을 최종 보고서에 기록한다.

**커밋 경계**:
- 매뉴얼 갱신을 하나의 커밋으로, 최종 보고서·할일 갱신을 별도 커밋으로 `local/task54`에 커밋한다.

**단계 완료 보고서**:
- `aiworks/working/task_m100_54_stage5.md` 작성 후 작업지시자 승인 요청

## 6. 통합 검증 계획

| 검증 항목 | 검증 방법 |
|---|---|
| SHEET 표현 | SHEET 단독·정렬·빈 셀·BlockRef·분할 단위 테스트 |
| IMAGE 표현 | IMAGE 메타·binary 제외·location·마커·BlockRef·분할 단위 테스트 |
| 제외 유지 | PAGE_BREAK·SECTION_BREAK 단독·혼합 테스트 |
| 공통 경로 | 일반·Parent-Child·일반 streaming·Parent-Child streaming 내용 보존 및 동기/스트리밍 동등성 테스트 |
| 회귀 | TextBlock·TableBlock 기존 청킹·offset 규약 회귀 테스트 |
| 매뉴얼 정합성 | 11장·19장과 실제 코드 대조 |

```bash
./gradlew :now-cm:now-cm-parser:test
./gradlew :now-cm:now-cm-parser:build
./gradlew :now-cm:now-cm-parser-default:build
```

## 7. 게이트 규칙(AGENTS.md 준수)

- 각 단계 완료 후 단계 완료 보고서(`aiworks/working/task_m100_54_stage{N}.md`)를 작성하고 작업지시자 승인을 받기 전까지 다음 단계를 진행하지 않는다.
- 각 단계의 소스 커밋과 함께 해당 단계 완료 보고서를 타스크 브랜치에서 커밋한다.
- 최종 결과 보고서(`aiworks/report/task_m100_54_report.md`)와 오늘 할일(`aiworks/todos/todo_20260911.md`) 갱신도 타스크 브랜치에서 커밋하며, merge 전 반드시 `git status`로 미커밋 파일이 없음을 확인한다.

## 8. 제외 범위

- OCR, vision embedding, 이미지 vector화 등 상위 AI/RAG 계층 기능
- SHEET 수식 계산·셀 병합 구조 완전 복원
- `PAGE_BREAK`·`SECTION_BREAK`의 청크 표현(정책상 계속 제외)
- `BlockDTO`·`ChunkDTO`·`DocumentBlock` 및 청커 인터페이스 시그니처 변경
- 포맷별 `DocumentParser` 구현 변경, 신규 포맷 추가
- 임베딩·벡터 저장·검색 색인 등 상위 처리 파이프라인

## 9. 리스크

| 리스크 | 영향 | 대응 |
|---|---|---|
| 직렬화 포맷이 자의적으로 정해짐 | 테스트 취약·후속 변경 비용 | 단계 1에서 매뉴얼 권장 정책 기반 규격을 테스트로 선고정 |
| SHEET 셀 선택·정렬 규칙 모호 | 값 누락·중복 표현 | `displayValue` 우선, 빈 셀 제외, row/column 오름차순 정렬 명시 |
| 대용량 SHEET/IMAGE 직렬화 | maxTokens 위반 | 기존 `structuredParts()`/`splitText()` 재사용으로 분할 |
| Parent-Child에서 SHEET/IMAGE 중복·유실 | parent 본문 품질 저하 | `CHILD_DEDUP` fallback 동작을 단계 4 회귀 테스트로 확인 |
| IMAGE binary 유입 | 메모리·저장소 낭비 | `data()` 직렬화 제외를 테스트로 검증 |
| PAGE_BREAK/SECTION_BREAK 정책 혼동 | 의도치 않은 청크 생성 | 제외 목록 한정 및 전용 테스트 |
| 네 경로 중 일부만 반영 | 경로별 결과 불일치 | 4개 경로 동등성 테스트(단계 4) |
| now-cm-parser 테스트 인프라 부재 | 검증 기반 구축 지연 | 단계 1에서 루트 공통 테스트 설정 상속 확인, 필요 시 최소 의존성 추가 |

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 승인 완료(사용자 사전 일괄 승인)
