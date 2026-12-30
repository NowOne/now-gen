# Stage 4 완료보고서 — GitHub #204 HTTP 응답 경계 및 배포 전제

- `m2` (V1.0.0) · `local/task204` · Stage 3 기준 `a2101a171` · 사전 일괄 승인 범위 내.
- `get`·`getFirst`의 성공 `data=null`을 DTO 변환기 호출 없이 미존재로 반환한다. 쓰기 요청의 변환 경로는 보존한다. 빈 HTTP 본문, 실패 봉투, HTTP 상태 오류는 각각 기존 오류 경로를 유지한다.
- 같은 Jackson 매퍼와 격리된 Spring 대역으로 페이지 항목·메타데이터, 미존재, 쓰기 응답 변환, 빈 HTTP 본문, 실패 봉투의 오류 ID, HTTP 404 예외를 검증했다. 예상 RED(종료 1, 단건 조회 2건)는 정상 미존재가 변환기로 전달되던 동작을 확인한 것이었다.
- `docs/manual/architecture.md` REST 절에 요청·응답 계약, 원격 트리 쓰기 제한 및 실제 배포 전 서비스 신원·작업별 인가·전송 보안 검증을 명시했다. 배포·경로·보안 설정은 수정하지 않았다.

| 최종 대상 검증 | 결과 및 증거 |
|---|---|
| REST `test`, `AbstractRestClientContractTest`와 `AbstractTreeRestRepositoryTest` | 종료 0, 17건 통과. `stage4-final-rest.log` 및 JUnit XML |
| 데이터 `test`, `RestSearchContractTest`, `SearchInputTest`, `SearchParamTest` | 종료 0, 유효한 UP-TO-DATE 결과 15건. `stage4-final-data.log` 및 JUnit XML |
| 서비스 `test`, `TreeMoveCapabilityTest`, `AbstractTreeServiceTest` | 종료 0, 유효한 UP-TO-DATE 결과 8건. `stage4-final-service.log` 및 JUnit XML |
| REST `assemble`, REST·데이터·저장소·서비스 `spotlessCheck` | 종료 0. `stage4-final-assemble-spotless.log` |
| `git diff --check d12e60367` 및 범위 대조 | 종료 0 |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 종료 0, `graph.json`과 `GRAPH_REPORT.md`만 갱신 대상으로 확인, `graph.html` 없음. 일부 SQL·Gradle AST 분석 경고. 생성물은 커밋 제외. |

Gradle 명령은 `.\gradlew.bat --offline --console=plain`에 대상 모듈 경로와 명시한 테스트 클래스 필터를 사용했다. 최종 선택 테스트 40건에서 실패·오류·건너뜀은 모두 0이었다. 실제 배포 인증·인가·TLS, 외부 라이브러리 소비자 및 운영 DB는 미검증이다.
