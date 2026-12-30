# Stage 1 완료보고서 — GitHub #204 REST `callByType` 계약

- `m2` (V1.0.0) · `local/task204` · 기준 `d12e60367` · Batch [수행계획서 v2](../../plans/2026_12/task_m2_204_v2.md), [구현계획서 v3](../../plans/2026_12/task_m2_204_impl_v3.md).
- `CmmDTO.Request<DataParam>`으로 보내고, 누락 입력은 저장소 호출 없이 기존 오류 봉투로 반환한다. `DataParam` 생성자의 JSON 속성명과 REST 클라이언트 내부 응답 매핑을 명시해 기존 응답 JSON·`GeneralDTO` 공개 반환 타입·전역 매퍼를 유지했다.
- 격리 계약 테스트는 동일 매퍼로 송신 JSON의 `data.dataMap`, 역직렬화한 `DataParam`, 저장소 수신 타입과 합성 값, 최종 클라이언트 응답을 구분해 확인한다. 별도 서버·외부 HTTP·DB를 사용하지 않았다.
- TDD와 Java 코딩 규칙을 적용했다. 최초 검증 중 응답 생성 및 요청 값 유실을 확인해 범위와 계획을 재승인받았다. 포맷 실패 이후 승인된 Java 파일 4개만 정리했다. 중단 이력과 실패 증거는 [결과보고서](../../report/2026_12/task_m2_204_report.md)에 남겼다.

| 최종 검증 명령 (`.\gradlew.bat --offline --console=plain` 기준) | 결과 및 증거 |
|---|---|
| `:now-cm:now-cm-restclient-service:spotlessCheck :now-cm:now-cm-data:spotlessCheck` | 0, 두 모듈 통과. `stage1-format-spotless.log` |
| `:now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractRestClientContractTest --tests com.nowone.cm.restclient.AbstractTreeRestRepositoryTest` | 0, 계약 3건·트리 회귀 2건, 실패·오류·건너뜀 0. `stage1-format-rest.log` 및 JUnit XML |
| `:now-cm:now-cm-data:test --tests com.nowone.cm.data.search.SearchInputTest --tests com.nowone.cm.data.search.SearchParamTest` | 0, 기존 검색 12건 통과, 실패·오류·건너뜀 0. `stage1-format-data.log` 및 JUnit XML. 포맷 후 컴파일 결과가 동일해 테스트 결과는 UP-TO-DATE였다. |
| `git diff --check` 및 허용 파일 대조 | 0, v2 §5에 한정 |

기준선은 REST 트리 2건, 데이터 검색 12건, 서비스 7건(실패 0)이다. 남은 위험은 실제 배포 환경의 매퍼·보안·외부 소비자 배선이며 이번 단계에서는 검증하지 않았다. Graphify는 승인된 단계 종료 후 최종 검증에서 갱신한다.

Stage 1은 통과한 검증과 로컬 커밋을 전제로 사전 승인 범위에서 완료 처리하고, Stage 2 검색 전송 변환으로 진입한다.
