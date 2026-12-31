---
type: Report
title: "운영 Java 1차 분석과 리팩토링"
description: "운영 Java의 1차 분석 범위와 중복 처리 개선, 호환성 및 검증 결과를 기록한다."
tags: [Java, 검토, 리팩토링]
---
# 운영 Java 1차 분석과 리팩토링

이 문서의 수치는 1차 변경 시점 기준이다. [2차 구현 검토와 최신 측정](review.md)에서 나머지 파일과 중복 판정을 확인한다.

[시작](../guide/README.md) · [모듈별 분기·중복](java-modules.md) · [개발자 차트](../manual/now-gen.html) · [검증 명령](checks.md)

## 범위와 판단 기준

`now_gen` 작업 시작 시점의 운영 Java 1,335개를 [JDK 25 파서](../../tools/verification/quality/JavaIndex.java)로 읽고, 모듈별로 반복 본문과 분기, 공개 호출 계약을 비교했다. 구현 변경은 중복 처리·비용이 큰 경로를 직접 검토하고 테스트로 동작을 고정할 수 있는 곳에 집중했다. 정적 전수 검사만으로 모든 업무 규칙이나 운영 트래픽에서의 정확성을 보장하지 않는다.

| 그룹 | 운영 파일 전 → 후 | 수정한 기존 파일 | 공통으로 옮긴 책임과 남겨 둔 차이 |
|---|---:|---:|---|
| 공통 | 391 → 391 | 28 | 조회·감사 필드·숫자 비교·배치·검증 오류·SNS 요청·A2UI 이력. 제공자별 파라미터는 분리 |
| 권한 | 127 → 127 | 21 | 엔티티 조회와 이벤트 분기. 경로·사용 여부 변경에 따른 메뉴 동작 보존 |
| 콘텐츠 | 184 → 185 | 37 | 트리 경로, 입력 보정, 이벤트 라우팅. 게시판과 분류의 깊이 제한, 제약 오류 변환은 독립 |
| 회사 | 39 → 39 | 3 | 저장 대상 조회. 각 회사·스키마의 부분 변경은 해당 어댑터가 처리 |
| 클라이언트 | 44 → 44 | 9 | JPA 수정, 감사 필드, 이력 전달. 비밀값 변경 정책은 서비스가 결정 |
| 파일 | 64 → 64 | 8 | JPA 수정과 변경 사용자 설정. 파일별 ID 매핑 유지 |
| 인사 | 78 → 79 | 8 | 메타 이력 변환과 갱신. 사용자 저장의 명시적 flush와 삭제 전 상태 유지 |
| 로그인 | 69 → 69 | 6 | 엔티티 조회와 감사 사용자 처리. 로그인 상태 전이는 그대로 유지 |
| 공유 | 119 → 120 | 12 | 캐시 만료·용량 정리와 조회. 일회성 소비의 비관적 잠금과 그룹 삭제 트랜잭션은 별도 처리 |
| 연동 | 102 → 104 | 8 | 회사·로그인 설정 변환과 두 웹 진입점의 비밀번호 버퍼 정리 |
| 생성기·품질 | 75 → 75 | 8 | GraphQL 렌더링과 키 구성. 일반·트리·복합 키의 출력 형식은 그대로 유지 |
| 관리자 서버 | 43 → 44 | 2 | 요청 크기·JSON 형식 검사를 분리. 권한과 게시 정책은 호출자가 확인 |

변경한 기존 파일은 150개, 새 운영 파일은 6개다. 나머지 1,185개는 유지했다. 135개 모듈 중 125개에 운영 Java가 있다. 빈 모듈도 등록과 의존 관계 점검에서 제외하지 않았다. 운영 코드의 물리적 줄 수는 142,200 → 136,921이다. 실행되지 않는 예제 주석 제거도 이 수치에 포함한다. 동일 본문 후보는 168 → 128개, 메서드·생성자 선언은 8,204 → 8,150개다.

## 변경 요청별 시작 위치

| 변경 | 읽을 코드 | 확인할 결과 |
|---|---|---|
| 기존 행 수정 | [AbstractJPAAdapter](../../adapters/persistence/jpa/src/main/java/com/nowone/cm/data/jpa/persistence/abst/AbstractJPAAdapter.java) `editExisting` | 46개 어댑터에서 한 번 조회, 누락 시 `DATA_NOT_FOUND`. 갱신 실패 후 DTO 변환 금지 |
| GraphQL 입력 | [AbstractBaseMutationGqlController](../../platform/graphql/controller/src/main/java/com/nowone/cm/graphql/controller/AbstractBaseMutationGqlController.java) `applyAuditUser` | 18개 컨트롤러가 이미 지정된 작성자·수정자를 유지. 익명 요청의 ID를 추측하지 않음 |
| 자식 배치 조회 | [GqlBatchLoadHelper](../../platform/graphql/controller/src/main/java/com/nowone/cm/graphql/controller/GqlBatchLoadHelper.java) | 구독별 부모 키를 한 번만 추출. 500개 단위 분할과 동시 조회 2개 한도 유지 |
| 검색·검증 | [SearchUtil](../../platform/data/model/src/main/java/com/nowone/cm/data/search/SearchUtil.java) · [AbstractValidator](../../platform/core/validation/src/main/java/com/nowone/cm/validate/abst/AbstractValidator.java) | 소수 비교 시 정수 변환 예외를 불필요하게 발생시키지 않음. 오류 ID와 인자 순서 유지 |
| 트리·이력 | [CmsTreePath](../../components/content/api/src/main/java/com/nowone/cms/cmm/util/CmsTreePath.java) · [HrMetaHistory](../../components/organization/application/src/main/java/com/nowone/hr/service/event/HrMetaHistory.java) | 게시판 깊이 8, 분류 16. 삭제 전 상태·이력 순번·커밋 후 비동기 처리 유지 |
| DB·영속 캐시 | [ShareCacheRows](../../components/reference/persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareCacheRows.java) | 후보 조회와 삭제에 같은 시각 적용. 중간에 갱신된 키와 만료 없는 키를 보존 |
| 설정·인증 | [ConfigValues](../../platform/security/login-support/src/main/java/com/nowone/common/inter/ConfigValues.java) · [PasswordChange](../../adapters/integration/web-common/src/main/java/com/nowone/web/http/action/PasswordChange.java) | 기본값과 숫자·JSON 변환, 성공·실패 양쪽에서 평문 버퍼 정리 |
| A2UI | [A2uiPageRequestReader](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageRequestReader.java) · [FileA2uiPageRepository](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/FileA2uiPageRepository.java) | 요청 65,536바이트 한도, 중복 JSON 키와 뒤따르는 토큰 거부. 버전 목록은 현재본과 이전 번호만 사용 |

새 모듈은 JPA와 GraphQL 입력, 이벤트 템플릿에도 같은 패턴이 적용된다. [생성 템플릿](../../tools/ai/src/main/resources/template/jpa_adapter_repository.txt)을 수정할 때는 [생성기 검사](../../tools/ai/src/test/java/com/nowone/cm/gen/DbmlGenerationTest.java)와 미리보기로 일반·트리, 단일·복합 키를 구분한다.

## 호환성 및 남은 위험

기존 클래스 파일과 변경 후 클래스 파일을 비교했다. 공개 타입 2,445개의 공개·보호 메서드와 필드 21,643개에 대해 이름·JVM 서술자·접근 범위·static 여부와 상속 경로를 검사했다. 사라진 항목은 없었고 106개는 상속으로 해석된다. 선언 클래스만 검사하는 `getDeclaredMethods()`, 사용자 정의 애노테이션 검색과 외부 구현은 별도 확인이 필요하다. 기존 인터페이스로 컴파일한 설정 소비자의 호출과 상속은 검증했다.

분기 수가 높은 `SearchUtil.isWhere`는 연산별 null·자료형 정책, `A2uiIndependentPage.validate`는 카탈로그·위젯 규칙, `HrUserJPAdapterRepository.updateToEntity`는 필드별 부분 갱신 조건을 가진다. 이 분기들을 일괄 제거하면 도메인 차이가 사라질 수 있다. 변경 시 해당 분기의 입력·허용 결과·거부 결과부터 테스트한다.

## 검증과 성능

- JDK 25로 Gradle 전체 빌드와 기본 테스트를 다시 실행했다. 테스트가 있는 64개 모듈, JUnit XML 365개에서 2,919건 통과, 오류·실패 0건이다. 테넌트 모드에서 제외된 브라우저 메서드 한 건은 별도 성능 모드에서 확인했다. 중복 없이 2,920건이며 직전보다 32건 늘었다.
- [아키텍처 검사와 외부 소비 방법](../design/architecture.md)에 따라 모든 도메인과 132개 라이브러리의 API·실행 클래스패스 264개, 필수·금지 규칙 7개를 검증했다. 관리자 브라우저 화면 56개와 서버 재시작·파일 업로드·회사 전환도 통과했다. 전체·최소·외부 조립 JAR를 각각 H2로 기동해 HR 조회, 인증, 접근 거부 10종, 로그아웃과 퇴직 후 차단을 검증했다. 컨텍스트 경로를 바꾼 실행 JAR에서 기존 루트 favicon 요청 404가 남는다.
- 생성기 5종의 일반·트리, 접두어 유무, 키 1·2·10개 조합 60개에서 렌더러의 출력 경로와 동적 생성일을 제외한 내용이 같았다. 이 비교는 같은 템플릿으로 렌더러만 교체한 경우다. 공통 패턴을 반영한 템플릿의 변경은 별도다. 프로젝트 15개 파일과 소스 20개 파일의 미리보기에 충돌이 없었다. DBML의 기본값과 인덱스는 기존처럼 별도 확인 대상이다.

### 실행 시간

동일 장비와 Chrome, H2 사용자 20명, 동시 요청 1개로 준비 5회 후 각 100회 측정했다. 단위는 밀리초다. 전후 각 한 차례의 표본이며 운영 성능을 의미하지 않는다.

| 조회 | 변경 전 p95 | 변경 후 p95 | 기준 |
|---|---:|---:|---:|
| 단건 | 12.969 | 11.800 | 100 |
| 목록 | 13.712 | 11.181 | 300 |

CMS 경로는 뒤에 붙은 구분자를 하나씩 잘라 문자열을 다시 만들던 루프를 끝 위치만 찾도록 바꿨다. null·공백·구분자 등 196쌍의 출력이 변경 전과 일치했다. 같은 JVM에서 변경 전후 클래스를 분리하고 준비 실행 뒤 5묶음의 호출당 중앙값을 구했다. 구분자 1개에서는 41 → 57ns로 느려졌다. 구분자 490개에서는 17,512 → 336ns, 범위 밖의 스트레스 입력 4,096개에서는 844,405 → 3,497ns였다. 짧은 입력의 할당량은 104바이트로 동일했고 490개에서는 143,624 → 104바이트였다. 이 결과는 특정 문자열 처리의 비용이며 개발 효율과 구분한다.

### AI 입력량

색인이 있는 상태에서 [메서드 조회](../tools/java.py)를 프로세스 시작부터 5회 측정했다. 원본은 해당 Java 파일 전체의 크기, 결과는 경로와 본문을 포함한 표준 출력의 바이트 수다. 토큰 사용량이나 기존 작업 시간의 측정값은 아니다.

| 조회 | 파일 전체 | 결과 | 중앙값 |
|---|---:|---:|---:|
| AbstractJPAAdapter#editExisting | 26,035 | 427 | 154ms |
| CmsTreePath#child | 2,055 | 557 | 174ms |
| ShareCacheRows#deleteExpiredBatch | 3,671 | 443 | 167ms |
| GqlBatchLoadHelper#loadChunk | 7,746 | 2,870 | 176ms |

동일한 개발 과제의 구현·검증·재작업을 포함하는 [200배 판정 기준](analysis.md)에 필요한 대조 표본이 없다. 개발 효율 200배 달성은 미입증이다.
