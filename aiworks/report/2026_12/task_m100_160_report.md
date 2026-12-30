# #160 최종 결과보고서 — 로컬·JPA 페이지 계약 대조

**Batch Stage 1~3 완료, 최종 승인 대기.** `m100` · `local/task160`. 운영 동작은 변경하지 않고 테스트로 기존 계약을 확인했다. 일반 페이징 요청은 JPA도 `SearchParam`의 계산 offset을 우선해 로컬과 같은 행 범위를 사용하지만, 페이지 응답 번호는 로컬이 0 기반, JPA가 일반 페이징에서 1 기반이다.

## 확인한 계약

고정 ID 1~5, ID 오름차순, 페이지 크기 2. 로컬 행은 실제 인메모리 조회이며, JPA 행은 캡처한 offset/limit에 맞춰 가짜 저장소가 반환한 값이다. `응답 페이지`는 `listWithPage` 기준이다.

| 요청 | 로컬 행 / 응답 페이지 | JPA 저장소 인자 → 대역 행 / 응답 페이지 |
|---|---|---|
| `needPage=true, page=0` | `[1,2]` / 0 | offset 0, limit 2 → `[1,2]` / 1 |
| `needPage=true, page=1` | `[3,4]` / 1 | offset 2, limit 2 → `[3,4]` / 2 |
| `needPage=true, page=2` | `[5]` / 2 | offset 4, limit 2 → `[5]` / 3 |
| `needPage=true, page=2, offset=0, limit=2` | `[1,2]` / 0 | offset 0, limit 2 → `[1,2]` / 1 |
| `needPage=true, offset=3, limit=2` | `[4,5]` / 1 | offset 3, limit 2 → `[4,5]` / 2 |
| `needPage=false`, 일반 page/size 요청 | 페이지가 적용됨. `page=1`이면 `[3,4]` / 1 | `Sort` 무페이징 → `[1,2,3,4,5]` / 0, 이 테스트에서 응답 크기 10 |
| `needPage=true, isAll=true, offset=3, limit=2` | 두 진입점 모두 전체 행, `listWithPage` 응답 0 | `list`는 `Sort` 무페이징, `listWithPage`는 offset 3, limit 2 → `[4,5]` / 2 |

JPA에서 offset만 3으로 지정하고 limit을 생략한 테스트는 `page - 1` 대체 분기에 도달했다. `page=1`과 `page=2`의 실제 저장소 offset은 각각 0과 2였다. 이를 일반 `needPage=true`의 동작으로 일반화하면 안 된다. 공개 페이지 기준을 통일하려면 먼저 호출자별 0/1 기반 계약과 `needPage`·`isAll`의 의미를 확인하고 별도 변경으로 승인받아야 한다.

## 최종 검증과 한계

두 모듈 오프라인 전체 빌드·Spotless 통과, XML 92건(로컬 모듈 49, JPA 모듈 43), 실패·오류·건너뜀 0. Graphify 갱신 성공 및 HTML 미생성. 명령과 로그는 [Stage 3](../../working/2026_12/task_m100_160_stage3.md)에 기록했다.

실제 SQL 실행 결과·DB 반환순서·운영 호출자 호환성은 미검증이다. 운영 코드, 설정, 공개 API를 변경하지 않았으며 통합·push·Issue 종료는 별도 승인이 필요하다.

## Stage 2 중단 및 재개 이력

로컬 `DefaultMapDataServiceTest.java:456`의 호출 배치 문제는 별도 승인 후 해당 파일에만 포맷을 적용해 해소했다. 선택 테스트 34건 재실행과 양 모듈 Spotless가 종료 0이었으며 Stage 2를 `4aeabb91d`에 커밋했다.

- `m100` · `local/task160` · 마지막 완료 커밋 `cf7845953`. 기준선에서 data 46건·data-jpa 40건 통과.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.service.DefaultMapDataServiceTest :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest`: 종료 1. `JpaPageContractTest.java:207`의 `AbstractJPAAdapter<Long, Long, Long>`에서 `delete(ID)`와 `delete(E)`가 같은 시그니처로 상속됐다. 로그 `%LOCALAPPDATA%/Temp/opencode/task160-stage2-tests.log`.
- 최초 컴파일 실패 시에는 테스트를 완료로 보지 않고 운영 Java·설정 변경 없이 중단했다.
- 재개 승인 후 JPA 엔티티와 ID 타입을 분리했다. 위 선택 명령에 `--rerun-tasks`를 붙인 실제 실행은 종료 0, 로컬 31건·JPA 3건 통과(오류·실패·건너뜀 0). 양 모듈 `spotlessCheck` 명령은 로컬 검사에서 종료 1이며 JPA 포맷은 그 명령에서 미실행이다. 로그 `%LOCALAPPDATA%/Temp/opencode/task160-stage2-fixture-{tests-rerun,spotless}.log`. 테스트 두 파일은 미커밋 상태다.
