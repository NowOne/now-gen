# [#242](https://github.com/NowOne/now-msa/issues/242) HR-03 소속 검색·현재 인원·회사별 캐시 최종 보고서

그룹 유형별 소속과 사용자별 GraphQL 목록의 필터를 바로잡았다. 현재 인원은 유효한 사용자만 중복 없이 세고, 회사별 그룹 목록은 변경을 커밋한 뒤 갱신한다. **대상 115건이 모두 통과했다. 회귀 232건 중 기존 실패 25건과 건너뜀 1건이 남았다.** 신규 실패와 누락은 없다. 작업지시자가 1~4단계와 그룹 유형·이름 검색 보완 결과를 최종 승인했다.

2026-12-14 · NowOne · V1.0.0 · Full / HIGH · `local/task242` · 기준 `local/devel`의 `ccfbd9686`

## 실행과 승인

작업지시자가 [수행계획 v1과 업무 기준](../../plans/2026_12/task_m100_242.md), [구현계획 v1 및 착수](../../plans/2026_12/task_m100_242_impl.md)를 직접 승인했다. 1~4단계 완료 판정은 모두 수행계획 §5의 사전 일괄 승인을 적용했다. 2026-12-14 15:12:19 KST에 작업지시자의 대화 “승인”을 확인했다. 최종 승인 대상은 `3bd605751`까지의 구현과 검증 결과다. 로컬 통합, 원격 반영과 이슈 종료는 별도 승인 대상이다.

- 보완 보고 시점 15:10:46 KST에 승인 대기를 제외한 적극 실행 시간은 27분 56초다. 상한은 120분이다. 구현·보완 5건과 최종 승인 기록 1건을 합쳐 6/6커밋, 로컬 상태 포함 29/35파일이다. 운영 접근·생성·의존성 변경은 없었다. 최종 승인 기록은 문서만 갱신해 기존 테스트와 Graphify 결과를 유지했다.
- Hyper-Waterfall과 Skill Router로 단계와 승인 범위를 관리했다. 도메인 모델링으로 조회 목적을 정리하고 TDD와 프로젝트 Java 규칙으로 구현했다. 코드 리뷰는 기준과 명세로 나눠 진행했다.

| 단계 | 변경과 확인 결과 | 누적 대상 | 별도 회귀 통과/전체 |
| --- | --- | ---: | ---: |
| [1. 연관 경로](../../working/2026_12/task_m100_242_stage1.md) · `cb7c2dfee` | H2에서 사용자와 DEPT·VG를 구별한다. 잘못된 속성 경로 오류를 재현하고 `hrGroup.groupType`으로 수정했다. | 78 | 177/217 |
| [2. GraphQL](../../working/2026_12/task_m100_242_stage2.md) · `3d10cbeab` | 메타와 소속별로 부모와 상태가 같은 요청만 묶는다. 별칭 정순·역순, 인수 생략과 null, 중복·다중 부모, 요청 분리를 확인했다. | 85 | 180/220 |
| [3. 인원과 이력](../../working/2026_12/task_m100_242_stage3.md) · `c6e0ae7b5` | 고정 시각 집계에서 A 4명·비활성 B 1명이 A 1명으로 바뀌었다. 이력과 AM 캐시 삭제 후보는 보존했다. | 89 | 184/224 |
| [4. 회사별 캐시](../../working/2026_12/task_m100_242_stage4.md) · `3ec75440f` | 회사 미확정 시 우회, TTL 경계, 그룹·메타 변경과 롤백을 확인했다. 등록 커밋 후 A만 새 값을 읽고 B는 이전 캐시를 사용했다. | 113 | 204/230 |
| [1단계 보완](../../feedback/2026-12-14-hr-group-user-join.md) · 직접 승인 | 서비스에서 `groupType`을 전달하고 JPA 어댑터에서 `groupType`과 `groupName`을 그룹에 연결한다. 두 키의 검색·정렬과 기존 사용자명 조합을 H2에서 확인했다. | 115 | 206/232 |

## 업무 영향과 검증

[소속 기준](../../../docs/reference/now-hr/membership.md)에 조회별 범위를 정리했다. 활성 그룹·소속 중 대표 또는 시작 포함·종료 제외인 일반 소속만 현재 인원에 포함한다. 종료 null·0은 기존 종료 상한을 적용한다. [집계 JPQL](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)은 그룹별 사용자 OID를 중복 제거한다. 네이티브 SQL과 스키마 변경은 없다.

| 회귀 범위 | 착수 통과/실패/건너뜀 | 최종 통과/실패/건너뜀 |
| --- | ---: | ---: |
| HR 서비스 | 145/34/0 | 164/25/0 |
| HR 연동 | 6/5/0 | 14/0/0 |
| HR GraphQL 컨트롤러 | 4/0/0 | 7/0/0 |
| AM 관련 3개 클래스 | 21/0/1 | 21/0/1 |

- [4단계 대상 명령](../../working/2026_12/task_m100_242_stage4.md#검증과-승인)과 6개 모듈의 `spotlessCheck`, `git diff --check`, `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`는 종료 0이다. JPA 자체 테스트는 NO-SOURCE이며 영속성은 서비스 모듈의 H2 테스트로 확인했다.
- 아래 회귀 명령은 종료 1이다. [기존 실패·건너뜀 목록](../../working/2026_12/task_m100_242_stage1.md#착수-기준선)의 JUnit 식별자, 예외 유형, 메시지 첫 줄을 대조했다. 기존 실패 중 14건이 통과했다. 그룹 리스너 4건, 그룹 메타 서비스 1건, 사용자 메타 9건, 사용자 8건, 사용자 상태 3건이 남았다. AM의 `edit_shouldNormalizeTimeFields`는 기존 건너뜀이다.

```sh
./gradlew --offline --console=plain --continue :now-hr:now-hr-service-default:test --rerun :now-hr:now-hr-persistence-jpa:test :now-hr:now-hr-graphql-service-default-controller:test --rerun :now-hr:now-hr-inter-default:test --rerun :now-am:now-am-service-default:test --rerun --tests '*DefaultAmRoleSubjectServiceTest' --tests '*AmRoleSubjectEventListenerTest' --tests '*AmRolePermEventListenerTest'
```

## 검증 한계와 복구

- [AM 권한 계산 SQL](../../../now-mvc-server/now-admin-mvc-server/src/main/resources/dbquery/db.query.common.xml) 일부에는 소속 기간 조건이 없다. 현재 인원 집계를 바꿔도 권한 부여 정책은 그대로다. 권한 캐시 삭제 대상에는 종료·예약 소속과 비활성 그룹도 포함된다.
- Spring 트랜잭션 테스트는 비동기 실행기 없이 커밋 시점을 확인했다. 운영에서는 비동기 처리 전까지, 회사 정보가 없으면 만료 전까지 이전 목록이 남을 수 있다. 운영 DB와 외부 캐시, 실제 다중 DB 실행은 검증 범위 밖이다.
- [#239](https://github.com/NowOne/now-msa/issues/239)의 직속 그룹 필터, 페이지와 상세 작업명 및 SDL을 대조했다. 화면과 브라우저 E2E는 해당 이슈 범위다.
- 복구가 필요하면 별도 승인 후 검색 키 보완 커밋을 먼저 되돌리고 작업 브랜치의 4단계부터 1단계까지 역순으로 되돌리고 같은 대상·회귀 명령으로 비교한다. DDL과 데이터 복구는 필요하지 않다.

## Standards

1. 명시 규칙 위반 1건을 수정했다. [캐시 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupCacheInvalidationTest.java)의 지역변수 세 곳에 타입을 명시했다.
2. [기존 리스너 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/event/HrGroupEventListenerTest.java)에는 전역 키와 동기 경로 갱신을 함께 요구하는 3건과 대입되지 않는 재계산 대상 필드를 확인하는 1건이 있다. 기존 실패로 남겼다.
3. 수정·삭제의 중복 처리는 리스너별 공통 메서드로 모았다.
4. 상태·경로별 위임 메서드는 기존 이벤트별 호출 지점과 테스트를 보존하기 위해 유지했다.

## Spec

1. 회사 없는 이벤트에서 전역 키 삭제를 기대하는 기존 복합 테스트 3건은 회사별 키 정책과 충돌한다. 기존 경로 단언과 실패 원인 보존 조건에 따라 그대로 두었다. 등록과 유형 변경은 별도 테스트에서 발행 회사의 정확한 키와 추가 삭제가 없음을 확인했다.
2. 처음에는 이벤트와 재조회를 따로 검증했다. 같은 캐시에 두 회사의 값을 넣고 실제 등록 이벤트가 커밋된 뒤 A만 새로 읽히는 검증을 추가했다. 실제 연동 서비스의 조회는 별도 모듈에서 검증했다.

기준 검토 4건 중 명시 규칙 위반 1건을 수정했다. 명세 검토 2건 중 기존 전역 키와 경로 검증이 결합된 테스트의 충돌이 남아 있다.
