# 구현 계획서 - Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 | #58 — [NCF] Block 부모 계층 무결성 및 부모 기반 Chunk 생성 안정화 |
| 이슈 주소 | https://github.com/NowOne/now-msa/issues/58 |
| 수행계획서 | `aiworks/plans/task_m100_58.md` — 승인 완료 |
| 브랜치 / 마일스톤 표기 | local/task58 / m100 |
| 대상 | now-ncf-cmm, now-ncf-parser, now-ncf-parser-default, now-ncf-chunker, now-ncf-chunker-default |
| 관련 검증 | now-ncf-processing의 기존 처리·재청킹 테스트 |
| 범위 | Parse → Block → Chunk. JPA·DB 저장 개편·Embedding·Retrieval 제외 |
| 작성일 / 상태 | 2026-09-30 / 단계 5 커밋 완료. 단계 6 통합 검증·매뉴얼·최종 보고서·그래프 갱신 완료, 결과 및 커밋 승인 완료. |

본 문서의 정책·제한값·확장 계약은 구현 승인 요청안이다. 승인 전 소스·테스트를 수정하지 않는다. 승인 후에도 각 단계 완료 시 다음 단계 승인과 별도 커밋 승인을 요청한다.

## 2. 구현 원칙

1. Flat Block의 기존 본문·타입·위치 및 상대적 방출 순서를 유지한다. 부모 관계를 표현하려고 문서 전체를 Tree 객체로 바꾸거나 Block을 부모 선행 순서로 재정렬하지 않는다.
2. `parentBlockId`는 문서 내 논리 ID이며 CLOB 배치 row와 무관하다. 하나의 session이 문서의 모든 배치를 처리한다.
3. 부모 기반 Chunk 분할은 항상 사용하는 정책이다. 기본값을 false로 바꾸거나 이를 제거하지 않는다. 기존 옵션 생성자·시그니처는 유지한다.
4. Chunk 경계·개수의 의도된 변경은 허용한다. 내용 보존은 Token overlap·Table header 반복 등 정상 중복을 제외한 누락·잘못된 중복과 provenance로 판단한다.
5. 공통 구조 보완과 무결성 검증을 분리한다. 포맷 Parser가 제공한 비어 있지 않은 부모 ID를 임의로 고쳐서 결함을 숨기지 않는다.
6. 기존 Parent/Child Chunk 관계와 TextBlock offset 검증·구조형 0/0 정책을 유지한다.
7. 새 외부 의존성·범용 validation framework·운영 진단 API를 도입하지 않는다.

## 3. 정책 결정안

### 3.1 전방 참조와 무결성 검증

**전방 참조를 허용하고 정상 문서 종료 전에 최종 검증한다.**

HTML Table 이미지가 Table보다 먼저 생성될 수 있으므로 부모 선행만 허용하면 정상 원본 순서를 변경하거나 Table 전체를 별도로 지연 방출해야 한다. 전방 참조를 허용하면 기존 순서와 backpressure 구조를 유지할 수 있다.

| 시점 | 검증 내용 |
|---|---|
| Block 수신 | 중복 blockOrder, 비어 있지 않은 blockId의 중복, 자기참조, 공백 parentBlockId, Heading/List 속성 제한 |
| 정상 종료 | 모든 명시·추론 부모의 존재, 순환참조, 최대 깊이 |

- 내장 Block의 ID가 null/blank이면 기존 생성 규칙을 사용하되 충돌하면 거부한다. ID 문자열을 임의로 trim하거나 다른 ID로 재발급하지 않는다.
- 부모 ID의 null은 허용하며, 비어 있는 문자열은 유효한 참조로 간주하지 않는다.
- 종료 검증은 재귀 호출 대신 반복형 방문 상태·깊이 계산으로 수행한다. 각 ID의 결과를 재사용해 관계 수에 비례하는 탐색을 목표로 한다.
- session에 저장하는 것은 ID·parent·order·계산 상태다. 전체 Block 본문·이미지 바이너리를 저장하지 않는다. 관계 상태의 메모리는 문서 Block 수에 비례하며 상수 메모리라고 설명하지 않는다.
- 오류에는 원인 종류와 관련 blockId/parentBlockId/blockOrder를 포함한다. 공통 입력 검증은 `IllegalArgumentException` 계열을 사용하고, 상위 Parser의 기존 예외 래핑·cause 전달 계약을 유지한다.
- 검증 실패를 무음 null 치환 또는 임의 부모 변경으로 복구하지 않는다.

### 3.2 제한값

`now-ncf-parser`의 구조 처리 영역에 작은 불변 설정 객체 `BlockHierarchyLimits`를 추가하고, 기존 기본 생성자는 아래 기본값을 사용한다. 테스트와 확장 구현에서는 기존 resolver 주입 접점을 통해 다른 설정을 제공할 수 있다. Spring 설정·DB 컬럼은 추가하지 않는다.

| 항목 | 제안 기본값 | 의미 |
|---|---:|---|
| 최대 부모 깊이 | 64 | Root depth=0. depth=64까지 허용, 65부터 거부 |
| 최대 Heading level | 32 | 일반 HTML/Markdown 1~6, DOC 1~8, DOCX의 통상 Heading 범위를 수용하면서 비정상 큰 수를 제한 |
| 최대 List level | 63 | 기존 0 기반 listLevel. 실제 부모 깊이 제한은 별도 적용 |

제한값은 무음 clamp하지 않는다. 제한-1/제한/제한+1과 매우 큰 양수 입력을 테스트한다. Heading parent 탐색을 지원하지 않는 레벨까지 선형 스캔하지 않도록 제한 검사를 탐색보다 먼저 적용한다.

### 3.3 부모 결정과 Break

- 입력의 비어 있지 않은 부모 ID는 포맷 Parser의 판단으로 보존하고, 유효성만 검증한다.
- 내장 TITLE은 Root이며 새로운 title/heading/list 범위를 시작한다.
- Heading의 부모는 가장 가까운 낮은 Heading level 또는 현재 TITLE이다. 레벨이 건너뛰어도 가짜 중간 Heading을 생성하지 않는다.
- 일반 내장 본문 Block의 null 부모는 현재 Heading/TITLE로 보완할 수 있다. 상위 문맥이 없으면 null을 유지한다.
- UNKNOWN과 포맷이 해석할 수 없는 구조에 임의 포함 관계를 만들지 않는다.
- **PAGE_BREAK:** Break 자체의 부모는 null. 현재 Heading/TITLE은 유지하고 활성 List 항목 상태는 해제한다.
- **SECTION_BREAK:** Break 자체의 부모는 null. Heading/List 상태를 해제하고 현재 TITLE만 유지한다. TITLE도 없으면 이후 본문은 null 부모다.
- 일반 본문을 만났을 때 종료된 List 항목을 다음 List의 부모로 재사용하지 않는다.

null 하나만으로 입력의 의도적인 Root와 미제공 부모를 일반적으로 구별할 수는 없다. 이번 작업에서는 기존 JSON 필드를 추가하지 않고 위 타입·문맥 규칙을 계약으로 명시한다. 의도적으로 fallback을 적용하지 않아야 하는 커스텀 Block은 원본 보존 경로를 사용한다. 임의 본문 Block에 별도 Root 표시를 저장하는 기능은 추가하지 않는다.

### 3.4 커스텀 Block 호환성

모든 사용자 객체를 내장 record 또는 범용 wrapper로 바꾸는 방식은 채택하지 않는다. subtype, 추가 필드, 직렬화 형태와 Chunker의 `instanceof` 분기를 훼손할 수 있기 때문이다.

- 내장 Block은 현재 record 복사 방식으로 ID/parent만 변경한다.
- 구조 보완을 원하는 사용자 구현을 위한 작은 선택적 `BlockStructureCopyable` SPI를 `now-ncf-cmm`에 추가한다. `withStructure(blockId, parentBlockId)`가 같은 논리 타입·본문·위치·추가 데이터를 보존한 Block을 반환하는 계약으로 한다.
- 새 SPI를 구현하지 않은 기존 커스텀 Block은 **원본 객체와 제공된 구조를 그대로 보존**한다. 자동 ID 생성·부모 fallback을 강제하지 않는다.
- 구조 복사 SPI 없이 ID/parent 변경을 명시적으로 요청한 경우에는 진단 가능한 예외를 발생시킨다. 일반 Resolver 경로는 이 변경을 요청하지 않도록 분기한다.
- 기존 인터페이스 기본값인 ID=null·parent=null의 불투명 커스텀 Block은 독립 항목으로 허용한다. ID 없는 객체는 다른 Block의 참조 대상이 될 수 없고, parent가 있는데 자신의 ID가 없는 입력은 거부한다.
- 명시된 ID/parent가 있는 커스텀 Block은 내장 Block과 같은 무결성 검증을 받는다. HEADING 타입을 반환해도 TextBlock이라고 무조건 캐스팅하지 않는다.
- 이는 커스텀 객체의 Parser 후처리 호환성을 보존하는 계약이다. 기본 Chunker가 임의의 사용자 타입 본문까지 해석하는 신규 기능은 만들지 않는다.

ID 없는 커스텀 객체 허용은 기존 SPI 호환성을 위한 예외이며, 내장 Canonical Block은 문서 내 유일 ID를 갖는다. 이 차이를 매뉴얼·테스트에 명시한다.

### 3.5 빈 Heading과 직접 포함 관계

**빈 HTML Heading은 기존처럼 생성하지 않고, Heading 상태도 갱신하지 않는다.** 이전의 유효한 Heading이 있으면 유지한다. 없는 ID 또는 빈 문맥 노드를 새로 만들지 않는다.

- HTML의 text 시작은 ID 예약만 한다. 실제 비공백 Heading을 생성·방출할 때 공유 구조 정책을 적용한다.
- HTML List는 실제 list container/item 스택으로 처리하고, 생성된 상위 List 항목 ID를 하위 항목의 부모로 사용한다. text fragment로 쪼개지는 원본은 상대 순서와 내용을 보존한다.
- text가 없는 상위 List 항목처럼 실제 Block이 없는 경우 가짜 부모 ID를 만들지 않고, 생성된 가장 가까운 포함 항목 또는 Section 부모를 사용한다. 표현 한계를 문서화한다.
- HTML TableState 생성 시 Table ID를 예약한다. 내부 이미지는 예약된 Table ID를 참조하고, Table은 기존 시점에 생성한다. 실제 Table이 생성되지 않는 예외 입력에서는 존재하는 상위 부모로 연결하거나 명확한 파싱 실패로 처리하며 고아 ID를 방출하지 않는다. 이미지가 있으나 rows가 비어 있는 경우에는 기존 이미지 순서를 보존하면서 실제 빈 TableBlock을 생성해 포함 관계를 유지한다.
- 중첩 Table은 기존 TableRow/Cell 모델 안에서 표현 가능한 범위를 확인한다. 전체 parser를 새 DOM 엔진으로 교체하거나 임의로 내용을 평탄화하여 없애지 않는다. 현재 모델로 처리 불가능한 케이스는 정상 지원으로 기록하지 않고 단계 보고서에 명시한다.
- DOCX는 생성된 Table ID를 내부 이미지에 직접 전달한다. Native Streaming의 `readTableCell()`이 현재 Picture를 수집하지 않는 경로도 함께 보완한다.
- DOCX 이미지 ID는 Standard/Streaming에서 같은 bodyIndex와 그림별 순번을 사용하도록 맞춘다. 이미지 추가 때문에 뒤 Block의 order가 달라지는 것은 실제 추출 내용의 복구로 보고, 이미 존재하는 본문의 상대 순서는 유지한다.
- Markdown/DOCX List는 신뢰할 수 있는 listLevel의 낮은 상위 항목을 부모로 지정한다. 목록 전환·비목록 본문·Heading/Section에서 스택을 적절히 해제한다. DOC의 현재 LIST 판별 미지원은 새 전체 목록 해석 기능으로 확대하지 않고 한계로 기록한다.
- HWPX의 기존 Table 이미지 관계는 유지하고 회귀 검증한다. TableRow/Cell은 별도 Block으로 추가하지 않는다.

### 3.6 성공·실패·취소와 검증 완료

- `BlockHierarchyProcessor.process()`는 accept 루프가 정상 완료된 뒤 finish 검증을 호출한다. finally에서 무조건 검증해 최초 예외를 덮지 않는다.
- Streaming은 `DocumentCompleted`를 downstream에 전달하기 **전에** 해당 문서의 finish 검증을 수행한다.
- 문서가 성공 종료됐으나 `DocumentCompleted`를 발생시키지 않는 확장 구현은 producer가 정상 반환할 때 검증한다. 취소된 경우에는 미완성 관계를 검증하지 않는다.
- 완료 이벤트 후 Block·중복 완료 이벤트는 계약 오류로 거부한다. 정상 완료에서 finish는 정확히 한 번만 수행한다.
- parser 자체 실패 또는 interruption에서 관계 검증으로 원래 오류를 대체하지 않는다. Publisher의 기존 cancel/terminal 직렬화는 유지한다.
- `Session.finish()`를 계층 확정 시점으로 정의한다. 추가 `abort()`가 필요한 사용자 자원 정리용 default 메서드는 API 추가 없이 처리 가능한지를 먼저 확인하고, 불필요하면 도입하지 않는다.

전방 참조가 있으므로 일부 Block/Chunk는 문서 검증 완료 전에 방출될 수 있다. 성공은 정상 완료 검증 이후에만 확정된다. 문서 전체를 버퍼링하거나 DB rollback을 제공하는 것은 이번 범위가 아니다.

### 3.7 Chunk와 기존 JSON

- 구조 경계 알고리즘의 현재 네 규칙을 유지하고, 잘못된 경계가 테스트로 확인될 때만 수정한다.
- `parentBlockIds`는 기존 선택적 진단 메타데이터로 남겨도 된다. 이 값의 저장·조회·존재가 Chunk 생성의 전제가 되지 않으며, 새 필수 필드로 만들지 않는다.
- 의미 있는 동등성 비교는 content·Token·BlockRef·index·type·parentIndex·위치·역할 메타데이터로 수행한다. 선택적 진단 키만으로 내용 보존을 증명하지 않는다.
- 부모가 저장된 Block JSON은 그대로 재생성 입력으로 사용할 수 있다. 부모 없는 구버전 JSON의 단순 rechunk는 부모를 새로 만들지 않는다. 재파싱 또는 명시적인 계층 보완이 먼저 필요하다는 사용 계약을 문서화한다.

## 4. 구조 및 API 변경 계획

| 대상 | 계획 |
|---|---|
| parser 구조 영역 | `BlockHierarchyLimits`, `BlockHierarchyValidator` 추가. session 전체의 ID 관계 검증 책임을 분리한다. |
| 공통 상태 계산 | `BlockHierarchyState` 또는 동등한 작은 공통 도구로 TITLE/HEADING/LIST/Break 상태를 공유한다. format별 식별·포함 판단은 포맷 구현에 둔다. |
| DefaultBlockHierarchyResolver | 내장/복사 SPI/불투명 커스텀 경로를 구분하고 관계 validator를 session마다 생성한다. |
| BlockHierarchyResolver.Session | 기존 accept/finish 메서드를 유지한다. 정상 종료에서만 확정한다는 계약을 문서화한다. |
| BlockDTO·Blocks | 기존 record 필드·생성자를 유지한다. 선택적 구조 복사 SPI 지원 및 불투명 객체의 원본 보존을 추가한다. |
| HeadingBlockHierarchy | 공통 상태 계산에 위임한다. format별 ID prefix는 유지하고 중복된 수준 탐색·Break 정책을 제거한다. |
| AbstractDocumentParser / AbstractStreamingDocumentParser | finish 위치와 완료/취소/예외 경로를 수정한다. 기존 resolver 주입 생성자와 기본 생성자를 유지한다. |
| ChunkAccumulator | 이미지 contentType 조회를 null-safe로 변경한다. 구조 경계는 회귀 테스트를 기준으로 필요한 수정만 수행한다. |
| processing | 검증 테스트를 우선 추가한다. 완료 검증과 연결되는 실제 결함이 확인되는 경우에만 최소 수정하고 보고한다. |

신규 클래스명은 위 이름을 기준으로 하며, 동일 역할이 이미 존재하면 중복 생성하지 않고 활용한다. 신규 SPI의 JSON 형태·반환값·타입 보존은 테스트로 확인한다.

## 5. 단계별 구현 계획 — 6단계

### 단계 1: 공통 계층 검증과 관계 상태 계산

**작업**
1. 기존 무결성 결함을 `BlockHierarchyValidatorTest`와 `DefaultBlockHierarchyResolverTest`로 고정한다.
2. 제한 설정·관계 validator·공통 상태 계산을 구현한다.
3. 내장 Block의 고유 ID, 전방 참조, 반복형 순환·깊이 검증 및 TITLE/Heading/List/Break 정책을 적용한다.
4. 두 가상 저장 배치에 나눠 accept한 부모·자식과 문서별 session 격리를 검증한다.

**주요 파일**: parser의 `structure/` 하위 신규 도구와 `impl/DefaultBlockHierarchyResolver.java`, 해당 테스트.

**완료 기준**: null/유효 부모, 중복 order/ID, 자기참조, 정상·없는 전방 부모, 순환, 제한 경계와 큰 값, 레벨 건너뛰기, 두 Break 정책의 직접 기대값 테스트가 통과한다. 기존 core 회귀의 신규 실패가 없다.

**검증**
```bash
./gradlew :now-ncf:now-ncf-parser:test --console=plain
```

**보고서**: `aiworks/working/task_m100_58_stage1.md`. 다음 단계·커밋은 별도 승인 후 수행한다.

### 단계 2: 정상 완료 검증과 커스텀 Block 호환성

**작업**
1. 구조 복사 선택적 SPI, 내장 record 복사, 불투명 커스텀 원본 보존을 구현한다.
2. Standard/Streaming의 정상 완료·취소·예외 경로를 3.6 정책으로 정리한다.
3. 복사 SPI의 결과에서 요청 ID/parent·order·type·location 일치 여부를 방어적으로 확인하고, payload 보존은 구현별 테스트로 검증한다.
4. 성공 완료 이벤트 이전 검증, 정확히 한 번 finish, 최초 예외 보존, 문서 간 상태 격리를 테스트한다.

**주요 파일**: cmm의 `dto/BlockStructureCopyable.java`·`Blocks.java`, parser의 `BlockHierarchyProcessor.java`, `AbstractDocumentParser.java`, `streaming/AbstractStreamingDocumentParser.java`, 해당 테스트.

**완료 기준**: 커스텀 추가 필드·타입·본문·위치를 유지하고, 없는 부모 문서에서 DocumentCompleted/onComplete 성공이 전달되지 않는다. 취소는 미완성 관계 오류를 만들지 않으며 최초 parser 예외가 유지된다.

**검증**
```bash
./gradlew :now-ncf:now-ncf-cmm:test :now-ncf:now-ncf-parser:test --console=plain
./gradlew :now-ncf:now-ncf-parser-default:compileJava :now-ncf:now-ncf-chunker-default:compileJava :now-ncf:now-ncf-processing:compileJava --console=plain
```

**보고서**: `aiworks/working/task_m100_58_stage2.md`. 실제 API 영향과 불투명 사용자 타입의 지원 한계를 기록한다.

### 단계 3: HTML 계층 생성 안정화

**작업**
1. Standard/Streaming Heading 상태 갱신을 실제 생성 시점으로 이동한다.
2. HTML List container/item 상태와 직접 부모를 구현한다. 중첩 전후 text fragment·빈 항목·연속된 별도 목록을 검증한다.
3. Table ID 예약과 Table 내부 이미지의 전방 부모 참조를 적용한다. 공백/빈 Table·이미지 없는 Table·이미지만 있는 Table의 정책을 테스트한다.
4. 공유 도구로 Heading/Break 정책을 통일하되 HTML Parser callback의 기존 본문 처리와 제한은 유지한다.

**주요 파일**: `html/HtmlParserEngine.java`, `html/HtmlStreamingDocumentParser.java`, `support/HeadingBlockHierarchy.java` 또는 공유 도구 접점, `HtmlDocumentParserTest`, 신규 `HtmlHierarchyStreamingTest`.

**완료 기준**: 빈 Heading의 고아 참조가 없어지고, 상위/하위 List·Table 이미지의 직접 부모가 정확하다. 기존 text 순서와 내용, HTML의 이미지 선행 순서를 보존한다. 동일 fixture의 Standard/Streaming Block·관계 결과가 일치한다.

**검증**
```bash
./gradlew :now-ncf:now-ncf-parser-default:test --tests '*HtmlDocumentParserTest' --tests '*HtmlHierarchyStreamingTest' --console=plain
```

**보고서**: `aiworks/working/task_m100_58_stage3.md`. 지원하지 않는 중첩 Table 등은 별도 한계로 명시한다.

### 단계 4: DOCX·Markdown 포함 관계와 포맷 회귀

**작업**
1. DOCX Standard의 Table 이미지에 직접 parent를 전달한다.
2. DOCX Streaming Table Cell에서 Picture 관계를 수집하고 기존 이미지 방출 경로로 연결한다. 그림별 ID를 동기와 맞춘다.
3. DOCX/Markdown에서 신뢰 가능한 listLevel과 목록 경계를 사용해 직접 항목 부모를 계산한다.
4. Markdown의 Standard/Streaming 합성 ID prefix·Heading·Break 정책을 맞춘다. 기존 Parser 제공 ID는 보존한다.
5. DOC의 중복 Heading 계산을 공통 도구와 맞추고, HWPX의 Table 이미지 및 Heading 가능한 타 포맷의 공통 정책 영향을 회귀 확인한다.

**주요 파일**: `doc/DocBlockParser.java`, `docx/DocxBlockParser.java`, `docx/DocxStreamingDocumentParser.java`, `markdown/MarkdownBlockParser.java`, `markdown/MarkdownStreamingDocumentParser.java`, 해당 포맷의 신규 `*BlockHierarchyTest`.

**완료 기준**: 지원 fixture에서 직접 부모와 ID·본문·순서가 기대값을 만족한다. DOCX Table 이미지가 native Streaming에서 무음 유실되지 않는다. 같은 지원 입력의 동기/Streaming 결과가 일치하며, 미지원 목록/중첩 Table은 지원 완료로 기록하지 않는다.

**검증**
```bash
./gradlew :now-ncf:now-ncf-parser-default:test --tests '*BlockHierarchyTest' --tests '*HtmlHierarchyStreamingTest' --console=plain
```

**보고서**: `aiworks/working/task_m100_58_stage4.md`. 기존 DOCX 실패 3건과 별개로 신규 계층 검증 결과를 기록한다.

### 단계 5: 부모 기반 Chunk 분할·이미지 NPE 보완

**작업**
1. `storeRef == null`이면 contentType 메타를 생략하고 나머지 IMAGE placeholder/메타를 보존한다.
2. 부모 변경 네 규칙과 Token target/max/overlap·긴 단일 Block·빈 Block·최종 잔여 Chunk의 조합 테스트를 확장한다.
3. Table/Image/List가 포함되는 동기/Streaming 기본 Chunk 및 Parent/Child 결과를 비교한다.
4. 원본 위치·blockRefs·offset·structured 0/0·Parent 원문 재구성과 정상 반복 내용 보존을 검증한다.
5. 선택적 parentBlockIds 메타에 의존하지 않는 내용·참조 검증을 사용한다.

**주요 파일**: `chunker/support/ChunkAccumulator.java`, 필요한 최소 Chunk 구현 수정, `ParentBlockHierarchyChunkingTest`, `ChunkAccumulatorTest`, `ChunkConsistencyTest`, 구조형 보존·동등성 테스트.

**완료 기준**: 이미지 NPE 19건이 해소되고, 부모 경계에서 이전 overlap이 넘어가지 않는다. 같은 입력의 Chunk 본문·refs·parentIndex가 동등하다. Table header·Token overlap·반복 이미지 등 의도된 중복은 보존한다.

**검증**
```bash
./gradlew :now-ncf:now-ncf-chunker:test :now-ncf:now-ncf-chunker-default:test --console=plain
```

기존 ParentChild chunker name 기대값 실패는 현재 구현·SPI와 대조해 기록한다. 이름만의 불일치를 이유로 본문 테스트를 제외하지 않으며, 무관한 테스트 정정은 별도 승인 없이 수행하지 않는다.

**보고서**: `aiworks/working/task_m100_58_stage5.md`.

### 단계 6: 전체 흐름 검증·매뉴얼·최종 결과

**작업**
1. HTML·DOCX·Markdown의 결정적 fixture로 Parse → Block → Chunk 통합을 검증한다. 직접 기대값 확인과 동기/Streaming 비교를 함께 사용한다.
2. processing의 기존 streaming 완료·오류·rechunk 테스트를 실행해 성공 검증 시점과 관계있는 회귀를 확인한다.
3. 부모 관계 없는 기존 JSON의 사용 계약 및 부모 있는 JSON의 재생성 원칙을 문서화한다. DB 연동 구현은 수정하지 않는다.
4. Parser/Chunker 매뉴얼에 제한·전방 참조·Root/Break·커스텀 Block·직접 포함 한계와 항상 적용하는 부모 경계 정책을 반영한다.
5. 모듈 빌드·기존 실패 분류·graphify 갱신을 수행하고, 단계 및 최종 결과보고서와 오늘 할일을 갱신한다.

**검증**
```bash
./gradlew :now-ncf:now-ncf-processing:test --console=plain
./gradlew :now-ncf:now-ncf-cmm:build :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-chunker:build --console=plain
./gradlew :now-ncf:now-ncf-parser-default:build --console=plain
./gradlew :now-ncf:now-ncf-chunker-default:build --console=plain
graphify update .
```

통합 테스트는 Java 모듈 의존 관계를 확인하여 기존 processing 테스트 또는 해당 기능 모듈의 테스트에 배치한다. 테스트만을 위해 역방향 모듈 의존성을 추가하지 않는다.

**완료 기준**: 수행계획서 수락 기준별 증거가 연결되고, 관련 신규 테스트·회귀가 통과한다. 무관한 기존 실패가 남으면 빌드 실패와 검증 한계를 그대로 기록한다. 새로운 관련 실패를 기지 실패로 숨기지 않는다.

**산출물**: `aiworks/working/task_m100_58_stage6.md`, `aiworks/report/task_m100_58_report.md`, `aiworks/todos/todo_20260930.md`, 관련 매뉴얼. merge·push·이슈 close는 수행하지 않는다.

## 6. 검증 예산과 기준선 관리

- 현재 선행 기준선: parser 17/17 성공, parser-default 70개 중 6개 실패, chunker-default 64개 중 20개 실패.
- 새 테스트는 사용자 입력부터 공개 결과까지 결정적으로 재현한다. timeout은 hang 방지용이며 성능을 시간 수치로 단정하지 않는다.
- 단계 1~5는 해당 책임의 테스트와 API 영향 컴파일만 실행한다. 단계 6에서 전체 대상 모듈·processing 검증을 수행한다.
- 처리 정책·본문·참조 중 서로 다른 주장을 한 종류의 비교 결과만으로 증명하지 않는다. 직접 기대값 검증과 동등성 검증을 결합한다.
- 코드·fixture·환경이 그대로인 기존 기준선은 재사용한다. 새 관련 실패나 소비 API 변경이 있을 때 필요한 범위만 추가 검증한다.
- 실패 이름·원인·이슈 관련성·직전 단계 대비 변화를 보고서에 기록한다. 실행 실패를 통과로 기록하거나 테스트를 삭제·무음 skip해 결과를 정리하지 않는다.
- 관계 상태가 본문을 적재하지 않는지는 코드와 대형 관계 fixture로 확인한다. Heap 사용량의 정량 보장이나 DB 원자성은 주장하지 않는다.

## 7. 승인·커밋 및 제외 범위

- 본 구현계획서 내용 승인 후 단계 1 소스 수정 승인 범위를 확인하고 시작한다.
- 각 단계 완료보고서를 제출한 뒤 다음 단계 승인을 요청한다. 커밋은 명시적 승인 후에만 수행한다.
- 커밋 시 해당 단계 소스·테스트·단계 보고서를 함께 포함하고 사용자 작업을 임의로 stage하지 않는다.
- 마지막 단계의 최종 보고·오늘 할일도 타스크 브랜치에 남기며, merge 전 미커밋 파일이 없는지 확인한다. 승인 없는 merge·push·squash·close는 하지 않는다.
- JPA, DB FK/Cascade, CLOB 저장 방식, FLM 저장·삭제 정책, DBML 정정, Embedding/Vector/Retrieval은 제외한다.
- 신규 문서 포맷, 행·셀의 별도 Block화, 새 Parser 엔진, 운영 데이터 마이그레이션 및 무관한 기존 테스트 일괄 수정은 제외한다.
