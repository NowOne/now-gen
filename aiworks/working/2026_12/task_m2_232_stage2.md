# #232 Stage 2 보고서 — Kakao OIDC 회귀 테스트
- Issue #232 / m2 / `local/task232` / HIGH.
- 기준: 수행계획·구현계획 v2. 현재 Stage 2 검증·리뷰 완료, 커밋 직전 스냅샷이며 `current_stage: PENDING`이다.
- 재개 승인: 직전 `graphify-out/**` 비HTML 생성·갱신·runtime cache/lock 정리, 계획 v2 반영 및 Stage 2~3 재개 요청에 대한 사용자 최종 명시 `승인`이다. v2 저장·범위·예산 검사 후 hold를 해제했다. v1 본문·SHA는 보존했다.
- v2 SHA-256: 수행 `d3a2702b9a432148664a8e24fb6f242cd6bf21de5d68e6eb8fbdfd64864c7c4c`, 구현 `b351154b72fdef67e69b20a5adf06b440d7a73df5aa9eeb0ee1b5ec58adc3fee`.
- 신규 파일: `now-cm/now-cm-sns/src/test/java/com/nowone/cm/sns/service/impl/KakaoOidcInitializationTest.java` (255행).
- 소스 SHA-256: `d052b17ba10b32f8444c97ce498b6a5c74e73cbd603bbb0ac3cd0548913c385c`.
- 생산코드·기존 테스트·공유 fixture·빌드·의존성 변경은 없다.
- 실제 8인자 생성자·loopback HTTP·RSA/JWKS로 basic/post의 생성 시 무요청, 최초 auth/callback, 캐시 재사용·지연 실패를 검증했다.
- 증거(E2): `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task232-stage2-mgmslvpr/`.
| 검증 | 실행 명령 | exit / 로그 |
|---|---|---|
| V3 | `./gradlew --offline :now-cm:now-cm-sns:compileTestJava` | 0 / E2 `V3.log` |
| V4 | `./gradlew --offline :now-cm:now-cm-sns:test --tests 'com.nowone.cm.sns.service.impl.KakaoOidcInitializationTest' --rerun-tasks` | 0 / E2 `V4.log` |
| V5 | `./gradlew --offline :now-cm:now-cm-sns:spotlessCheck` | 0 / E2 `V5.log` |
- E2 `format-command.txt`의 정확한 Palantir 명령은 신규 파일에만 적용됐으며 exit 0이다. 초기 classpath guard 실패와 정식 검증 결과는 구분한다.
- focused XML은 6건, failures/errors/skipped 0이다. suite 출력의 논리 ID 6개가 각각 1회 존재하며 testcase 순서로 메서드를 추정하지 않았다.
- V6: `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`, exit 0, 2026-12-10 13:17:46~13:18:33+0900.
- V6 근거: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task232-resume-40dm3cx6/V6.log`, `graphify-output-list.txt`. 45,088 nodes / 110,041 edges / 2,237 communities, 비HTML 3,343파일, HTML·잔존 lock 없음, Git ignore 유지.
- Graphify 추출 제한: SQL 11파일 미추출, 134파일 부분 추출 가능, 230파일 symbol 없음. 이를 완전 추출이나 테스트 실패로 해석하지 않았으며 의존성을 설치하지 않았다.
- Hyper-Waterfall·Skill Router·읽은 Java 규칙을 적용했다. Standards/Spec 독립 리뷰 결과를 수신하고 미해결 차단 지적이 없음을 확인했다. Standards hard 0·비차단 정보성 5, Spec 0이다. 원문은 최종 보고서에 보존한다.
- 기준선 138건은 Stage 1 보고서·부록을 참조한다. focused 6건과 합쳐 전체 모듈 통과 수로 주장하지 않는다.
- 예산은 원래 시작 11:29:58+0900부터 120분/30파일/6커밋, 만료 경계 13:29:58+0900이다. parent의 실제 커밋 직전 범위·예산 검사를 전제로 한다.
- Stage 2 커밋 해시는 생성 후 상태 문서·Git 이력에 기록한다. 커밋 전에는 자동 승인 완료나 Stage 3 진입을 기록하지 않는다.
- 커밋 후 모든 자동 진행 조건을 확인하면 v2 재개 승인 근거로 Stage 2를 자동 승인한다. 최종 결과·통합·Issue 승인은 별도다.
