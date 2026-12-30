# Stage 3 완료보고서 — 실제 소비 매핑·삭제 폴백 (#193)

- Issue / 마일스톤 / 브랜치: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193) / `m100` / `local/task193`.
- 이전 성공 커밋: Stage 1 `21306b218`, Stage 2 `23521bcf1`.
- 승인: 수행·구현계획 v1과 Stage 1~4 Batch 범위, Stage 3 테스트 대역 보완·재검증·재개에 대한 후속 사용자 “승인”.

## 1. 변경·역할

서로 겹치지 않는 fixer lane에 두 Share 테스트와 JPA 테스트를 나눠 맡겼다. orchestrator는 세 파일·실제 상속 경로·승인 계약을 대조하고 검증·XML·보고·커밋을 담당했다.

- `DefaultShareSolidCacheGqlServiceTest.java`, `DefaultShareDbCacheGqlServiceTest.java`: 실제 구현을 서비스 대역으로 생성해 OID-only 변환·cacheId-only 수정 실패·양쪽 ID의 OID 우선·복사/대표 필드 보존·결과/null/예외 보존·삭제 DTO 원본 위임 검증.
- `AbstractSolidCacheJPAAdapterContractTest.java`: 실제 두 remove를 상속하고 delete·DTO 변환 경계만 기록. cacheId 우선/cacheId-only/OID 폴백/누락/형식 오류의 5가지 계약 검증.
- JPA 대역의 저장소 접근·삭제 검증 외 메서드는 즉시 실패하게 해 DB를 사용하지 않는다. 기대 UUID 바이트는 운영 유틸이 아닌 ByteBuffer로 구성했다.
- 운영 코드·의존성·생성 템플릿은 이번 Stage에서 변경하지 않았다.

## 2. 중단·재개 이력

초기 JPA 테스트 대역에 상위 인터페이스의 6개 메서드가 빠져 compileTestJava가 종료 1이었다. [중단 보고서 v2](../../report/2026_12/task_m100_193_report_v2.md)를 작성하고 자동 수리·재시도 없이 중단했다.

사용자 후속 “승인”으로 같은 테스트 파일 내부에서 누락 메서드 6개만 보완하고 재개했다. 실제 두 remove·delete/convertToDTO 구조는 유지했으며 운영 코드 변경은 없었다.

## 3. 실행 명령·근거

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-graphql-service-default:compileJava :now-cm:now-cm-graphql-controller:compileJava :now-am:now-am-graphql-service:compileJava :now-cms:now-cms-graphql-service:compileJava :now-corp:now-corp-graphql-service:compileJava :now-ct:now-ct-graphql-service:compileJava :now-hr:now-hr-graphql-service:compileJava :now-login:now-login-graphql-service:compileJava :now-share:now-share-graphql-service:compileJava :now-mvc-server:now-admin-mvc-server:compileJava
.\gradlew.bat --offline --console=plain :now-share:now-share-graphql-service-default:test --tests "com.nowone.share.graphql.service.impl.DefaultShareSolidCacheGqlServiceTest" --tests "com.nowone.share.graphql.service.impl.DefaultShareDbCacheGqlServiceTest"
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data-jpa:test --tests "com.nowone.cm.data.jpa.persistence.abst.AbstractSolidCacheJPAAdapterContractTest"
```

| 실행 | 결과 | 로그 |
| --- | --- | --- |
| 직접 소비 9개·Share default 컴파일 그룹 | 종료 **0**, 100 tasks(95 executed·5 UP-TO-DATE) | `.scratch/workflow/task193-stage3-consumer-compile.log` |
| Share 정확 필터 테스트 | 종료 **0**, 22 tasks(8 executed·14 UP-TO-DATE) | `.scratch/workflow/task193-stage3-share-test.log` |
| JPA 최초 테스트 명령 | 종료 **1**, compileTestJava 실패, JUnit 미실행 | `.scratch/workflow/task193-stage3-jpa-test.log` |
| 승인된 보완 후 같은 JPA 정확 필터 명령 | 종료 **0**, 9 tasks(2 executed·7 UP-TO-DATE) | `.scratch/workflow/task193-stage3-jpa-retest.log` |
| `git diff --check` | 종료 **0** | 실제 출력 확인 |

| testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| `DefaultShareDbCacheGqlServiceTest` | 7 | 0 | 0 | 0 |
| `DefaultShareSolidCacheGqlServiceTest` | 7 | 0 | 0 | 0 |
| `AbstractSolidCacheJPAAdapterContractTest` | 5 | 0 | 0 | 0 |
| Stage 3 합계 | **19** | **0** | **0** | **0** |

실제 XML 원본은 각 모듈 `build/test-results/test/`. 보관본은 `.scratch/workflow/task193-stage3-share-xml/`, `.scratch/workflow/task193-stage3-jpa-xml-final/`이다. 공통 Stage 2의 24/24와 합하면 이번 범위의 유효 테스트 증거는 **43건**이다.

## 4. 정적 호환·리뷰

- `gql_service.txt:20`, `gql_service_impl.txt:22–25`의 제네릭·생성자 참조와 실제 공개 타입을 대조했고 템플릿 diff가 없음을 확인했다. 생성기·GenTest는 실행하지 않았다.
- Hyper-Waterfall·Skill Router·Java Coding Standards·Verification Planning을 적용했다. Code Review의 Standards/Spec 두 읽기 전용 lane은 8개 Java 파일을 확인했다.
- Standards의 NPE assertion 지적과 Spec의 UUID 유틸 catch 지적은 각각 승인 계약과 실제 코드 경로를 재대조한 후 같은 리뷰어가 철회했다. 남은 actionable finding은 두 축 모두 0건이다. 컴파일 실패와 같은 검증 사실은 이 리뷰 판정과 별도 기록했다.

## 5. 한계·전환 조건

JPA 테스트는 DB 삭제·트랜잭션이 아니라 실제 어댑터의 ID 선택과 반환 전달을 검증한다. 소비 컴파일은 서버 런타임·인가·GraphQL 응답·캐시 저장을 보장하지 않는다.

전체 대상 build·3개 모듈 포맷 검사·Graphify·최종 보고 정리는 Stage 4에서 수행한다. 현재 Stage 성공 결과·허용 범위·보고서·커밋을 확인한 뒤 `사전 일괄 승인(수행계획 v1 §6 승인)`으로 Stage 3을 승인한다. 최종 승인·통합·push·Issue 종료는 별도다.
