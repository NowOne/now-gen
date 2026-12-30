# #156 Stage 2 — 무효화 실패 로그 최소화

- `m100` · `local/task156`. `remove` 실패 로그에는 작업과 예외 클래스명만 남긴다. 키, 예외 메시지, 예외 객체를 기록하지 않는다. 정상·실패 시 제어 흐름은 유지했다.
- 합성 키를 포함한 예외로 기존 로그 인자 불일치(종료 1)를 재현했다. 수정 후 회귀 테스트 1건과 `DefaultCmCacheTest` 10건이 통과했다.
- Spotless가 지적한 호출 배치 및 LF/CRLF 혼용을 각각 재승인 후 수정했다. 최종 명령은 `.\gradlew.bat --offline --console=plain :now-cm:now-cm-cache:test --rerun --tests com.nowone.cm.cache.abst.AbstractBaseCaffeineCacheLoggingTest --tests com.nowone.cm.cache.impl.DefaultCmCacheTest :now-cm:now-cm-cache:spotlessCheck`, 종료 0.
- 로그: `%LOCALAPPDATA%/Temp/opencode/task156-stage2-{red,green,spotless,retry,crlf}.log`. 실제 민감 키 또는 외부 서비스는 사용하지 않았다.
