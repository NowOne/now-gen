# #211 구현계획서 v2 — Stage 2 테스트 런타임 보완

- [수행계획 v2](task_m2_211_v2.md)와 [구현계획 v1](task_m2_211_impl.md)의 변경분이다. Stage 1의 결과와 승인 근거는 `abe0235ed`에 보존한다.
- 현재 `STAGE_IMPLEMENTING`(2) / `BLOCKED`. 문서 개정만 승인됐으며, 아래 변경과 남은 로컬 Stage 커밋은 미승인이다.

## 1. Stage 2 범위

1. 기준 커밋·작업 트리 및 승인 문서를 대조한다. `now-cm-webmvc/build.gradle`에 버전을 직접 명시하지 않고 `testRuntimeOnly 'ch.qos.logback:logback-classic'`을 추가한다. 운영 `runtimeClasspath` 또는 배포 설정에 새 선언을 추가하지 않는다.
2. 기존 BOM의 `logback-classic:1.5.38`이 `testRuntimeClasspath`에서 실패 없이 해석되는지 확인한다. `dependencyInsight`의 종료 코드뿐 아니라 출력에 해당 좌표가 실제로 선택되고 `FAILED`·`No dependencies matching`이 없음을 확인한다. 운영 `runtimeClasspath`의 동일 조회에서는 새 의존성이 없는 것을 확인한다.
3. [구현계획 v1 §2](task_m2_211_impl.md#2-단계와-증거)의 필터 테스트와 데코레이터 테스트를 작성한다. 요청 체인 안에서 실제 MDC 값을 검증하고, 정상·예외 뒤 정리 및 다음 요청 격리, 제출 컨텍스트 적용과 실행측 MDC 복원까지 검증한다. 테스트 실행 전후 상태는 각 테스트에서 정리하고 NOP 경고가 나타나면 성공으로 판정하지 않는다.
4. 두 새 테스트 클래스, Spotless, Graphify, EOL·허용 파일 검사가 통과한 뒤 Stage 2 로컬 커밋을 만든다. 개정 수행·구현계획과 todo를 함께 보존한다. 중단 보고 초안은 최종 보고를 작성할 때 기존 중단 근거를 보존하도록 남겨 두며 Stage 2 커밋에 넣지 않는다.

```powershell
.\gradlew.bat :now-cm:now-cm-webmvc:dependencyInsight --configuration testRuntimeClasspath --dependency ch.qos.logback:logback-classic --offline --console=plain
.\gradlew.bat :now-cm:now-cm-webmvc:dependencyInsight --configuration runtimeClasspath --dependency ch.qos.logback:logback-classic --offline --console=plain
.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest' --tests 'com.nowone.web.mvc.cm.ctx.CmRequestContextTaskDecoratorTest' :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain
```

## 2. Stage 3 및 중단 조건

- Stage 2 자동 승인 후에만 [구현계획 v1 §3](task_m2_211_impl.md#3-실행-명령과-통제)의 누적 모듈 빌드를 실행한다. 영향 태스크 `--dry-run`, 실제 테스트 XML 및 Gradle 로그, 줄바꿈·파일 범위·Graphify 증거를 대조한다.
- 좌표 또는 버전이 예상과 다르거나, provider가 운영 구성에 유입되거나, 오프라인 검증 실패·신규 테스트 실패·범위 밖 변경 필요성이 있으면 즉시 멈춘다. 다운로드·버전 변경·전역 로깅 설정은 자동 적용하지 않는다.
- 현재 게이트: **수행계획 v2와 남은 Stage 2~3의 Batch 범위 재승인**. 그 뒤 이 구현계획 v2·허용 파일 수정·단계별 로컬 커밋 승인을 별도로 확인한다. 최종 승인, merge·push 및 Issue 종료도 별도다.
