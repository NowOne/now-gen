# 단계 완료 보고서 - Provenance 및 BlockRef 검증 강화 Stage 4

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #55 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task55 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 4 - blockRefs·파생 필드 정합성 회귀 고정 및 streaming source-map lifecycle 보정 |
| 상태 | 완료 |

## 2. 작업 내용

- `ChunkConsistencyTest` 신규: `blockRefs`와 파생 필드의 정합성 불변식을 네 청킹 경로에서 고정한다.
  - `blockOrders` == `blockRefs` 순서의 distinct blockOrder
  - `blockIds` == `blockRefs`의 non-null blockId distinct 목록
  - `startLocation`/`endLocation` == refs 순서의 첫/마지막 non-null location
  - TextBlock ref: `0 <= start < end <= text.length()` 및 `blockId` 일치, 구조형(Table/Sheet/Image) ref: `start==0 && end==0`
  - 일반 동기·일반 streaming·PC 동기·PC streaming 혼합 문서(Text+Table+Sheet+Image) 4개와 `Text → Heading → finish()` 시나리오 1개(총 5개).
- streaming source-map lifecycle 보정을 반영했다.
  - `ParentChildStreamingChunker.pruneBlockCache(List<ChunkDTO.Info> upcoming)`로 변경해, 방출된 parent의 block만 정리하고 현재 parent에 편입된 child와 **아직 parent에 편입될 child(현재 배치)**가 참조하는 모든 order를 보존한다.
  - 정상 `Text → Heading → finish()` 흐름에서 heading reset과 parent flush가 겹쳐 prune이 실행되어도 heading block이 missing으로 오탐되어 fail-fast가 발생하지 않음을 검증한다.
- #54의 기존 29개 테스트가 그대로 통과함을 회귀 확인했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/src/main/java/com/nowone/cm/parser/chunk/impl/ParentChildStreamingChunker.java` | `pruneBlockCache(upcoming)` — 현재 배치 child order 보존(lifecycle 보정) |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ChunkConsistencyTest.java` | 네 경로 정합성 불변식 4개 + `Text→Heading→finish` 시나리오 1개 신규 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/chunk/ProvenanceValidationTest.java` | heading reset·prune 후 중복 order 재입력 거부 시나리오 유지 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공** — 모듈 테스트 53개 통과(#54 29개 + #55 신규 24개)

- 네 경로 혼합 문서 chunk·child·parent 모두 정합성 불변식 충족, 구조형 parent는 `CHILD_DEDUP` 유지.
- `Text → Heading → finish()`에서 `PARENT, CHILD, PARENT, CHILD` 순서로 생성되고 parent는 `BLOCK` 재구성, heading block missing 오탐 없음.
- 기존 SHEET/IMAGE 직렬화·break 제외·동기/스트리밍 동등성 29개 회귀 없음.

## 5. Oracle Gate 결과

| 차수 | 결과 | 내용 |
|---|---|---|
| 1차 | 보정 | 중복 blockOrder의 무음 overwrite·병합 경로 식별 → session 전역 seen-order·`putIfAbsent` fail-fast 보정(Stage 2) |
| 2차 | 보정 | 동일 BlockKey 결함 ref가 min/max 병합에 숨는 문제와 streaming source-map prune 오탐(Text→Heading→finish) 식별 → raw pre-merge 검증(Stage 3)·upcoming 보존 prune 보정(Stage 4) |
| 3차 | **PASS** | 모든 보정 반영 후 `ChunkConsistencyTest`·`ProvenanceValidationTest`·기존 29개로 재검증 완료 |

## 6. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 4의 정합성 고정과 streaming lifecycle 보정, Oracle Gate 3차 PASS 결과를 기록한다.

## 7. 다음 단계

Stage 5: 매뉴얼·문서 갱신 및 최종 빌드 검증.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료