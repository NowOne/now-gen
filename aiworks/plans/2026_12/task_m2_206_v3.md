---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_206_v3.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v3 — #206 Stage 1 테스트 공급자 정합성

[v1](task_m2_206.md)과 [v2](task_m2_206_v2.md)의 변경분이다. [2차 중단 보고서](../../report/2026_12/task_m2_206_report_v2.md)의 소스 근거에 따라 정상 복원 테스트에만 기존 관리자 서버와 동일한 GCM 지원 공급자를 사용한다. 운영 소스, 암호화 정책 및 합격 기준을 바꾸지 않는다.

## 5. 허용 파일 목록

- v1 §5와 v2 §5의 목록을 유지한다.
- Stage 1의 기존 허용 파일 `now-cm/now-cm-web/build.gradle`에 기존 모듈 `:now-cm:now-cm-crypto-bc`를 **`testImplementation`으로만** 추가할 수 있다. v2의 SLF4J `testRuntimeOnly` 선언을 보존한다. 새 운영 의존성 또는 버전 변경은 금지한다.
- 기존 허용 테스트 `now-cm/now-cm-web/src/test/java/com/nowone/web/cm/service/WebScriptCryptoContractTest.java`의 실제 공급자 픽스처를 관리자 서버와 동일한 `BouncyCastleCryptoService`로 바꿀 수 있다. 기존 단언·테스트 수는 유지한다. 이 차수의 재개 작업에서는 이미 작성된 운영 Java 코드를 추가 수정하지 않는다.
- 관리 문서로 이 수행계획서, `aiworks/plans/2026_12/task_m2_206_impl_v3.md`, `aiworks/report/2026_12/task_m2_206_report_v3.md`를 추가한다. 기존 중단 보고서 두 건은 보존한다.

## 재개 조건

v3와 Stage 1~4 범위를 명시적으로 승인받은 뒤 재개한다. 남은 Batch 예산은 초기화하지 않는다. Stage 1 검증 실패 시 기존과 같이 즉시 중단한다. 최종 결과·통합·push·Issue 종료는 별도 승인 대상이다.
