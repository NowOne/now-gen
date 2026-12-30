# Stage 3 완료보고서 — GitHub #204 원격 트리 변경 차단

- `m2` (V1.0.0) · `local/task204` · Stage 2 기준 `4e9a91ae3` · Batch 승인 범위 내.
- `CmTreeRepository.validateRootMoveSupported()`의 기본 구현은 로컬 동작을 유지한다. `AbstractTreeService`는 부모 정규화 직후 루트 경로에서 이 검증을 호출하고, REST 구현은 첫 조회·쓰기·HTTP 호출 전에 예외로 중단한다.
- 비루트는 기존 `lockByOid`의 미지원 경계를 유지한다. #203의 `processChangeUseYn`은 변경하지 않았다. 원격 분산 트랜잭션을 추가한 것이 아니다.
- TDD 적용: 기존 구현에서 루트 `null`·빈 문자열 경로가 HTTP 진입까지 진행해 실패하는 것을 확인했다(RED 종료 1, 예상 실패 2건). 이후 모의 호출로 루트·비루트 미변경과 정상 로컬 루트 경로를 검증했다.

| 최종 검증 (`.\gradlew.bat --offline --console=plain` 기준) | 결과 및 증거 |
|---|---|
| `:now-cm:now-cm-restclient-service:test --tests com.nowone.cm.restclient.AbstractTreeRestRepositoryTest` | 종료 0, 4건 통과. `stage3-green-rest.log` 및 JUnit XML |
| `:now-cm:now-cm-service:test --tests com.nowone.cm.service.abst.TreeMoveCapabilityTest --tests com.nowone.cm.service.abst.AbstractTreeServiceTest` | 종료 0, 로컬 1건과 #203 회귀 7건 통과. `stage3-green-service.log` 및 JUnit XML |
| `:now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-service:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck` | 종료 0, `stage3-spotless.log` |
| `git diff --check` 및 허용 파일 대조 | 종료 0, 소스·테스트 5개 경로와 문서만 |

총 12건 통과, 실패·오류·건너뜀 0. 검증은 대역을 이용했으며 공유 DB, 실제 HTTP 및 운영에서의 경합은 실행하지 않았다. Graphify는 최종 검증에서 갱신한다.
