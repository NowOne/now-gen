# #156 구현계획 v1 — 캐시 무효화 실패 로그 정리

- `m100` · `local/task156` · [수행계획 v1](task_m100_156.md)
- 수행계획과 Stage 1~3 Batch 범위는 승인됐다. 이 구현계획, 소스 변경 및 단계 커밋은 별도 승인 대기다.
- 기본안은 운영·테스트 의존성 변경 없이 기존 Mockito로 SLF4J 호출을 관찰하는 것이다. 캐시 API, L2, AM 및 나머지 로그는 변경하지 않는다.

## Stage 1 — 기준선과 안전한 태스크 확인

오프라인 `build --dry-run`으로 테스트·포맷 작업과 소스 생성 제외를 확인한 뒤 모듈 기준선 빌드를 실행한다. 종료 코드, 검증 로그, XML 테스트 수를 보고한다. 기준선 실패는 Batch 중단으로 처리한다.

## Stage 2 — 로그 회귀 테스트와 최소 수정

`AbstractBaseCaffeineCacheLoggingTest`에서 기존 Mockito의 정적 목을 제한된 범위로 사용하여 `LoggerFactory.getLogger`가 관찰 가능한 `Logger`를 반환하게 한다. 테스트용 `AbstractBaseCaffeineCache`가 제어 가능한 Caffeine `Cache`를 사용하도록 하고, `invalidate`가 합성 키를 포함한 메시지로 실패하게 만든다. 공개 `remove`를 호출해 예외가 외부로 전파되지 않고 로그에 일반 메시지와 예외 클래스명만 전달되는지 검증한다. 실패 로그에 원본 예외 객체 또는 키를 넘긴 다른 호출도 없어야 한다. 정상 삭제는 기존 `DefaultCmCacheTest`로 확인한다.

`AbstractBaseCaffeineCache.remove`의 실패 로그에만 `e.getClass().getSimpleName()`을 남긴다. 키, 예외 원문 메시지, 예외 객체는 넘기지 않으며 다른 로그와 분기·호출 순서는 유지한다. 모듈 밖 설정이나 의존성 수정이 필요해지면 중단한다.

## Stage 3 — 모듈 검증 및 보고

모듈 전체 테스트·포맷·패키징을 검증하고 Graphify를 HTML 없이 갱신한다. 명령 종료 코드, XML의 실행·실패·건너뜀 수, 범위 검증, 미검증 운영 환경을 최종 보고서에 기록한다. 검증을 통과한 단계만 수행계획 §5에 지정된 경로로 커밋한다.

## 실행 명령 및 중단

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:build --dry-run
.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:build
.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:test --tests com.nowone.cm.cache.abst.AbstractBaseCaffeineCacheLoggingTest --tests com.nowone.cm.cache.impl.DefaultCmCacheTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:spotlessCheck
.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:build --rerun-tasks
git diff --check
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .
```

- 기준선·선택 테스트·최종 빌드는 각 단계에서 새 증거를 채집한다. 모든 단계 완료 검증은 종료 0을 요구하며, 최종 테스트는 기준선 건수와 신규 테스트를 실제 실행하고 실패·오류·건너뜀 0을 요구한다.
- 공유 DB·외부 서비스·소스 생성 실행은 허용하지 않는다. Graphify 산출물은 커밋하지 않는다. 범위 이탈이나 검증 실패는 `BLOCKED`로 기록하고 미완료 단계는 커밋하지 않는다.
