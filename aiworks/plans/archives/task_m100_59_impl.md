# 구현 계획서 — NCF Block Canonical IR 리팩토링

## 1. 기본 정보와 승인

| 항목 | 내용 |
|---|---|
| 이슈 / 원문 | #59 / https://github.com/NowOne/now-msa/issues/59 |
| 수행계획서 | [task_m100_59.md](task_m100_59.md) — 먼저 작성 완료 |
| 분석 | [task_m100_59_analysis.md](../../tech/task_m100_59_analysis.md) — §29의 12섹션 |
| 브랜치 / 마일스톤 | `local/task59` / GitHub `V1.0.0`, 문서 `m100` |
| 작성일 / 상태 | 2026-10-01 / 5단계 구현·계획된 검증·회귀 분류·문서 범위 완료, 신규 회귀 0([최종 보고](../../report/archives/task_m100_59_report.md)). 유효 554개/통과 546/기존 실패 8, build exit 1. 전체 green·‘기존 Parser 테스트 모두 통과’ 미충족, Git 반영·close 미완료. merge/close 가능 판정 아님 |
| 승인 | 사용자 `/todaytodo #59` 및 “모든 단계 승인 끝까지 완료” 지시 전달. 승인 범위의 단계는 계속 진행 |

이 문서는 구현 담당자의 작업 계약이며 초기 문서 담당 범위는 역사적 이력이다. 현재 5단계 결과는 최종 보고서를 따른다. 이번 최종 문서 lane은 소스·테스트·Git·graph를 변경하지 않는다. 일괄 승인은 Git 커밋·push·merge·이슈 close 요청이 아니며 별도 명시 요청이 필요하다. 구현/검증 범위 완료와 전체 green·행정 처리 완료를 분리한다.

## 2. 코어·복사 호환 계약

- 기존 `BlockDTO.Block`에 default `metadata()`를 추가하며 반환값은 `Map.of()`다. 기존 사용자 Block에 새 구현을 강제하지 않는다.
- `TextBlock`, `TableBlock`, `SheetBlock`, `ImageBlock`, `VideoBlock`, `AudioBlock`, `BreakBlock`의 마지막 component로 `Map<String,Object> metadata`를 추가한다.
- 각 compact constructor는 `metadata == null ? Map.of() : Map.copyOf(metadata)`를 적용한다. 기존 compact constructor의 타입·rows/cells·attributes 처리를 유지한다.
- record의 이전 canonical 생성자와 모든 편의 생성자·Table 변환 생성자는 기존 시그니처의 overload로 남기고 빈 metadata를 전달한다. 소스 호환을 확인하며 바이너리 호환을 검증 없이 보장한다고 쓰지 않는다.
- `Map.copyOf`는 외곽 Map 방어 복사다. 재귀 deep freeze나 임의 라이브러리 객체 직렬화 지원은 추가하지 않는다. Parser는 JSON-safe 스칼라/Map/List로 된 불변 중첩 snapshot을 생성하고 null key/value를 넣지 않는다. 확보하지 못한 속성은 생략한다.
- `Blocks.withStructure()`는 내장 7종 payload·metadata를 유지한다. 선택적 `BlockStructureCopyable` 반환값 검사에 metadata 보존을 포함하고, 같은 class/order/type/location 및 요청 ID·parent 검사도 유지한다. 사용자 payload 보존은 구현별 테스트로 확인한다.
- metadata namespace별 이름·인덱스 기준은 해당 포맷 테스트로 확정하고 결과 문서에 남긴다. styleName/headingLevel/listLevel/codeLanguage는 기존 `TextAttrs`와 중복 저장하지 않는다.

## 3. ID·order·완료 계약

| 항목 | 계약 |
|---|---|
| blockId | 현재 Document/파싱 결과 내부 식별자. cross-version identity 아님 |
| parentBlockId | 같은 문서의 직접 부모 ID. root/불확실은 null, 정상 전방 참조 허용 |
| core order | 비음수·유일·strictly increasing. `5,9,20`과 같은 nonzero/sparse 입력 허용 |
| 공식 Parser / FLM | 0부터 연속 생성·저장. 코어 허용 범위와 별개인 공식 경로 계약 |
| 금지 | 음수·중복·역행을 정렬/재번호화로 복구하거나 부모 선행으로 재정렬 |
| lastOrder | 각 accept 입력 처리 성공 후에만 갱신. 거부된 입력으로 상태를 앞당기지 않음 |

기존 `BlockHierarchyValidator`에 order 검사를 결합하고 관계 검증을 새 프레임워크로 대체하지 않는다. `ChunkAccumulator`와 ParentChild Streaming session도 문서 전체 order를 검사한다. Heading에서 child accumulator가 교체되거나 cache가 prune되어도 ParentChild session의 `lastOrder`를 유지한다. non-content Break와 빈 Block도 입력 order 검증을 우회하지 않는다.

부모 존재·순환·깊이의 정상 종료 검증, 완료 이벤트 전에 검증, 최초 오류·취소 보존은 #58 계약을 유지한다. 일부 Streaming prefix가 이미 방출된 경우 전체 rollback을 보장하지 않는다. `lastOrder` 성공 후 갱신은 전체 session 상태의 트랜잭션 rollback을 새로 제공한다는 뜻이 아니다.

## 4. 단계별 구현 — 5단계

### 단계 1. 분석 및 기준선

**작업**

1. 이슈 원문 §23·§29·§28을 확인하고 기존 Block/Parser/Layout/Chunker/Streaming/codec 의존성을 상위 분석 결과와 대조한다.
2. 필수 12섹션 분석, 필수 변경/좋은 변경/유지/금지, 영향 경로, 최종 구조를 작성한다.
3. 별도 기준선 담당자는 변경 전 테스트 실행·환경·실패 이름·보고서 경로를 확보한다. #58 역사적 실패를 현재 재현으로 대체하지 않는다.
4. 문서 담당자는 참조경로, 정확한 5단계, A1~A14 및 이슈 수락 기준 연결을 검토한다.

**산출물**: [분석](../../tech/task_m100_59_analysis.md), [단계 1 보고](../../working/archives/task_m100_59_stage1.md), [별도 기준선 증거](../../tech/task_m100_59_baseline.md).

**완료 기준 및 현재 판정**: 분석·기준선 확보 및 단계 1~5 구현·계획된 검증·회귀 분류·문서 범위와 상위 증거 reconcile이 완료되었다([단계 5](../../working/archives/task_m100_59_stage5.md), [최종 보고](../../report/archives/task_m100_59_report.md)). 기준선 295개/실패 8 대비 유효 554개/실패 8, 신규 259개 모두 통과다. 최종 build는 exit 1이며 전체 green·‘기존 Parser 테스트 모두 통과’는 미충족이다. formal close/merge 가능 판정이나 Git 반영 완료를 선언하지 않는다.

### 단계 2. 코어 모델과 호환성

**담당**: core 구현 담당.

**주요 파일**

- `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/BlockDTO.java`
- `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/Blocks.java`
- `now-ncf/now-ncf-cmm/src/main/java/com/nowone/ncf/dto/BlockStructureCopyable.java`
- 해당 모듈의 metadata·기존 생성자·구조 복사 계약 테스트

**작업·검증**

1. 7개 record에 metadata를 추가하고 모든 기존 생성자 overload를 유지한다.
2. 기본 사용자 Block의 빈 metadata, null→empty, 입력 Map 변경과의 분리, 외곽 Map 수정 거부를 검증한다.
3. 내장 7종 `withStructure()`에서 metadata·본문·위치·타입 보존을 직접 확인한다. 기존 enum/TextAttrs/Location은 변경하지 않는다.
4. SPI 반환 metadata 유실을 진단 가능한 실패로 검출하고, 기존 default metadata 사용자 Block 및 불투명 사용자 객체 호환을 유지한다.
5. Document 내부 ID·parent·global order와 Parser의 JSON-safe 불변 snapshot 책임을 Javadoc/테스트로 명확히 한다.

**완료 기준**: A1~A3의 코어 증거 확보, 기존 호출부 컴파일 유지. deep freeze·신규 enum·중복 DTO 없음.

**담당자 검증 명령**

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:test --console=plain
.\gradlew.bat :now-ncf:now-ncf-parser:compileJava :now-ncf:now-ncf-parser-default:compileJava :now-ncf:now-ncf-chunker:compileJava :now-ncf:now-ncf-chunker-default:compileJava --console=plain
```

### 단계 3. 구조 검증·포맷 metadata·JSON 렌더러

**담당**: structure 구현 담당, 각 format 구현 담당. 이들은 자신의 변경 경로와 테스트 증거를 소유한다.

**주요 경로**

- `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/structure/` — 기존 Validator/Resolver/Processor
- `now-ncf/now-ncf-parser/src/main/java/com/nowone/ncf/parser/renderer/impl/JsonDocumentRenderer.java`
- `now-ncf/now-ncf-parser-default/src/main/java/com/nowone/ncf/parser/` — 기존 포맷 패키지 및 동기/Streaming 구현
- 기존 `layout/`, `LayoutDTO`, 포맷 내부 Layout mapper의 metadata 전달 접점

**작업**

1. Validator의 비음수·유일·증가 검사 및 성공 후 `lastOrder` 갱신을 구현한다. `0,1,2`, `5,9,20` 정상 / 음수·같은 값·역행 비정상을 직접 검증한다.
2. 구조 후처리·Layout 변환에서도 metadata를 전달하고 기존 직접 부모·전방 참조·완료·취소·오류 정책을 유지한다. 새 StructureAnalyzer/Resolver SPI는 만들지 않는다.
3. 아래 표의 원본 정보 중 각 경로에서 확실한 것만 namespace로 보존한다. 미지원 속성은 생략·한계 기록하며 새 추출 엔진을 만들지 않는다.

| 포맷 | 제한적 metadata | 핵심 검증 |
|---|---|---|
| PDF | fontSize, bold, bounds | 기존 Layout/semantic 분류 유지, 실제 원본 값 및 페이지 위치 |
| HTML | tag, domPath | 실제 tag 및 제공 가능한 경로, 기존 List/Table 이미지 parent 유지 |
| DOCX | bodyIndex | 동기/Streaming의 body 순번 의미 동등, Table 및 이미지 포함 |
| HWPX | section/paragraph index | 동기/Streaming 좌표 동등, Heading 추측 없음 |
| PPT/PPTX | shapeId, placeholder | 해당 library/XML 경로에서 실제 확보한 값만 사용 |
| XLS/XLSX | range, sheet index | 실제 범위·인덱스 의미, 기존 Sheet ID 이름 유지 |
| TXT | line 관련 좌표 | 원본 line 추적이 가능한 경로만 보존 |
| JSON/JSONL | record 또는 line | 원본 record/line을 확보한 경로만 보존 |

4. style·heading는 기존 TextAttrs에만 둔다. `Location` null을 허용하고 미확인 page/section/shape 좌표를 추측하지 않는다.
5. 수동 JsonDocumentRenderer에 `parentBlockId`·metadata를 출력하고, null `storeRef`를 안전하게 처리한다. resourceId/기존 payload 출력은 유지한다.

**완료 기준**: A3~A7·A9·A12의 담당 범위 증거 확보. PDF·DOCX·HWPX·HTML·PPTX·XLSX·TXT는 직접 기대값 및 지원되는 동기/Streaming 비교를 수행하고, JSON/JSONL·DOC/HWP/PPT/XLS/Markdown/Tika는 영향 범위를 검토한다. 두 경로가 같은 오류를 내지 않는지 직접 기대값도 확인한다.

**담당자 검증 명령**

```powershell
.\gradlew.bat :now-ncf:now-ncf-parser:test --console=plain
.\gradlew.bat :now-ncf:now-ncf-parser-default:test --console=plain
```

각 format 담당자는 우선 자신의 테스트만 `--tests`로 선택하여 실행하고 실제 선택 이름·명령·결과를 증거에 남긴다. 위 모듈 전체 실행의 중복 여부는 상위 통합 담당자가 조정한다.

### 단계 4. 저장 JSON 코덱과 청커 호환성

**담당**: codec 구현 담당, chunk 구현 담당.

**주요 파일·접점**

- `now-flm/now-flm-service-default/src/main/java/com/nowone/flm/service/ncf/FlmBlockJsonCodec.java` 및 테스트
- FLM의 실제 Gson `JsonUtil` Block JSON writer 호출 경로 — 저장 배치 정책은 유지
- `now-ncf/now-ncf-chunker/src/main/java/com/nowone/ncf/chunker/support/ChunkAccumulator.java`
- 같은 모듈의 `ParentChunkContentBuilder.java`
- `now-ncf/now-ncf-chunker-default/src/main/java/com/nowone/ncf/chunk/impl/`의 Default/ParentChild 동기·Streaming 구현과 테스트

**코덱 작업·검증**

1. 실제 JsonUtil writer가 만든 JSON을 Jackson 3 `tools.jackson` 기반 FlmBlockJsonCodec으로 읽는다. Jackson끼리 round-trip만 수행해 실제 저장 경로 검증을 대체하지 않는다.
2. metadata/parent 없는 legacy, parent 있는 legacy, metadata 없는/명시적 null인 JSON, metadata 포함 new JSON을 검증한다. 기존 type 누락 fallback·타입별 payload/Location/ID/order·7종 record 호환을 유지한다.
3. JSON-safe 중첩 Map/List/숫자·문자·boolean metadata의 의미 보존을 확인한다. 숫자 concrete class 동일성을 검증 없이 보장하지 않는다.
4. FLM은 공식 Parser의 0부터 연속 order 저장 계약을 유지한다. sparse 입력을 코어에서 허용한다고 FLM 저장에 normalization을 추가하지 않는다.
5. DB·JPA·CLOB batch 저장 변경이나 rechunk hierarchy 추론을 추가하지 않는다. 부모 없는 구버전 JSON은 계속 부모가 없으며 필요한 경우 재파싱을 사용한다.

**청커 작업·검증**

1. `ChunkAccumulator`와 ParentChild session에서 비음수·중복·역행 order를 거부하고 성공 후 `lastOrder`를 갱신한다.
2. Heading reset·target/max flush·cache prune·finish 이후 문서/session order 검증이 우회되지 않는지 확인한다. 실패 입력 이후 값 비교도 테스트하되 전체 rollback은 주장하지 않는다.
3. DefaultDocumentChunker/DefaultStreamingChunker 및 ParentChildDocumentChunker/ParentChildStreamingChunker에 동일 입력·옵션을 공급한다.
4. `splitOnParentChange=true` 기본값 및 명시적 false opt-out을 모두 검증한다. true의 구조 경계에서 이전 overlap이 다음 문맥으로 넘어가지 않아야 한다.
5. content·tokenCount·BlockRef·blockIds/orders·start/endLocation·index/type/parentIndex·역할 metadata·잔여 flush를 비교한다. Block metadata를 Chunk metadata로 무조건 복제하지 않는다.
6. Text offset fail-fast, 구조형 0/0, 정상 token overlap/Table header 반복/반복 이미지 내용 보존 및 Parent 원문 재구성/fallback을 유지한다.

**완료 기준**: A4·A8·A10·A11·A13의 직접 기대값 및 경로 동등성 증거 확보.

**담당자 검증 명령**

```powershell
.\gradlew.bat :now-flm:now-flm-service-default:test --tests '*FlmBlockJsonCodecTest' --console=plain
.\gradlew.bat :now-ncf:now-ncf-chunker:test :now-ncf:now-ncf-chunker-default:test --console=plain
```

`FlmBlockJsonCodecTest`는 **추가·실행 완료**되었다. FLM 기준선은 test NO-SOURCE였으며 현재 실제 writer 접점의 focused 및 모듈 전체 실행은 같은 37개 모두 통과했다([코덱 증거](../../tech/task_m100_59_codec.md), [단계 4 보고](../../working/archives/task_m100_59_stage4.md)). 위 계획 명령 자체는 실행 증거가 아니며 실제 재실행 명령·결과는 해당 보고서를 참조한다.

### 단계 5. 통합 회귀와 문서 정리

**담당**: 상위 통합 담당자. 각 구현 담당자의 증거를 취합하여 최종 결론을 낸다.

**작업**

1. 최소 7개 포맷의 Parse → Block → 저장 JSON → decode → Default/ParentChild Chunk 흐름에서 내용·구조·추적성이 유지되는지 검증한다. 해당 포맷에 실제 Streaming이 있으면 경로 비교를 포함한다.
2. processing/rechunk의 기존 완료·오류·구버전 JSON 사용 계약을 확인한다. 테스트만을 위한 역방향 module 의존성은 만들지 않는다.
3. A1~A14에 core/structure/format/codec/chunk 담당 증거를 연결하고 신규 회귀·현재 기준선 실패·환경 제한·미실행을 구분한다. 과거 #58 실패를 현재 실패의 증거로 사용하지 않는다.
4. 후속 승인 범위에서 Parser/Chunker 매뉴얼과 단계 2~5 보고서·최종 보고서를 정리하고 오늘 할일 상태를 실제 결과에 맞춰 갱신한다. 문서 담당자의 이번 쓰기 범위 밖 파일은 상위 담당자가 처리한다.
5. 향후 Knowledge 소비가 IR을 사용할 수 있다는 책임 경계만 문서화하며 미래 adapter 인터페이스·구현을 추가하지 않는다.

**통합 담당자의 검증 계획 명령**

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:build :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-parser-default:build :now-ncf:now-ncf-chunker:build :now-ncf:now-ncf-chunker-default:build :now-ncf:now-ncf-processing:test --console=plain
.\gradlew.bat :now-flm:now-flm-service-default:compileJava :now-flm:now-flm-service-default:test --tests '*FlmBlockJsonCodecTest' --console=plain
```

실제 통합 명령·선택 테스트·실패 분류는 상위 담당자가 확정한다. 무관 실패가 남으면 빌드 실패를 그대로 기재하고 관련 신규 검증 결과를 별도로 연결한다. 코드 담당자의 graphify 갱신은 상위 담당자가 조정하며 문서 담당자는 이번 범위에서 실행하지 않는다.

**완료 기준**: 이슈 §28 전체 기준과 수행계획 A1~A14의 결과·증거·제약을 설명할 수 있음. 통합 성공 또는 미완료를 증거에 따라 판정하며 실행하지 않은 항목을 성공으로 표시하지 않음.

## 5. 검증 증거 소유권과 인계

| 담당 | 증거 소유 범위 | 인계 항목 |
|---|---|---|
| 별도 기준선 담당 | 변경 전 실행 환경·실패 목록 | 별도 파일 실제 경로, 명령, 시점/대상 revision, 결과·제약 |
| core | 7종 metadata·생성자·복사 호환 | 테스트명·명령·결과, 소비 호출부 컴파일 |
| structure | Validator/Resolver/SPI·렌더러 | order·완료·metadata 보존·null storeRef 증거 |
| format | 포맷별 원본 추출·좌표·Streaming | namespace/key/인덱스 의미, 직접 기대값·동등성·미확보 속성 |
| codec | 실제 Gson→Jackson 3 및 legacy/new | writer 호출 경로·fixture·타입/metadata/payload 보존 |
| chunk | 네 청킹 경로·order·경계·provenance | true/opt-out·reset/prune·내용/refs/offset·동등 결과 |
| 문서 담당 | 문서 참조·5단계·수락 기준 누락 | 지정 5개 문서 및 검토 결과. 실행 테스트 증거 없음 |
| 상위 통합 | 담당 증거 취합과 최종 파이프라인 | 전체 기준 매핑·회귀/실패 분류·최종 결과 |

공통 증거는 최소한 실행 명령, 대상 revision/변경 상태, 테스트 이름, 실제 결과, 미실행/실패 사유 및 보고서 경로를 포함한다. 테스트 통과와 설계 문서 작성 완료를 혼동하지 않는다.

## 6. 이슈 §28 수락 기준 연결

- Canonical IR·객체 책임·ID·parent·global order: A1/A4/A5.
- 불필요한 depth/children 미추가 및 BlockType 최소 확장 검토: A2/A7 — 기존 enum으로 충분하므로 확장 없음.
- 완벽한 구조 분석 비강제·Layout 중복 없음·Location·Parser metadata: A5/A6/A7.
- Entity/Relation/Ontology/Embedding 미포함·미래 확장 독립성: A7/A13 — 미래 API 구현 없이 책임 경계만 확정.
- ParentChild 동기/Streaming·splitOnParentChange·Streaming 유지: A5/A10/A11.
- 기존 JSON 호환·Parser 회귀·hierarchy/order 테스트: A4/A8/A12/A14.

작성 당시 기준선 대기·수신 이력은 [단계 1](../../working/archives/task_m100_59_stage1.md)에 보존되어 있다. 현재 [단계 2](../../working/archives/task_m100_59_stage2.md)·[단계 3](../../working/archives/task_m100_59_stage3.md)·[단계 4](../../working/archives/task_m100_59_stage4.md)·[단계 5](../../working/archives/task_m100_59_stage5.md)의 계획 범위·증거 reconcile과 [최종 보고](../../report/archives/task_m100_59_report.md)가 완료되었다. 실제 9포맷/17 context pipeline 및 최종 유효 554개(이번285+재사용269), 신규259 통과·기존8 실패와 AST graph 완료는 [최종 실행](../../tech/task_m100_59_final_verification.md)을 따른다. 위 계획 명령은 실행 증거가 아니며 전체 green·모든 수락 기준 충족 또는 close/merge 가능 판정은 하지 않는다. repository 커밋 요구는 미커밋 상태의 행정 대기 사항이다.
