# 최종 결과보고서 — 이벤트 이력 기록의 요청 컨텍스트 의존 정리 (#183)

## 1. 요약

- **GitHub Issue / 마일스톤:** [NowOne/now-msa #183](https://github.com/NowOne/now-msa/issues/183) (상위 [#176](https://github.com/NowOne/now-msa/issues/176)), `m100`.
- **작업 브랜치 / 기준 커밋:** `local/task183` / `cceac5a98` (`local/devel`).
- **커밋:** 계획 `16e0faa59`, Stage 1 `d1e2b11e1`, Stage 2 `a01f44cfa`, Stage 3 `1e4289a5d`. Stage 4·5는 문서 작성 완료, 커밋은 작성 시점에 미생성 상태다.
- **승인 범위:** `/todaytodo #183 batch`에 따른 [수행계획서 v1](../../plans/2026_12/task_m100_183.md)·[구현계획서 v1](../../plans/2026_12/task_m100_183_impl.md) 및 Stage 1~5 사전 일괄 승인. D1~D4 세부값은 후속 확정했다. 격리 Spring 컨텍스트 검증 및 최종 승인·통합·push·Issue 종료는 Batch 범위 밖이다.
- **결과 (2026-12-05):** 공통 이력 서비스와 직접 저장 리스너 4개에서 미바인딩 null 역참조와 고정 시퀀스를 대체했다. 최종 Gradle 명령 9개 모두 종료 0. JUnit 결과 152/152(신규 실행 29, 기존 결과 재사용 123). **공식 수락 조건 중 격리 Spring 컨텍스트 검증은 미충족이며, 최종 승인 대기다.**

## 2. Issue #183 요구사항 대비 달성 현황

| 요구사항 | 결과 | 근거 및 한계 |
| --- | --- | --- |
| 컨텍스트 부재 정책 | 구현·단위 검증 | 미바인딩 시 새 합성 컨텍스트(`NO-SESSION`, `NO-REQUEST`, `compOid=null`)로 저장 호출을 계속한다. 리스너 4개에도 적용했지만 런타임은 미검증이다. |
| `requestSeq` 하드코딩 대체 | 구현·단위 검증 | 종전 고정값 1의 역사적 이유는 확인되지 않았다. `nextRequestSeq()`로 같은 컨텍스트 안에서 1부터 증가하며, 미바인딩은 호출마다 새 컨텍스트이므로 건별로 1이다. |
| 비동기 전파 및 영향 범위 | 부분 확인 — 정적 검토만 | 관리자 서버 `AsyncConfig`가 `CmRequestContextTaskDecorator`를 설정한다. 해당 실행기는 제출 시 바인딩된 컨텍스트를 캡처해 실행 시 재바인딩한다. 제외 URL, 바인딩 없는 워커·배치, 데코레이터 없는 실행기 등에서는 미바인딩 폴백이 적용될 수 있다. 실제 커밋 콜백과 제출/워커 스레드의 바인딩 및 영향 빈도는 미측정이다. |
| #177 스냅샷 상호작용 | 계약 및 소비 지점 확인 | `params` 컨테이너는 격리되지만 DTO는 참조를 보존한다. 이력은 소비 시점에 직렬화하며 발행 시점 DTO 값을 보장하지 않는다. |
| 회귀 테스트 | 부분 달성 | 컨텍스트 4건, 공통 이력 서비스 9건을 신규 단위 테스트로 고정했다. 리스너 회귀 테스트는 미실행이고 격리 Spring 컨텍스트는 미구축·미실행이다. |

## 3. Stage별 결과

줄 번호와 상세 명령은 각 단계 보고서를 따른다. Stage 1~3의 수치는 해당 단계 기록이며 Stage 4에서 새로 실행한 건수와 구분한다.

| 단계 / 커밋 | 변경 파일·구현 지점 | 그 단계의 검증 결과 |
| --- | --- | --- |
| [Stage 1](../../working/2026_12/task_m100_183_stage1.md) / `d1e2b11e1` | `CmRequestContext.java:13,47–54` 인스턴스별 채번, `CmScopedHelper.java:9–13,23–32` 상수와 새 합성 컨텍스트 폴백, `CmRequestContextTest.java:16–56` 신규 4건 및 단계 보고서 | `test` 0, 114/114. 포맷 최초 1, 대상 모듈 한정 적용 0·재검사 0 |
| [Stage 2](../../working/2026_12/task_m100_183_stage2.md) / `a01f44cfa` | `DefaultEventHistoryService.java:27–45,62–65` 유형 가드·컨텍스트·채번; `DefaultEventHistoryServiceTest.java:32–143` 신규 9건 및 단계 보고서. 기존 직렬화·`ADD`의 `histBefore` 제외 유지 | `compileClasspath` 조회 0, `test` 0 및 9/9. 포맷 최초 1, 대상 모듈 한정 적용 0·재검사 0 |
| [Stage 3](../../working/2026_12/task_m100_183_stage3.md) / `1e4289a5d` | `AmEntityHashEventListener.java:64–96`, `HrUserMetaEventListener.java:60–101`, `HrGroupMetaEventListener.java:100–141`, `HrGroupEventListener.java:73–105` 이력 가드·폴백·채번, 단계 보고서. 기존 DTO 선택·OID null 조건·Spring 애노테이션 유지 | 양쪽 클래스패스 조회·컴파일 0. 포맷 최초 각 1, 각 모듈 적용 및 재검사 각 0. CMM·공통 `test` 각 0, 기존 114/114·9/9 재사용. AM/HR 리스너 JUnit 미실행 |
| [Stage 4](../../working/2026_12/task_m100_183_stage4.md) / 커밋 대기 | `task_m100_176_consumer_audit.md`의 등록 판정 및 #183 상태 정정, `task_m100_183_stage4.md` 검증 표와 한계 기록 | 9개 명령 모두 0. `now-cm-event` 29/29 실제 실행, CMM·공통 114/114·9/9 재사용. 컴파일·Spotless는 `UP-TO-DATE` (§5) |
| [Stage 5](../../working/2026_12/task_m100_183_stage5.md) / 커밋 대기 | `task_m100_183_report.md`, `todo_20261205.md`, `task_m100_183_stage5.md`, 로컬 Workflow State 갱신 | `git status --porcelain`으로 변경 범위 확인. 추가 Gradle·JUnit 실행 없음 |

구현계획서 Stage 3에는 D4를 리스너에 확대하지 않는다고 적혀 있으나, 실제 `1e4289a5d`에는 리스너 네 곳의 `targetType` 가드가 포함되어 있다. 이번 문서는 실제 구현을 보고하며 Stage 3 소스나 계획서를 재수정하지 않았다. 구현계획서 Stage 4의 Graphify 갱신은 이번 작업 지시의 금지 범위여서 실행하지 않았다.

## 4. 결정 기록 D1~D6

| 결정 | 채택한 설계 | 채택하지 않은 대안 |
| --- | --- | --- |
| D1 | 미바인딩이어도 `NO-SESSION`/`NO-REQUEST`로 `NOT NULL` 식별자를 채워 저장한다. `compOid=null`이며 이력 엔티티에 해당 컬럼은 없다. | 저장 자체를 생략하면 감사 공백이 생기고, 명시적 실패는 커밋 이후 처리 흐름을 깨뜨릴 수 있다. |
| D2 | 컨텍스트별 `AtomicInteger`에서 채번 호출마다 1부터 증가시킨다. | 고정값 유지, 전역 카운터 또는 DB 시퀀스. |
| D3 | `ctxOrSystem()`은 바인딩 객체를 그대로 반환하고 없으면 호출마다 새 컨텍스트를 반환한다. 기존 `ctx()` 계약은 유지한다. | 합성 컨텍스트 싱글턴·공유 카운터, `ctx()` 계약 변경, 이력 조립 로직의 대규모 통합·이동. |
| D4 | `targetType` null/blank는 경고 1건 후 저장만 건너뛴다. 공통 서비스는 nullable `targetOid`를 허용하고 리스너의 기존 OID 분기는 유지했다. 기존 SLF4J 사용, 의존성 변경 없음. | 더 엄격한 `hasValidTarget()` 일괄 강제, 이벤트 생성 시 강제 거절, 운영 의존성 추가. |
| D5 | #177의 `params` 컨테이너 격리와 기존 소비 시점 DTO 직렬화를 유지한다. | 발행 시 DTO 스냅샷 생성 또는 깊은 복사. |
| D6 | 표준 실행기의 전파 조건은 설정과 데코레이터 코드로 확인하고, 미바인딩 폴백은 격리 단위 테스트로 검증했다. | 실행기·진입점 전반의 강제 전파 적용, 정적 확인이나 컴파일을 실제 전파 검증으로 간주하는 방식. |

## 5. 최종 검증 결과

각 명령은 `.\gradlew.bat <태스크> --console=plain`으로 호출했다. 수치는 [Stage 4 기록](../../working/2026_12/task_m100_183_stage4.md)과 모듈별 JUnit XML 기준(전체 / 성공 / 실패 / 오류 / 건너뜀)이다.

| Gradle 태스크 | 종료 코드 | 결과 | JUnit |
| --- | ---: | --- | --- |
| `:now-cm:now-cm-cmm:test` | 0 | `UP-TO-DATE` | 114 / 114 / 0 / 0 / 0 |
| `:now-inter:common-impl:test` | 0 | `UP-TO-DATE` | 9 / 9 / 0 / 0 / 0 |
| `:now-cm:now-cm-event:test` | 0 | 실행 | 29 / 29 / 0 / 0 / 0 |
| `:now-am:now-am-service-default:compileJava` | 0 | `UP-TO-DATE` | 해당 없음 |
| `:now-hr:now-hr-service-default:compileJava` | 0 | `UP-TO-DATE` | 해당 없음 |
| `:now-cm:now-cm-cmm:spotlessJavaCheck` | 0 | `UP-TO-DATE` | 해당 없음 |
| `:now-inter:common-impl:spotlessJavaCheck` | 0 | `UP-TO-DATE` | 해당 없음 |
| `:now-am:now-am-service-default:spotlessJavaCheck` | 0 | `UP-TO-DATE` | 해당 없음 |
| `:now-hr:now-hr-service-default:spotlessJavaCheck` | 0 | `UP-TO-DATE` | 해당 없음 |

Stage 4의 최초 호출은 도구 제한으로 중단됐고(도구 종료 143, Gradle 결과 없음), 위 표는 제한을 늘린 뒤 끝까지 실행한 결과다. 사전 `--dry-run` 및 Stage 4·5의 `spotlessApply`는 미실행이다.

## 6. #182 감사 문서 정정

[#182 종결 코멘트](https://github.com/NowOne/now-msa/issues/182#issuecomment-7425852368)(2026-12-04 UTC / 2026-12-05 KST)를 근거로, [#176 소비 모듈 정적 감사](../../working/2026_12/task_m100_176_consumer_audit.md)의 AM 1·HR 1·CMS 13·CT 3개에 대한 P0/P1/P2 결함 판정을 **의도적 미등록(작업지시자 결정: 리스너는 필요에 따라 등록)**으로 정정했다. 등록 보완 권고는 폐기했으며 SHARE 역방향 불일치는 정적 사실로 남기되 #182 검토 대상에서 제외했다. 파일:라인 근거와 기타 분석은 보존했고 `BeanConfig`는 바꾸지 않았다. #183 관련 다섯 이력 경로의 null 참조는 구현에서 해소됐으나 리스너 회귀 및 격리 Spring 검증은 미실행이라고 덧붙였다.

## 7. 남은 위험·후속 조치

- **리스너 런타임:** 격리 Spring 컨텍스트를 구성한 뒤 빈 목록·실제 커밋 이후 호출·비동기 전파·저장 결과를 별도 승인 범위에서 검증해야 한다.
- **`targetOid` 불일치:** 공통 서비스는 null을 허용하지만 `HrUserMetaEventListener`와 `HrGroupMetaEventListener`는 기존 계약대로 null이면 저장하지 않는다. 정책 통일 여부는 별도 결정이다.
- **`requestSeq` 의미:** 같은 컨텍스트의 채번 순서이지 발행·커밋·DB 저장 순서나 전역 순번이 아니다. 미바인딩 이벤트는 서로 순서를 나타내지 않으며 합성 식별자도 실제 요청·세션을 식별하지 않는다. 바인딩은 됐지만 식별자가 비어 있는 컨텍스트를 보정하지 않는다.
- **DTO 변경:** 발행~소비 사이의 DTO 변경이 소비 시점 이력에 반영된다. 발행 시점 스냅샷이 필요하면 불변 DTO나 값 복사 정책을 별도로 정해야 한다.

## 8. 명시적 한계 — 미실행·미충족

| 항목 | 한계 |
| --- | --- |
| 격리 Spring 컨텍스트 | 빈 목록·커밋 연동 검증은 **미구축·미실행**이다. **수락 조건 중 격리 Spring 컨텍스트 검증은 미충족**이다. |
| 리스너 회귀, 커밋·롤백, 실제 `@Async` 전파 및 DB 저장 | 미실행. 모듈 단위 테스트·컴파일·정적 검토는 이를 대체하지 않는다. 운영 영향 빈도도 미측정이다. |
| 전체 스위트·GenTest·관리자 서버 테스트 | Batch 범위 밖으로 미실행. 저장소 전체 회귀를 입증하지 않는다. |
| 운영/공유 DB 및 운영 DDL | 금지 범위로 미실행. 실제 스키마·방언·데이터를 검증하지 않았다. |
| Graphify 갱신 | 허용 목록 밖 로컬 산출물 생성 금지로 미실행. |

## 9. 승인 상태 및 다음 단계

**최종 승인 대기.** 최종 승인 → `local/devel` 병합 → `devel` push → Issue #183 종료는 순서대로 각각 별도 작업지시자 승인이 필요하다. 이번 Batch의 Stage 4·5에서는 커밋·병합·push·Issue 조작을 하지 않았다. 격리 Spring 검증 미충족을 완료 처리하지 않았다.
