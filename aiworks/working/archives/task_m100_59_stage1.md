# 단계 1 완료 보고 — NCF Block Canonical IR 분석 및 기준선

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 | #59 / GitHub `V1.0.0`, 문서 `m100` |
| 브랜치 / 작성일 | `local/task59` / 2026-10-01 |
| 단계 | 1 — 분석 및 기준선 |
| 상태 | **분석·실행 기준선 확보 및 상위 담당자의 단계 1 통합 판정 완료. 기준선 BUILD FAILED 유지, 테스트 성공 아님** |
| 승인 | 사용자 `/todaytodo #59` 및 “모든 단계 승인 끝까지 완료” 지시 전달 |
| 문서 담당 범위 | 지정 문서만 작성·상태 갱신, 소스 변경 없음 |

이미 일괄 승인한 수행계획·구현계획·후속 단계는 반복 승인 요청으로 중단하지 않고 계속 진행한다. 상위 담당자는 계획·분석과 실행 기준선을 검토하여 단계 1을 완료 판정했다. 현재 단계 2 core 담당자가 `now-ncf-cmm`과 단계 2 보고서만 구현 중이며, 단계 2 완료나 이슈 최종 통합 성공은 선언하지 않는다. 커밋·push·merge·close는 일괄 승인의 자동 실행 대상이 아니며 각각 별도 명시 요청이 필요하다.

## 2. 수행 내용과 산출물

1. `AGENTS.md`, 필수 architecture/webui 지침, 관련 `docs/manual/` Parser/Chunker 매뉴얼 및 `docs/db/dbml/flm.dbml` 저장 구조를 확인했다.
2. `gh issue view 59 --repo NowOne/now-msa`로 원문·V1.0.0 마일스톤·§29 분석 순서/12섹션·§28 수락 기준을 확인했다.
3. 기존 `local/task59` 브랜치와 사용자가 만든 오늘 할일 #59 행을 확인했다. 브랜치/이슈/Git 이력은 변경하지 않았다.
4. [수행계획서](../../plans/archives/task_m100_59.md)를 먼저 작성한 뒤 [구현계획서](../../plans/archives/task_m100_59_impl.md)를 작성했다.
5. [12섹션 분석](../../tech/task_m100_59_analysis.md)에 상위 담당자의 확정 설계·현재 모델·Parser 표·영향·금지사항·최종 구조·5단계 순서를 반영했다.
6. 오늘 할일은 기존 사용자가 생성한 #59 항목의 상태만 진행/통합 검증 대기로 갱신했다. 신규 행이나 별도 업무는 추가하지 않았다.

## 3. 확정 결론

- 기존 7 Block record·TextAttrs·Location·enum 및 모든 기존 생성자를 유지한다. 공통 metadata default와 마지막 Map component만 최소 추가한다.
- null→empty, `Map.copyOf` 외곽 복사이며 JSON-safe 불변 nested snapshot은 Parser 계약이다. deep freeze는 만들지 않는다.
- 구조 복사·SPI 검사에서 metadata를 보존한다. ID는 Document 내부, parent는 같은 문서 직접 부모·전방 참조 가능이다.
- order는 비음수·유일·엄격 증가다. NCF core의 sparse/nonzero 입력과 공식 Parser/FLM의 0부터 연속 정책을 구분하고 normalization을 금지한다. Validator/Accumulator/ParentChild session은 성공 후 lastOrder를 갱신한다.
- 각 포맷에서 실제 확보한 원본 정보만 namespace로 보존한다. DOCX/HWPX 좌표 동등성 및 기존 TextAttrs 중복 금지, HWPX Heading 추측 금지를 명시했다.
- 실제 Gson JsonUtil writer→Jackson 3 FlmBlockJsonCodec legacy/new JSON, 수동 JSON renderer parent/metadata·null storeRef, 네 청킹 경로 true/opt-out·provenance를 검증 대상으로 확정했다.
- Layout/Resolver 중복 SPI·SECTION/Role/Content/ParsedBlock/Knowledge/confidence/children·미래 adapter API·rechunk hierarchy 추론은 추가하지 않는다.

## 4. 기준선 증거 — 최초 대기 후 별도 담당 결과 수신

작성 시작 시 별도 기준선은 실행 중이어서 대기로 기록했다. 문서 검토 중 실제 [기준선 별도 파일](../../tech/task_m100_59_baseline.md)을 수신하여 링크와 결과를 반영했다. 이 파일은 이번 문서 담당자의 허용 쓰기 범위 밖이며 생성·수정하지 않았다. 문서 담당자가 미실행한 테스트를 성공으로 기록하지 않고 별도 담당 증거를 인용한다.

| 항목 | 현재 보고 |
|---|---|
| 기준선 테스트 명령/실행 환경/대상 revision | 별도 파일 §2~§3. HEAD `d4c1e08ff9a83794bd795068f0097e78c2e470d2`, JDK 25.0.3 / Gradle 9.1.0 |
| 현재 실행 테스트 수·통과 수·실패 수 | 별도 담당: 295개 실행·287개 통과·8개 실패. exit 1 / BUILD FAILED |
| 현재 실패 이름·원인·관련성 | 별도 파일 §5의 실제 XML 증거. parser-default 6, chunker-default 이름 assertion 1, processing 상대 fixture 경로 1 |
| 미실행 대상 | now-ncf-chunker와 now-flm-service-default: NO-SOURCE. FLM 운영 컴파일 완료와 동작 테스트를 구분 |
| #58 역사적 실패 6+1+1 | 과거 수치 전재 아님. 위 현재 분포는 별도 #59 실제 실행·실패 식별자로 확인 |
| 단계 1 검증 판정 | 분석·실행 기준선 확보에 대한 상위 통합 판정 완료. 기준선 테스트 성공 아님. 구현 후 delta 및 이슈 최종 통합 검증은 후속 단계 |

## 5. 문서 담당 검증 및 제한

| 검토 항목 | 결과 |
|---|---|
| 허용 파일·문서 위치/파일명 | 지정된 5개 경로로 제한, m100/#59 한국어 문서 |
| 작성 순서 | 수행계획서 → 구현계획서 순서 준수 |
| 이슈 §29 필수 섹션 | 1~12 제목·내용 포함 |
| 구현 단계 | 분석+baseline / core / structure+formats+renderer / codec+chunker / integration+docs의 정확한 5단계 |
| 수락 기준 연결 | 수행계획 A1~A14 및 구현계획의 이슈 §28 연결표 포함 |
| 참조경로 | 기존 지침·소스 접점·#59 문서 간 참조 확인. 별도 baseline 실제 경로 수신 후 연결 |
| 테스트·빌드 | 이번 문서 담당자 미실행. 구현계획의 명령은 실행 결과가 아님 |
| 소스·Git 조작 | 소스 수정·stage·commit·push·merge·close 미수행 |

문서 담당자의 검토 결과와 단계 1 완료 판정은 코드·JSON·Parser·Chunker 동작 성공을 보장하지 않는다. 단계 1은 분석과 실행 기준선 확보 완료이며, 구현 후 최종 통합 판정과 회귀 분류는 상위 통합 담당자 책임이다.

## 6. 인계와 후속 진행

- core 담당: metadata·기존 생성자·내장 복사 호환 증거.
- structure 담당: SPI 보존 검사·Validator order·완료 정책·JSON renderer 증거.
- format 담당: 실제 원본 metadata·좌표 의미·동기/Streaming 및 포맷 회귀 증거.
- codec 담당: 실제 Gson writer→Jackson 3 legacy/new JSON 증거.
- chunk 담당: Default/ParentChild 동기/Streaming의 order·true/opt-out·provenance 증거.
- 상위 통합 담당: 수신한 기준선 결과와 구현 후 delta 비교, 각 lane 증거 취합, 단계 2~5 보고/최종 보고/후속 매뉴얼 및 통합 검증. 이번 문서 담당자는 이 밖의 파일을 작성하지 않는다.

사용자 일괄 승인에 따라 단계 1 완료 후 단계 2 core 구현을 진행 중이다. 후속 미실행·구현 후 통합 검증은 증거 확보 전까지 완료 처리하지 않는다. 기준선의 실제 실패와 NO-SOURCE를 성공으로 바꾸지 않는다.
