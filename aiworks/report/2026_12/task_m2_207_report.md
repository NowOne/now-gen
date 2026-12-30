# #207 중단 기록 — Stage 1

**중단 사유:** 기본 REST 모드인 ARIA-GCM의 정상 왕복에는 저장소의 `now-cm-crypto-bc` 모듈이 필요하다. `now-cm-webmvc`의 현 클래스패스에는 해당 구현이 없고, 승인된 수행·구현계획 v1은 테스트 의존성 변경을 기존 Servlet API 연결로 제한한다. 승인 범위를 벗어나거나 수락 조건을 생략하지 않고 Stage 1에서 중단했다.

- GitHub #207 · `m2` · `local/task207` · `STAGE_IMPLEMENTING / BLOCKED`
- `now-cm/now-cm-crypto-bc/src/main/java/com/nowone/cm/crypto/service/impl/BouncyCastleCryptoService.java:56`과 대상 모듈 `build.gradle:24–34`에서 구현 위치 및 직접 의존성을 확인했다. Stage 분석에서 전이 의존성에도 해당 모듈이 없음을 확인했다. 운영 경로는 변경하지 않았다.
- 요청 결정: 대상 모듈 `build.gradle`에 기존 `:now-cm:now-cm-crypto-bc`의 `testImplementation` 연결을 허용할지 승인한다. 의존성 버전, 운영 클래스패스, 암호 모듈 코드의 변경은 제안하지 않는다.
- 기준 빌드는 종료 `0`(`test NO-SOURCE`). 이번 Stage에서 오프라인 테스트·Spotless·Graphify는 미실행이며 종료 코드·테스트 XML이 없다.
- 완료·자동 승인된 Stage: 없음. Stage 소스·테스트·설정 수정 및 커밋: 없음. Stage 2~3, 통합 및 Issue 조작은 미실행.
