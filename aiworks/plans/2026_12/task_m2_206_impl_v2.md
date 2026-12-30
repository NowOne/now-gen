# 구현계획서 v2 — #206 Stage 1 재개 조건

[구현계획서 v1](task_m2_206_impl.md)에 대한 변경분이다. [수행계획서 v2](task_m2_206_v2.md) §5 외의 변경 범위, 테스트 클래스, 단계 순서와 회귀 기준선은 유지한다. 승인 전 `hold: BLOCKED`를 유지한다.

1. 현재 미커밋 Stage 1 소스·테스트를 보존한다. `now-cm/now-cm-web/build.gradle`의 의존성 블록에 기존 프로젝트 속성 `slf4jVersion`을 참조하는 `slf4j-api`를 `testRuntimeOnly`로 추가한다. 다른 모듈 및 운영 스코프는 수정하지 않는다.
2. 기존 Stage 1 집중 명령을 변경 없이 다시 실행한다.

   ```powershell
   ./gradlew.bat --offline --console=plain :now-cm:now-cm-web:test --tests com.nowone.web.cm.service.WebScriptCryptoContractTest :now-cm:now-cm-web:spotlessJavaCheck
   ```

3. 종료 코드 0, 테스트 XML 7건·실패/오류/건너뜀 0건, Spotless 통과 및 허용 경로만 변경됐음을 확인한다. 통과하면 Stage 1 완료보고서와 범위 내 로컬 커밋을 만들고 Stage 2로 진입한다. 실패 시 재수정하거나 커밋하지 않고 다시 중단한다.
4. Stage 2~4는 v1 순서와 조건을 유지한다. 결과보고서는 중단 보고서를 보존하고 `_report_v2.md`에 기록한다.

요청: 수행계획서 v2와 구현계획서 v2, 위 테스트 런타임 변경 및 계획된 로컬 커밋, Stage 1~4 Batch 실행 범위 승인.
