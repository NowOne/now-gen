# Stage2 완료보고서 — 가상 대량 비용·동시성 검증 (#198)

- Issue / 마일스톤 / 브랜치: github:NowOne/now-msa#198 / `m100` / `local/task198`.
- 승인: 사용자 “구현계획 v1을 batch 모드로 승인”, Stage1~3 사전 일괄 승인.
- Skill: Hyper-Waterfall·Skill Router·Verification Planning·Java Coding Standards.
- 작성 담당 회수 후 부모가 신규 비용 테스트 전체·실제 XML·표준 출력·검증 로그를 대조했다.

## 1. 변경·검증 설계

- 승인된 신규 GqlBatchLoadHelperCostTest.java **1파일만** 추가했다. 기존 helper·테스트·의존성·HR 소스는 변경하지 않았다.
- 499/500/501 부모 조회는 각각1/1/2회다. 부모별 빈 목록·1건·여러 건을 섞어 정확히 매핑되는지 검증했다.
- 최대 사례는 실제 별도 가상 자식 객체50,000개를 생성한다. fake는 모든 SearchParam 플래그/부모 조건·한도를 확인한다.
- 첫2개의 service 진입을 latch로 잡아 동시에2개가 실행되는 것을 관찰하고 finally에서 해제한다. 모든 대기는 제한시간이 있으며 sleep/속도 assertion은 없다.

## 2. 실제 비용 관찰

| 항목 | 관찰값 |
| --- | ---: |
| 부모/결과 맵 키 | 5,000 |
| 조회 횟수 | 10 |
| 생성한 자식 객체 | 50,000 |
| 반환한 자식 행 | 50,000 |
| 최대 동시 list 실행 | 2 |
| JVM heap-used 전 | 25,200,736 bytes |
| JVM heap-used 후 | 31,492,192 bytes |

heap 값은 결과 맵을 보유한 두 시점의 JVM 관찰치이며 GC·환경 영향을 받는다. 차이를 메모리 비용/peak나 상한으로 해석하지 않으며 응답 바이트·실제 DB 비용도 입증하지 않는다.

## 3. 검증 근거

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test
.\gradlew.bat --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --tests "com.nowone.hr.graphql.controller.HrGroupQueryGqlControllerTest"
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

- 각 dry-run 및 실제 명령 종료0, GenTest·minify·소스 생성 없음. spotlessJava 출력은 신규1Java만 반영했다.
- 실제 XML **공통44+HR4=48/48**, 실패·오류·건너뜀0. 신규 비용4건 포함.
- task198-stage2-cm-test.log(18 tasks 중2 executed), hr-test.log(28 tasks 중2 executed), spotlessJavaCheck.log(2 executed).
- `.scratch/workflow/task198-stage2-xml/{cm,hr}/`, `task198-stage2-cost-stdout.log`에 실제 결과/관찰값 보존.
- 부모의 실제 XML·범위·표준 출력 대조와 git diff --check 종료0은 task198-stage2-parent-check.log에 기록했다.

## 4. 다음 게이트

- 신규1Java·본 보고·todo를 커밋하고 성공 조건 확인 뒤 `사전 일괄 승인(수행계획 v1 §6·구현계획 v1 Batch 승인)`으로 자동 승인한다.
- 다음은 관련 build·독립 검토·Graphify·최종 보고다. 새 기능·의존성·호출부 변경은 하지 않는다.
- 운영 DB/HTTP·SQL 물리 읽기·전역 요청 예산·실제 운영 부하를 검증한 것은 아니다. 최종·통합·Issue 종료는 별도 승인이다.
