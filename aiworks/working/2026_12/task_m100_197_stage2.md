# Stage2 완료보고서 — 상태별 배치 분리 (#197)

- Issue / 마일스톤 / 브랜치: github:NowOne/now-msa#197 / `m100` / `local/task197`.
- 승인: 사용자 **“구현계획 v1을 batch 모드로 승인”**, Stage1~3 사전 일괄 승인 범위다.
- Skill: Hyper-Waterfall·Skill Router·Verification Planning·Java Coding Standards.
- 작성 담당 회수 후 부모가 실제 생산 코드·테스트 전체·의존성 diff·XML·로그를 검토했다.

## 1. 변경·범위

HR controller 모듈의 승인3파일만 수정했다.

- HrGroupQueryGqlController: 내부 GroupMetaKey(parent,itemStatus)를 사용한다. 동일 부모도 상태가 다르면 캐시 키가 다르고, 같은 상태 중복은 합쳐진다.
- 상태별 부모 집합을 만들고 그룹 전용 GraphQLContext로 기존 helper를 호출한다. null은 상태 필터 없는 그룹이며 원래 요청 context에 상태를 쓰지 않는다.
- 모든 helper Mono를 배치 진입 시 생성해 기존 CmRequestContext 캡처 시점을 유지한다. 기존 IN/500개 청크·공개 helper API·HrUser 호출자는 그대로다.
- 신규 HrGroupQueryGqlControllerTest: 실제 Spring 매핑·ExecutionGraphQlService·요청별 DataLoader 등록을 통해 검증한다.
- build.gradle: BOM 관리 testRuntimeOnly spring-web 한 줄만 추가했다.

## 2. 검증·근거

```powershell
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --tests "com.nowone.hr.graphql.controller.HrGroupQueryGqlControllerTest"
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:spotlessJava
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:spotlessJavaCheck
```

- 세 명령 및 dry-run 모두 종료0, GenTest·소스 생성 없음. 포맷 출력은 허용2Java에만 반영했다.
- 실제 XML **4/4**, 실패·오류·건너뜀0. test 28 tasks 중12 executed, 포맷 검사2 executed.
- 한 요청의 ENABLED/DISABLED/null 응답·정확 필터가 독립적이며3회 조회다. 같은 부모·상태 별칭은1회, 같은 상태의 두 부모는IN1회이며 없는 자식은 빈 목록이다.
- 두 개의 순차 독립 요청에서 실제 worker가 각 CmRequestContext의 동일 참조를 받으며 이전 캐시 결과가 섞이지 않는다. 원래 GraphQLContext 상태 키는 생성/덮어쓰기되지 않는다.
- 로그 `.scratch/workflow/task197-stage2-test.log`, `task197-stage2-spotlessJavaCheck.log`, 실제 XML `task197-stage2-xml/`.
- 부모의 실제 diff/XML·허용 범위·git diff --check 종료0은 `task197-stage2-parent-check.log`에 기록했다.
- 공통 모듈35/35는 Stage1 이후 입력 소스·의존성이 바뀌지 않아 유효한 근거를 재사용했다. 최종 Stage3의 관련 build에서도 회귀 task 상태를 확인한다.

## 3. 한계·다음 게이트

- 요청 분리는 순차 두 요청 검증이며 동시 부하/운영 DB 검증은 아니다. 컨텍스트는 실제 ScopedValue 바인딩에서 시작했고 기존 helper가 worker로 전달했다.
- 실제 DB·HTTP·인가·schema 전환·전체 관리자 기동은 미실행이다. Graphify/관련 build는 Stage3에서 수행한다.
- 보고·3소스/구성·todo를 커밋한 후 `사전 일괄 승인(수행계획 v1 §6·구현계획 v1 Batch 승인)`으로 자동 승인한다.
- Stage3는 관련 build·독립 검토·Graphify 및 최종 결과 정리다. 새 기능이나 소스 범위를 추가하지 않는다. 최종·통합·Issue 종료는 별도 승인이다.
