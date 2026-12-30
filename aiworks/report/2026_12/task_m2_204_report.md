# 최종 결과보고서 — GitHub #204: REST 저장소 요청 계약 및 원격 변경 안전성 보완

**결과:** 승인된 Batch Stage 1~4를 구현·검증했다. 최종 선택 테스트 40건, 패키징, 네 모듈 포맷 검사, Graphify AST 갱신이 통과했다. **최종 승인 대기**이며, 원본 브랜치 통합·push·이슈 종료를 수행하지 않았다.

## 최종 변경

| 단계 | 결과 |
|---|---|
| [1. `callByType` 양방향 계약](../../working/2026_12/task_m2_204_stage1.md) | 기존 래퍼와 JSON을 유지하며 `type`·`dataMap`이 저장소에 전달되고 `GeneralDTO` 결과를 읽는다. 누락 입력은 무위임 오류로 처리한다. `1317971c8` |
| [2. 원격 검색](../../working/2026_12/task_m2_204_stage2.md) | 네 조회 경로에서 옵션·조건·페이징을 보존하고 지원하지 않는 `origin=true`를 명시적으로 거부한다. `4e9a91ae3` |
| [3. 원격 트리](../../working/2026_12/task_m2_204_stage3.md) | 루트·비루트의 공통 복합 변경은 첫 HTTP 요청 전에 차단하고, 로컬 루트 변경과 #203의 상태 변경을 유지한다. `a2101a171` |
| [4. 응답·배포 전제](../../working/2026_12/task_m2_204_stage4.md) | 단건 조회 미존재와 기술·업무 오류를 구분하고 쓰기 응답 변환을 유지한다. 실제 노출 전 인가 조건을 문서화했다. `ac4ba7b41` |

## 최종 검증과 한계

- `stage4-final-rest.log`/JUnit XML: 17건, 종료 0. `stage4-final-data.log`: 15건, 종료 0. `stage4-final-service.log`: 8건, 종료 0. 합계 40건, 실패·오류·건너뜀 0. 데이터·서비스는 변경되지 않은 입력의 최신 Gradle 결과를 재사용했다.
- `stage4-final-assemble-spotless.log`: REST `assemble`과 REST·데이터·저장소·서비스 `spotlessCheck` 종료 0. `git diff --check d12e60367` 종료 0. 승인 범위와 변경 파일을 대조했다.
- `stage4-final-graphify.log`: `GRAPHIFY_VIZ_NODE_LIMIT=0`에서 `graphify update .` 종료 0. Java 등 코드 AST를 갱신했고 HTML은 생성하지 않았다. SQL 파서 부재 및 일부 Gradle 파일의 부분 추출 경고가 있어 전체 그래프 완전성을 의미하지 않는다.
- 기준선 21건 대비 같은 대상의 회귀 실패는 없었다. 실제 운영 인증·인가·TLS, 외부 소비자의 확장 훅 사용, 외부 HTTP 및 공유·운영 DB는 검증하지 않았다. RC-10은 배포 전제를 기록한 것이지 실제 운영 통과를 의미하지 않는다. RC-04~07·09의 일반 개선은 이번 범위 밖이다.
- 승인된 Stage 1~4에 사전 일괄 승인을 적용한다. Stage 1 계획 변경과 포맷 재개는 직접 승인받았다. 최종 결과, 원본 통합, push, 이슈 종료는 각각 별도 승인 대상이다.

## 이력 — Stage 1 중단 당시 기준과 승인

- [GitHub #204](https://github.com/NowOne/now-msa/issues/204), `m2` (V1.0.0), `local/task204`, 기준 `d12e603678d10470818a8e49a21a48ace1f2a1a3`.
- 수행계획서 v1의 Stage 1~4는 사전 일괄 승인, 구현계획서 v1·기준점 갱신·소스 수정·단계별 로컬 커밋은 별도 명시 승인됐다. 최초 중단 당시 자동 완료 승인된 Stage는 없었다.
- 최초 중단 당시 미완료 Stage 1은 커밋하지 않았고 Stage 2~4로 진입하지 않았다. 이후 승인과 단계별 완료 내역은 위 최종 변경 표를 따른다.

## 검증 증거

- 대상 태스크 dry-run과 REST 트리·데이터 검색·서비스의 오프라인 선택 테스트 모두 종료 0. 기준선 21건 통과, 실패·오류·건너뜀 0.
- Stage 1 실행 명령: `.\gradlew.bat --offline --console=plain :now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractRestClientContractTest`.
- RED는 종료 1로 예상 실패 3건을 확인했다(`stage1-red.log`). 수정 이후 GREEN도 종료 1이었다(`stage1-green.log` 및 `stage1-green-TEST-com.nowone.cm.restclient.AbstractRestClientContractTest.xml`). 누락 입력 2건은 통과했고 정상 왕복 1건이 실패했다. 오류는 `InvalidDefinitionException: Cannot construct instance of com.nowone.cm.dto.GeneralDTO (no Creators...)`(`AbstractRestClientContractTest.java:78`)이다.
- 정상 테스트는 요청 봉투 검사, `DataParam` 바인딩, 컨트롤러 호출 및 서버 결과 직렬화 뒤 클라이언트 응답 읽기에서 중단됐다. 최종 저장소 인자·반환 단언은 통과로 기록하지 않는다. 유효한 회귀 증거가 되도록 테스트를 약화시키지 않는다.
- 단계 포맷 검사·Graphify·추가 테스트는 실패로 중단해 미실행이다. 외부 서비스·공유 DB·소스 생성은 사용하지 않았다.

### v2 재개 검증

- 승인한 v2대로 `AbstractRestClient.java`에서만 비공개 응답 전송 타입을 도입했다. 기존 요청 테스트, 서버, 테스트 의존성은 변경하지 않았다.
- 같은 오프라인 REST 계약 테스트 명령: 종료 1, 3건 중 2건 통과·1건 실패. `stage1-v2-focused.log` 및 `stage1-v2-TEST-com.nowone.cm.restclient.AbstractRestClientContractTest.xml`을 교차 확인했다.
- `AbstractRestClientContractTest.java:86`에서 저장소가 받은 `DataParam`의 타입은 일치했으나, 합성 요청 값 맵이 `{}`였다. 기존 응답 예외가 재현되지 않았지만 최종 클라이언트 응답 값 단언에는 도달하지 못했다. 포맷·Graphify·단계 커밋은 수행하지 않았다.

### v3 재개 검증

- `DataParam` 생성자의 기존 JSON 속성을 명시했다. REST 계약 테스트의 송신 요청·수신 데이터·저장소 인자·최종 응답 검증을 통과했다. 계약 3건·트리 회귀 2건 및 데이터 검색 회귀 12건(총 17건, 실패·오류·건너뜀 0), 각 명령 종료 0. 로그 `stage1-v3-rest-focused.log`, `stage1-v3-data.log`, 대상 `stage1-v3-TEST-*.xml`을 확인했다.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-restclient-service:spotlessCheck :now-cm:now-cm-data:spotlessCheck`: 종료 1, REST `spotlessJavaCheck`에서 정지. 로그 `stage1-v3-spotless.log`, 데이터 모듈 포맷 검사 미도달.
- Spotless가 생성한 `build/spotless-clean/spotlessJava` 결과와 현재 파일을 읽기 전용으로 비교했다. `AbstractRestClient.java`와 `AbstractRepositoryRestController.java`는 줄바꿈을 정규화하면 내용이 같았다. `AbstractRestClientContractTest.java`에는 줄바꿈 외 Palantir의 줄 배치 변경도 있었다. `DataParam.java`도 Worktree에서 혼합 줄바꿈을 확인했으나 데이터 포맷 검사는 실행되지 않았다.

## 중단 당시 남긴 변경과 재개 조건

중단 당시 미커밋 Stage 1 변경은 REST 테스트 의존성, `AbstractRestClient`의 요청·응답 매핑, `AbstractRepositoryRestController`의 누락 입력 검증, `AbstractRestClientContractTest`, 그리고 v3 승인에 따른 `DataParam`의 생성자 바인딩으로 한정됐다. `GeneralDTO.java` 등 범위 밖 소스는 수정하지 않았다.

당시 재개 조건은 네 Java 파일에 한한 포맷 정리와 검증 승인이다. 사용자 승인으로 포맷만 정리하고 다시 검증했으며, 최신 결과는 Stage 1 완료보고서에 기록했다. 전체 `spotlessApply`는 사용하지 않았다.
