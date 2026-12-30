# 최종 결과보고서 v2 — 인가 Aspect 테스트 실행 복구 (#195)

> **승인된 구현·검증 범위 완료, 최종 승인 대기.** 대상 모듈 **21/21**(failures/errors/skipped 0), build·포맷·Graphify 종료 0. 운영 인가 정책·실제 서버 프록시 검증은 후속 #196의 범위로 남긴다.

## 1. 작업·승인

- Issue [github:NowOne/now-msa#195](https://github.com/NowOne/now-msa/issues/195), 상위 #194, 후속 #196.
- GitHub 마일스톤 `V1.0.0`(번호 2), 문서 식별자 `m100`, 담당자 NowOne.
- 브랜치 `local/task195`, Worktree `D:/now_works/wt/task195/now-msa`, 기준 `cc9700c8efd48a2d58318c62c5c4741338eb3eb9`.
- 사용자 **“수행계획 v1을 batch 모드로 승인”**으로 D1~D5·허용 범위·Stage 1~3 사전 일괄 승인.
- 후속 **“승인”**으로 별도 구현계획 v1·테스트 한 파일 수정·지정 검증·Stage 로컬 커밋 승인.
- 인코딩 비교 도구 오류 중단 후 별도 **“승인”**으로 소스 추가 변경 없는 UTF-8 재검증·기존 Stage 재개 승인.
- 최종 결과·merge·push·Issue 종료·Worktree 정리는 승인 대기다.

## 2. 결과·평가 당시와 현재 차이

평가 GC-01의 SLF4J 초기화 장애는 현재 기준선에서는 재현되지 않았다. `now-cm-graphql`의 기존 implementation 의존성을 통해 API가 이미 공급되므로 의존성 중복 추가·버전·provider 변경을 하지 않았다.

현재 재현된 실패는 #142와 별개로 추적하던 Mockito 엄격 스터빙 오류 7건이었다. Aspect는 사용자 OID와 GQL 경로로 검사하지만 테스트에 사용되지 않는 회사 OID 스터빙이 남아 있었다.

변경은 `GqlSchemaMappingAspectTest.java` 한 파일이다.

- 미사용 getCompOid 스터빙 7개·미사용 COMP_OID 상수 제거, 한국어 설명 추가.
- 기존 8개 테스트·assertion·verify·100회 반복·fixture 및 strictness 보존.
- 운영 Java·의존성·build.gradle·DBML·SDL·보호 정책 변경 없음. LENIENT·테스트 비활성화·단정 약화 없음.

현재 기준선 21건/7실패에서 수정 후 **21/21**, failures/errors/skipped 0으로 복구했다. 이는 단위 테스트 실행 복구이며 #196의 실제 필드 인가 배선·미등록 정책 보완 완료가 아니다.

## 3. 정확한 검증·XML 증거

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test --tests "com.nowone.cm.graphql.controller.GqlSchemaMappingAspectTest" :now-cm:now-cm-graphql-controller:spotlessJavaCheck
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:build :now-cm:now-cm-graphql-controller:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
```

| 검증 | 종료·결과 | 로그·근거 |
| --- | --- | --- |
| Stage 1 정확 필터·포맷 | 0, Aspect8/8, 실제 compileTestJava/test | `.scratch/workflow/task195-stage1-test-format.log`, `task195-stage1-xml/` |
| 재개 UTF-8 정확 범위 비교 | 0, 승인된 구문 7개 제거·상수→설명 외 변경 없음 | 실제 Git diff·동일 XML·`git diff --check` |
| Stage 2 대상 build·의존성 조회 | 0, 전체 test 실제 실행, 23tasks(4 executed·19 UP-TO-DATE) | `.scratch/workflow/task195-stage2-build-dependency.log` |
| API 런타임 경로 | 2.0.18→2.0.20(selected by rule), now-cm-graphql 경유 | 동일 dependencyInsight 로그 |

Stage 2 포맷은 소스 불변으로 Stage 1 결과를 UP-TO-DATE 재사용했다. Stage 1의 필터 8건을 전체 검증으로 세지 않고 Stage 2의 필터 없는 실행·실제 XML을 대조했다.

| testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| GqlBatchLoadHelperTest | 11 | 0 | 0 | 0 |
| GqlSchemaMappingAspectTest | 8 | 0 | 0 | 0 |
| SearchParamArgumentBinderTest | 2 | 0 | 0 | 0 |
| 합계 | **21** | **0** | **0** | **0** |

원본 XML은 대상 모듈 `build/test-results/test/`, 보관본 `.scratch/workflow/task195-stage2-xml/`. 반복 실행·과거 기준선을 중복 합산하지 않았다. 소스는 Stage 1 이후 바뀌지 않아 유효 검증을 재사용한다.

JVM 네이티브 접근·클래스 공유·Gradle 10 호환 경고는 남는다. 이번 검증의 실패 원인은 아니다.

## 4. 단계·중단 이력

| Stage | 결과·커밋 |
| --- | --- |
| 1 | 테스트8/8·포맷·범위·보고, `252cda941` |
| 2 | 전체21/21·build·의존성·보고, `9447150bd` |
| 3 | 정착 리뷰·Graphify·최종 문서 완료, 본 보고서 포함 Stage 3 커밋의 해시는 Git/WSM에서 확인 |

Stage 1~3 완료 조건을 확인하고 커밋한 뒤 자동 승인 출처를 `사전 일괄 승인(수행계획 v1 §6 승인)`으로 기록한다. 개별 Stage 직접 승인은 없으며, 중단 해제의 사용자 직접 승인 1회는 별도다.

첫 범위 비교 스크립트는 Git 한글 출력 디코딩 차이로 종료 1이었다. 실제 diff는 범위 내였지만 Batch 규칙에 따라 미완료 Stage를 커밋하지 않고 중단했다. 사용자 승인 후 UTF-8 명시 재검증 종료 0·소스 불변 확인 뒤 Stage 1을 커밋했다. [중단 보고 v1](task_m100_195_report.md)을 이력으로 보존한다.

## 5. 독립 리뷰

### Standards

Java diff에 문서화된 규칙 위반·actionable smell 없음. 초기 todo의 Stage 상태가 오래된 점을 지적받아 같은 문서 담당 오케스트레이터가 #195 항목을 실제 Stage 1/2 커밋·전체21/21·build 결과로 갱신했다. 같은 리뷰어가 해소됐음을 후속 확인했다. **잔여 finding 0건**.

### Spec

수행계획 D1~D5·허용 파일 및 구현계획 §2와 일치한다. 7개 스터빙·상수만 제거하고 기존 테스트 의미·strictness를 보존했으며 운영·의존성 범위 확장 없음. **finding 0건**.

## 6. Graphify·최종 범위

Graphify는 다음 명령으로 실행해 **종료 0**을 확인했다.

```powershell
$env:GRAPHIFY_VIZ_NODE_LIMIT = "0"
graphify update .
```

- 로그 `.scratch/workflow/task195-stage3-graphify.log`. 3,455개 uncached 코드 파일에서 AST를 추출해 **41,655 nodes / 98,963 edges / 2,139 communities**를 생성했다.
- `graph.json`·`GRAPH_REPORT.md`의 실제 생성·크기를 확인했다. 두 출력은 Git ignore 대상이며 강제로 추가하지 않았다. **graph.html은 없다.**
- 경고: SQL 17개는 선택 의존성 `tree_sitter_sql` 부재로 미기여, 180개 파일 구문 오류/부분 추출, 236개 코드 파일 심벌 없음, 305개 미분류 파일 건너뜀. 완전한 분석으로 간주하지 않으며 새 패키지는 설치하지 않았다.
- Java diff는 허용된 테스트 1개뿐이다. 추적 산출물은 계획2·보고2·단계보고3·todo1·테스트1의 9개다. WSM·로그·XML·그래프는 로컬 비추적 보조 산출물이다. 그래프 추출 캐시·Gradle build 출력은 소스 변경/커밋 범위가 아니다.
- Stage 1 이후 테스트 소스·실행 입력이 유지돼 Stage 2의 build·21/21 증거를 재사용했다. 최종 `git diff --check` 및 허용 파일·계획 해시·소스 불변을 확인하고 문서만 Stage 3에 커밋한다.
- 작업 예산은 실행 시작 18:00:24부터 120분·30파일·6커밋이다. 최종 Stage 3 커밋 후 작업 커밋은 3개이며 추적 산출물9+WSM/그래프3으로 12개 주요 산출물 경로다. 로그·XML은 지정된 보조 경로에 보관한다.

## 7. 한계·최종 승인 게이트

- 실제 GraphQL 요청·Spring 프록시·핸들러/빈 등록·공개/보호 목록·미등록 거부·HTTP 오류 직렬화·운영 인가 정책은 미검증이다. #196에 남긴다.
- DB·캐시 I/O·부하·테넌트 전환·외부 서비스·전체 루트 build/test·GenTest·배포는 미실행이다.
- 기존 평가의 70/100·INCOMPLETE를 재채점하거나 운영 PASS로 바꾸지 않는다.
- 본 결과보고서 v2 및 #195 구현 결과에 대한 **최종 승인**을 요청한다. merge·push·Issue 종료·Worktree 정리는 각각 별도 승인 대상이며 아직 수행하지 않았다.
