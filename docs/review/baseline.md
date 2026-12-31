---
type: Reference
title: "실행 가능한 회귀 기준표"
description: "업무별 대표 입력과 고정 기대 결과를 실행 가능한 JUnit 회귀 사례에 연결한다."
tags: [회귀, 테스트, 기준]
---
# 실행 가능한 회귀 기준표

[시작](../guide/README.md) · [검증 방법](checks.md)

한 행은 반드시 실행해야 하는 대표 사례다. 각 행의 마지막 두 칸은 실제 JUnit 클래스와 메서드다. `python -B docs/tools/prove.py --run`은 클래스 전체를 실행하고 각 대표 메서드가 결과 XML에 있는지도 확인한다. 데이터의 의미는 아래 표와 테스트 단언을 함께 검토한다.

| ID | 사전 상태와 입력 | 고정 결과 | 테스트 파일명에서 .java 제외 | 메서드 |
|---|---|---|---|---|
| AM1 | 활성 리소스 권한 2·3, 사용자 권한 1·2 | 공통 perm-2로 허용 | DefaultAmAccessCheckerTest | check_shouldAllow_whenPermissionListsIntersect |
| AM2 | 사용자 권한 1, 리소스 권한 2 | 접근 거절 | DefaultAmAccessCheckerTest | check_shouldDeny_whenPermissionListsDoNotIntersect |
| CMS1 | 신규 콘텐츠와 revision-1 | 버전 1, 작업 포인터 연결 | DefaultCmsContentServiceTest | 최초_저장은_버전1_리비전을_만들고_작업중_포인터를_연결한다 |
| CMS2 | 리비전 삽입 후 저장 실패 | 삽입도 함께 롤백 | CmsContentTransactionIntegrationTest | 저장_도중_실패하면_리비전_insert까지_롤백된다 |
| CORP1 | company-1만 캐시, company-2 미등록 | 1은 캐시 객체, 2는 null | DefaultCorpModelInterServiceTest | missingCompanyDoesNotReuseCachedCompany |
| CT1 | 등록 시 비밀값 생략 또는 명시 | 생략 시 테스트 생성값, 명시 시 입력 유지 | DefaultCtClientServiceTest | issuesMissingClientSecretOnlyOnRegistration |
| FLM1 | folder1, item1, 파싱 false | 세 인자를 그대로 전달하고 file1 반환 | DefaultFlmFileInterServiceTest | savesFileWithFolderAndOriginalItem |
| HR1 | 일반 소속 A 종료와 B 시작이 200 | 199에 A만, 200에 B만, 이력 3건 | HrGroupUserQueryIntegrationTest | appliesHalfOpenPeriodsAndKeepsDisabledHistory |
| HR2 | 동일 사용자·그룹에 유효 기간 중복 | periodOverlap, 저장 호출 없음 | HrGroupUserPeriodOverlapTest | add_shouldIdentifyUserAndGroupWhenRejectingOverlap |
| HR3 | 유형별 모든 상태 조합으로 일반 수정 | 같은 상태 또는 허용 전환만 통과 | HrUserTransitionPolicyTest | verifiesEveryEditPair |
| LOGIN1 | connection 만료를 owner에게 두 번 요청 | 계정 잠금 2회, 접속 수 감소 1회 | LoginSessionExpirationTest | reducesOwnerCountOnceWhenExpirationIsRepeated |
| SHARE1 | DB 캐시의 키로 삭제 | 일치한 행만 삭제 | ShareCacheKeyContractTest | removeByKeyDeletesOnlyMatchingRow |
| CM1 | 요청 범위 진입 전·매핑한 요청·종료 후 | default_schema → mapped_schema → default_schema | SchemaCurrentTenantIdentifierResolverTest | resolvesMappedAndUnmappedIdentifiersOnlyInsideRequestScope |
| INTER1 | 권한 처리 중 예외 | 성공 이력 기록 없음 | DefaultLoginHistoryTest | skipsHistoryWhenPermissionsFail |

위 표는 대표 회귀 묶음이다. 업무 요구별 신규 기대값은 요청에서 도출해 별도 ID로 추가한다. 저장소에서 찾은 테스트를 그대로 복제해 새로운 요구가 검증됐다고 판단하지 않는다. 단일 메서드가 여러 조건을 검증할 수 있다.
