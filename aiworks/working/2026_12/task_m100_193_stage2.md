# Stage 2 완료보고서 — 입력 오류 계약·생성자 가드 (#193)

- Issue / 마일스톤 / 브랜치: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193) / `m100` / `local/task193`.
- Stage 1 커밋: `21306b218`. 현재 단계 소스·테스트·본 보고서의 커밋 후 사전 일괄 승인 조건을 확인한다.
- 승인: 수행계획 v1 D1~D5 및 Stage 1~4 Batch 승인, 별도 구현계획 v1·수정·검증·커밋 승인 확보.

## 1. 변경

허용된 공통 운영 3개·공통 테스트 2개 Java 파일만 변경했다.

- `GqlService`: 8개 메서드에 한국어 Javadoc, 실제 DTO 삭제 계약 및 하위 책임 설명.
- 두 추상 클래스: 생성자 `cmService` null을 즉시 거부하고 기존 `protected service`·메서드 시그니처를 유지.
- 캐시 get: null/empty/blank를 `NULL_ERROR(oid)`, UUID 파싱 실패를 `DATA_VALIDATE_ERROR(oid)`로 국소 정규화. 하위 get은 catch 바깥에서 실행.
- 캐시 edit/remove: 기존 DTO 위임을 유지하고 정규화·삭제 폴백 책임을 문서화. 이전 미사용 변환 주석만 제거.
- 테스트: 생성자 가드, 유효 v4, 오류 코드·oid 인자·하위 호출 0회·입력 원문 부재·하위 IAE 같은 인스턴스 전파, null 검색 조건 위임.

Hyper-Waterfall·Skill Router·Java Coding Standards·Verification Planning을 적용했다. fixer는 지정 Java 파일 작성·정리, orchestrator는 diff 검토·검증 실행·XML 대조·문서·커밋을 담당했다.

## 2. 중단과 승인된 재개

최초 테스트는 24/24 통과했으나 `spotlessJavaCheck`가 종료 1이었다. [중단 보고서 v1](../../report/2026_12/task_m100_193_report.md)에 기록하고 자동 수정 없이 중단했다.

사용자 후속 **“승인”**으로 5개 파일 포맷·줄바꿈 정리·재검증 후 Batch 재개를 허용받았다. 같은 작성 담당이 `build/spotless-clean/spotlessJava`의 출력과 정확한 상대 경로를 대조해 5개 파일에만 반영했다. 모듈 전체 spotlessApply는 실행하지 않았다.

차이는 CRLF 통일과 캐시 테스트의 builder 줄바꿈이었다. D1~D5·동작·허용 범위는 변경하지 않았다.

## 3. 재개 후 실제 검증

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:test --tests "com.nowone.cm.graphql.service.abst.AbstractGqlServiceTest" --tests "com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlServiceTest" :now-cm:now-cm-graphql-service:compileJava :now-cm:now-cm-graphql-service:spotlessJavaCheck
```

- 종료 **0**, BUILD SUCCESSFUL. compileTestJava·test·spotlessJava·spotlessJavaCheck 실제 실행, compileJava UP-TO-DATE.
- 로그: `.scratch/workflow/task193-stage2-resume-validation.log`.
- XML 원본: `now-cm/now-cm-graphql-service/build/test-results/test/`.
- XML 보관: `.scratch/workflow/task193-stage2-xml-final/`.
- `git diff --check`: 종료 0.

| testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| `AbstractGqlServiceTest` | 7 | 0 | 0 | 0 |
| `AbstractSolidCacheGqlServiceTest` | 17 | 0 | 0 | 0 |
| 합계 | **24** | **0** | **0** | **0** |

기준선 12건 대비 회귀 실패 0건이며 새 계약 12건을 포함한다. 기존 네이티브 접근·Gradle 10·Mockito JVM 경고는 남지만 명령은 성공했다.

## 4. 한계와 다음 단계

Share 소비자·JPA 삭제 폴백·전체 직접 소비 컴파일·Graphify·최종 리뷰는 후속 단계이며 미실행이다. 서비스 대역 결과로 HTTP·인가·DB·트랜잭션을 검증했다고 보고하지 않는다.

현재 범위·재검증·보고서·커밋 조건을 모두 확인하면 `사전 일괄 승인(수행계획 v1 §6 승인)`으로 Stage 2를 승인하고 Stage 3으로 이동한다. 새 실패 시 다시 즉시 중단하며 최종 승인·통합·push·Issue 종료는 별도다.
