# Stage 3 검증 보고서 — 이벤트 이력 리스너 4개에 컨텍스트 계약 적용

- 이슈: [NowOne/now-msa #183](https://github.com/NowOne/now-msa/issues/183) · 마일스톤: `m100` · 브랜치: `local/task183`
- 기준: Stage 1 `d1e2b11e1`, Stage 2 `a01f44cfa`. 이 단계에서 커밋하지 않았다.

## 변경 파일과 구현 지점

네 리스너 모두 `addEventHistory` 시작부에서 `targetType`이 null 또는 blank이면 경고를 한 번 남기고 이력 저장만 건너뛴다. 요청 컨텍스트가 바인딩되지 않았을 때 `ctxOrSystem()`으로 합성 컨텍스트를 사용하고, `nextRequestSeq()`로 현재 컨텍스트의 이력 순번을 발급한다.

| 파일 | 로거 | 대상 유형 가드 | 컨텍스트 | 순번 |
| --- | ---: | ---: | ---: | ---: |
| `now-am/now-am-service-default/src/main/java/com/nowone/am/service/event/AmEntityHashEventListener.java` | 34 | 64–70 | 75–76 | 95–96 |
| `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrUserMetaEventListener.java` | 23 | 60–66 | 71–72 | 100–101 |
| `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupMetaEventListener.java` | 29 | 100–106 | 111–112 | 140–141 |
| `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/event/HrGroupEventListener.java` | 28 | 73–79 | 84–85 | 104–105 |

기존 DTO 선택·DTO 부재 반환·OID null 거절 조건은 그대로 유지했다(`HrUserMetaEventListener.java:93–96`, `HrGroupMetaEventListener.java:133–136`). OID에 대한 새 거절 조건은 추가하지 않았다. 리스너 애노테이션, `on` 라우팅, 콜백 구조, 캐시 무효화 및 나머지 DTO 매핑도 유지했다.

## 로깅 결정

AM·HR 서비스 기본 모듈의 `compileClasspath`에서 모두 `org.slf4j:slf4j-api:2.0.18`을 확인했다. Stage 2와 동일한 `org.slf4j.Logger`와 `LoggerFactory`를 사용했다. Commons Logging 대체나 `build.gradle` 수정은 필요하지 않았다.

## 검증

| 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-am:now-am-service-default:dependencies --configuration compileClasspath --console=plain` | 0 | SLF4J API 2.0.18 확인 |
| `.\gradlew.bat :now-hr:now-hr-service-default:dependencies --configuration compileClasspath --console=plain` | 0 | SLF4J API 2.0.18 확인 |
| `.\gradlew.bat :now-am:now-am-service-default:compileJava --console=plain` | 0 | 성공 |
| `.\gradlew.bat :now-hr:now-hr-service-default:compileJava --console=plain` | 0 | 성공 |
| `.\gradlew.bat :now-am:now-am-service-default:spotlessJavaCheck --console=plain` (최초) | 1 | 대상 1개 파일에 줄바꿈 형식 위반 |
| `.\gradlew.bat :now-hr:now-hr-service-default:spotlessJavaCheck --console=plain` (최초) | 1 | 대상 3개 파일에 줄바꿈 형식 위반 |
| `.\gradlew.bat :now-cm:now-cm-cmm:test --console=plain` | 0 | `UP-TO-DATE`: 기존 결과 사용, 테스트 재실행 없음 |
| `.\gradlew.bat :now-inter:common-impl:test --console=plain` | 0 | `UP-TO-DATE`: 기존 결과 사용, 테스트 재실행 없음 |
| `.\gradlew.bat :now-am:now-am-service-default:spotlessApply --console=plain` | 0 | 위반이 확인된 모듈에만 적용 |
| `.\gradlew.bat :now-hr:now-hr-service-default:spotlessApply --console=plain` | 0 | 위반이 확인된 모듈에만 적용 |
| `.\gradlew.bat :now-am:now-am-service-default:spotlessJavaCheck --console=plain` (재검사) | 0 | 성공 |
| `.\gradlew.bat :now-hr:now-hr-service-default:spotlessJavaCheck --console=plain` (재검사) | 0 | 성공 |

## 남은 위험·후속 항목

- **저장 대상 불일치:** Stage 2 `DefaultEventHistoryService`는 nullable인 `now_share_history.target_oid`에 `targetOid`가 null인 이력도 저장하지만, HR 메타 리스너 2개(`HrUserMetaEventListener`, `HrGroupMetaEventListener`)는 기존 조건에 따라 OID가 null이면 저장하지 않는다. 이번 단계에서는 각 경로의 기존 동작을 보존했으며, 통일 여부는 별도 결정 사항이다.
- 리스너 회귀 테스트: **미실행(사유: 격리 Spring 컨텍스트 미구축)**. 테스트를 새로 작성하지 않았으므로 리스너의 Spring `AFTER_COMMIT` 실행과 실제 이력 저장은 검증하지 않았다.
- 전체 스위트, GenTest, 관리자 서버 테스트, 운영 DDL 작업 및 Graphify 갱신: 승인 범위 밖으로 미실행.
