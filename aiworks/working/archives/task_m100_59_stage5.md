# #59 단계 5 완료보고 — 통합 파이프라인·최종 회귀 분류·문서

## 1. 승인·범위·판정

| 항목 | 내용 |
|---|---|
| 이슈 / 마일스톤 | #59 / m100 |
| 작성일 | 2026-10-02 |
| 작업 대상 | 작업지시자 및 최종 실행 증거의 `local/task59` 미커밋 작업 트리. 이번 문서 lane은 Git 조회·조작 없음 |
| 승인 | 사용자 “모든 단계 승인 끝까지 완료” 및 계속 진행 지시. 최종 실행 증거의 상위 읽기·reconcile 완료 인계 |
| 실행 증거 | [pipeline](../../tech/task_m100_59_pipeline.md), [최종 build·delta·graph](../../tech/task_m100_59_final_verification.md) |
| 판정 | **#59 구현 및 계획된 검증·회귀 분류·문서 범위 완료, 신규 회귀 0. 전체 green 및 ‘기존 Parser 테스트 모두 통과’ 기준은 미충족/제한** |
| 최종 보고 | [최종 결과보고서](../../report/archives/task_m100_59_report.md) |

단계 1~4 상위 reconcile에 이어 단계 5의 계획된 실행 증거가 확보되었다. 지정 affected build는 **exit 1 / BUILD FAILED**, 기준선과 동일한 기존 실패 8개다. 이 보고서는 merge 가능·formal close 가능 또는 모든 수락 기준 충족을 선언하지 않는다.

이번 lane은 보고서 2개 및 계획서 상태·결론, 기존 #59 todo 행만 작성했다. 테스트·빌드·formatter·Git·graph를 새로 실행하거나 소스·테스트를 수정하지 않았다. 아래 명령·수치는 담당자의 실제 실행 증거를 인용한 것이다.

## 2. 통합 파이프라인

- 최소 7포맷을 넘어 **PDF·DOCX·HWPX·HTML·PPTX·XLSX·TXT·JSON·JSONL 9포맷**, standard 9 + native parser 8 = **17 context** 검증 완료. 일반 JSON에는 native를 새로 만들지 않았다.
- 실제 Parser→Block→Gson `JsonUtil.objectToString(List<Block>)`→최대 2 Block씩 JSON 배치→Jackson 3 codec decode→Default/ParentChild 청킹을 실행했다.
- native parser는 실제 publisher 이벤트·완료 계약을 검증한 뒤 수집한 Block으로 Document를 만들고 **동기 청커**에 전달했다. streaming-to-streaming 저장 sink나 bounded-memory end-to-end 기동 증거가 아니다. native 청커 자체 동등성은 [단계 4](task_m100_59_stage4.md)의 별도 검증이다.
- 원본/복원 양쪽의 포맷 직접 기대값과 전체 payload·metadata·ID/parent/order/Location 및 Chunk content/tokens/refs/위치/index/type/parentIndex/역할 metadata를 확인했다. HTML 이미지→후속 Table 전방 부모 참조도 배치를 넘어 보존했다.
- XML metrics 합계: **70 Block / 39 JSON 배치 / Default 27 / Parent 17 / Child 27**. 동일 원본의 여러 실행 경로 합계이며 고유 원본 수가 아니다.
- focused **17/17**, FLM 전체 **54/54**(codec 37 + pipeline 17), failures/errors/skipped 0. focused는 전체에 포함되어 중복 합산하지 않는다.
- 최초 fixture compile classpath 실패는 기존 parser-default `runtimeElements`의 test-only project 연결로 해결했다. 신규 외부 dependency·production runtime/API·역방향 core 의존성은 없다. stage 4에서는 codec/build.gradle 미변경이었고, stage 5에서는 FLM build.gradle에 위 test-only 한 줄이 추가되었음을 구분한다.

담당자의 실제 명령:

```powershell
.\gradlew.bat :now-flm:now-flm-service-default:test --tests '*FlmCanonicalIrPipelineIntegrationTest' --console=plain
.\gradlew.bat :now-flm:now-flm-service-default:test --rerun --console=plain
```

의존성 연결 후 focused는 exit 0, 최종 scoped format/check 후 focused도 17/17, 필터 없는 전체는 exit 0 / 54/54다. 최초 컴파일 실패·임시 format script·정확한 후속 명령은 [pipeline §6](../../tech/task_m100_59_pipeline.md)에 보존되어 있다.

## 3. 최종 affected build 및 기준선 delta

실제 명령:

```powershell
.\gradlew.bat :now-ncf:now-ncf-cmm:build :now-ncf:now-ncf-parser:build :now-ncf:now-ncf-parser-default:build :now-ncf:now-ncf-chunker:build :now-ncf:now-ncf-chunker-default:build :now-ncf:now-ncf-processing:build :now-flm:now-flm-service-default:build --continue --console=plain
```

- **exit 1 / BUILD FAILED**, 1m 49s. 실패 task는 parser-default/chunker-default/processing test 3개다. 최종 컴파일 task 실패·Spotless check 실패·신규 테스트 실패는 0이다.
- 7개 모듈의 전체 Spotless check가 실제 실행·통과했다. production compileJava는 모두 UP-TO-DATE이며 새 javac 실행으로 표시하지 않는다. processing compileTestJava/test는 실제 실행했다.

| 모듈 | 기준선 tests / failures | 최종 유효 tests / 통과 / failures | 이번 test 상태 |
|---|---|---|---|
| cmm | 11 / 0 | 78 / 78 / 0 | UP-TO-DATE 재사용 |
| parser | 92 / 0 | 137 / 137 / 0 | UP-TO-DATE 재사용 |
| parser-default | 108 / 6 | 131 / 125 / 6 | 실제 재실행 |
| chunker | NO-SOURCE | NO-SOURCE | 통과 아님 |
| chunker-default | 71 / 1 | 141 / 140 / 1 | 실제 재실행 |
| processing | 13 / 1 | 13 / 12 / 1 | 실제 재실행 |
| FLM | NO-SOURCE | 54 / 54 / 0 | 직전 전체 실행 재사용 |
| **합계** | **295 / 8** | **554 / 546 / 8** | **이번 285 + 재사용 269** |

최종 유효 XML은 **59 suite, errors/skipped 0**이다. 이번 build의 실제 테스트는 **285개(통과 277 / 실패 8)**, 이전 유효 성공 결과 재사용은 **269개**다. 554개 전부 fresh 실행이라고 표현하지 않는다.

신규 통과 증가는 **67(core) + 45(structure/renderer) + 23(format) + 70(chunk) + 54(codec/pipeline) = 259**다. 기존 실패 증감은 0이다. DOCX 3개·PDF 3개·청커 name 1개·processing 누락 fixture 1개의 실패 식별자·원인은 현재 #59 기준선과 같다. 정확한 8개 목록은 [최종 보고 §5](../../report/archives/task_m100_59_report.md)에 연결한다.

## 4. AST graph와 변경 안전성

- 담당자 `graphify update .` **exit 0**, **22,203 nodes / 39,554 edges / 2,096 communities**. API/LLM 호출 없는 AST-only 갱신이다.
- 주요 current source_file과 codec/pipeline 테스트 노드를 확인했다. ignored generated graph.json/GRAPH_REPORT.md/manifest.json 3개 수정 및 AST cache 2,096개 추가, 삭제 0이다.
- docs semantic 재분석·모든 stale semantic node 제거는 수행/보장하지 않았다. graph.html은 노드 수 한도로 SKIPPED이며 AST graph 실패가 아니다.
- graph 전후 Java/Gradle **2,407개 SHA-256 변화 0**. 이 안전성 확인은 실행 담당자의 증거이며 이번 문서 작성 후의 새 해시 검증으로 주장하지 않는다.
- 실제 명령·로그·진단 및 초기 `graphify update --help`의 path 해석 실패는 [최종 검증 §2·§6](../../tech/task_m100_59_final_verification.md)에 보존한다.

## 5. 문서 완료·제한·행정 상태

- 실제 metadata 키·좌표·native granularity·legacy 저장/복원 및 청커 계약을 지정 매뉴얼 4개에 반영했다. [최종 보고](../../report/archives/task_m100_59_report.md)에 A1~A14와 이슈 §28 기준 연결·구현 결과·제약을 정리했다.
- 전체 green은 아니다. 이슈의 **‘기존 Parser 테스트 모두 통과’는 parser-default 기존 6개 실패로 미충족**, 지정 전체 build는 8개 실패로 제한된다. 무관 실패를 수정하거나 기존 기대값을 완화하지 않았다.
- DB/sink runtime·processing/rechunk 전체 orchestration·대용량 성능·전체 corpus·DOC/HWP 직접 fixture는 이 통합 테스트에서 검증하지 않았다. HTML unknown 이후 보수적 path 생략, PPTX/native granularity·ID, XLSX sheet/row 차이는 보존한다.
- 사용자 일괄 승인·계속 지시는 구현 진행 근거이지 Git 커밋·push·merge·이슈 close 요청이 아니다. 최종 증거의 작업 트리는 미커밋이며 repository의 단계 보고서/소스 커밋 요구는 **행정적으로 미이행·대기**다. 이를 완료로 간주하지 않는다. 별도 명시 요청 없는 Git/이슈 조작은 수행하지 않았다.
- 문서 lane 검증은 지정 파일의 상대 참조·파일명·5단계 보고 연결·수치·상태·whitespace 확인이다. 최종 판정은 전달된 상위 reconcile의 범위를 반영하며 formal close/merge 판정은 하지 않는다.
