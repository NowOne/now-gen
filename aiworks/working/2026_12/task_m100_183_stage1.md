# Stage 1 검증 보고서 — 요청 컨텍스트 계약

- GitHub: [NowOne/now-msa #183](https://github.com/NowOne/now-msa/issues/183) · 마일스톤: `m100` · 브랜치: `local/task183` · 기준 커밋: `cceac5a98`
- Stage 1·2 구현 승인 범위 중 Stage 1이다. Java 및 JUnit 코드는 `java-coding-standards`를 따르며, 단계별 커밋은 오케스트레이터가 수행한다.

## 결정 및 변경 파일

| 결정 | 구현 지점 |
| --- | --- |
| D2: 요청 단위 순번을 1부터 발급 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/context/CmRequestContext.java:13,47–54` — 인스턴스별 `AtomicInteger`와 `nextRequestSeq()`를 추가했다. 기존 필드·생성자·동작은 변경하지 않았다. |
| D1·D3: 미바인딩 상태에서도 이력 저장에 필요한 식별자 제공 | `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/context/CmScopedHelper.java:9–13,23–32` — DB `NOT NULL` 제약을 위한 `NO-SESSION`과 `NO-REQUEST`를 선언했다. `ctxOrSystem()`은 바인딩된 인스턴스를 그대로 반환하며, 없으면 호출마다 새 합성 컨텍스트를 반환한다. 합성 컨텍스트를 바인딩하거나 공유하지 않으므로 각 호출의 첫 이력 순번은 1이다. |
| 컨텍스트 계약 회귀 검증 | `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/context/CmRequestContextTest.java:16–56` — 순번 `1, 2, 3`, 동일 스레드의 바인딩 인스턴스 유지, 미바인딩 시 합성 식별자, 합성 인스턴스 간 독립적인 첫 순번을 검증하는 4건을 추가했다. |

위 Java 3개 파일과 본 보고서(`aiworks/working/2026_12/task_m100_183_stage1.md`)가 Stage 1 변경 범위다. D4는 Stage 2의 소비 경계에서 적용한다.

## 검증

| 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-cmm:test --console=plain` | 0 | JUnit 실행 114, 성공 114, 실패 0, 오류 0, 건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-cmm:spotlessJavaCheck --console=plain` (최초) | 1 | JUnit 해당 없음. Stage 1 변경 Java 파일 3개의 줄바꿈 형식 불일치 |
| `.\gradlew.bat :now-cm:now-cm-cmm:spotlessApply --console=plain` | 0 | JUnit 해당 없음. 위반이 확인된 모듈에만 적용 |
| `.\gradlew.bat :now-cm:now-cm-cmm:spotlessJavaCheck --console=plain` (재검사) | 0 | JUnit 해당 없음. 포맷 검사 통과 |

건수는 `now-cm/now-cm-cmm/build/test-results/test/TEST-*.xml` 기준이며, `CmRequestContextTest`는 기존 6건과 신규 4건을 합해 10건이 실행됐다.

## 한계 및 다음 단계 진입 조건

- 합성 식별자는 실제 요청·세션을 식별하지 않으며, 미바인딩 이벤트끼리의 요청 내 순서를 표현하지 않는다. 기존 `ctx()`의 미바인딩 반환값은 여전히 `null`이다.
- 전체 스위트, GenTest, 관리자 서버, DB 및 트랜잭션 통합 검증은 승인 범위 밖으로 실행하지 않았다. 허용 범위 밖 파일을 생성·수정하는 Graphify 갱신도 실행하지 않았다.
- Stage 1 테스트·최종 포맷 검사 통과와 허용 파일 범위를 확인한 뒤 단계 커밋을 남긴다. Stage 2에서는 이 계약을 이력 저장 경계에 연결하고 `targetType` 누락 처리와 기존 직렬화 동작을 검증한다. 커밋 및 단계 판정은 오케스트레이터 담당이다.
