# Stage 2 완료보고서 — GitHub #204 원격 검색 계약

- `m2` (V1.0.0) · `local/task204` · Stage 1 기준 `1317971c8` · Batch 승인 범위 내.
- `SearchParam.toRestSearchInput()`으로 `getFirst`, `list`, `listWithPage`, `count` 요청 변환을 통일했다. 기존 옵션 키·값, 조건과 다중 정렬 순서, 논리 플래그, 원래 페이징 값이 서버 저장소까지 전달된다. 내부 전용 `origin=true`는 원격 요청 전에 거부한다.
- `SearchInput.Column`은 명시적 생성자 바인딩으로 문자열·수치·리스트를 받는다. 기존 기본 생성자와 문자열 setter는 유지하며 전역 매퍼는 변경하지 않았다.
- TDD 및 Java 코딩 규칙을 적용했다. REST RED는 기존 네 경로의 `data.params`에 검색 옵션 배열이 없음을 확인했다(종료 1, 예상 실패 4건, `stage2-red-rest.log` 및 JUnit XML). 파싱부터 저장소 위임까지 동일 Jackson 매퍼와 격리 대역으로 확인했다.

| 최종 검증 (`.\gradlew.bat --offline --console=plain` 기준) | 결과 및 증거 |
|---|---|
| `:now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractRestClientContractTest` | 종료 0, 7건 통과. `stage2-green-rest.log` 및 JUnit XML |
| `:now-cm:now-cm-data:test --tests com.nowone.cm.data.search.RestSearchContractTest --tests com.nowone.cm.data.search.SearchInputTest --tests com.nowone.cm.data.search.SearchParamTest` | 종료 0, 15건 통과(신규 3, 기존 12). `stage2-green-data.log` 및 JUnit XML |
| `:now-cm:now-cm-restclient-service:spotlessCheck :now-cm:now-cm-data:spotlessCheck` | 종료 0, `stage2-spotless.log` |
| `git diff --check` 및 허용 파일 대조 | 종료 0, Stage 2 소스·테스트 6개 경로와 문서만 |

검증한 22건에 실패·오류·건너뜀은 없었다. 별도 서버·외부 HTTP·공유 DB를 사용하지 않았다. 기존 원격 API의 구체 배포·인가와 전체 모듈 회귀는 최종 범위와 분리하며, Graphify 갱신은 최종 단계에서 수행한다.
