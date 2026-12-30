# Stage 2 완료보고서 — #227 RSA JWKS 계약

> JWK 11개+JWT 회귀13개, 총24/24·포맷·Graphify 종료0과 독립 정적 대조를 확인했다. 이 보고서를 허용 소스·테스트와 함께 Stage 2 로컬 커밋에 포함한다.

- 실제 실행일: 2026-12-09 KST, GitHub NowOne/now-msa #227.
- 마일스톤: V1.0.0 / m100, 브랜치 `local/task227`.
- Stage 1 커밋: `3af80bde48c258312d43f5d0a658b5faa76efea2`.
- 상태: STAGE_REVIEW_PENDING / stage=2 / hold=NONE. 커밋 확인 후 사전 Batch 조건에 따라 완료 승인·Stage 3 전이를 기록한다.
- 승인: 수행계획 v1 §4의 Stage 1~3 사전 Batch 승인, 구현계획/소스/검증/Stage 커밋 승인 및 재개 승인.
- 선택 Skill: Hyper-Waterfall/WSM·Skill Router(STAGE_2, BUG_FIX/SECURITY/TEST/DOCUMENTATION, HIGH), Java 코딩 표준·verification-planning·Git/shell.

## 1. 범위와 책임

지정 `JwtKey.java`와 신규 `JwtKeyTest.java`의 두 파일만 전문 편집 세션에 위임했다. parse 이전 가변 복사·최종 불변화, 표준 keys 봉투·RSA unsigned 정수 표현, Builder/입력 합성·타입 오류·원인 보존을 승인된 D7~D9대로 구현한다.

외부 소비자의 레거시 배열 출력과 호환되지 않는 정정임을 문서화하며 getJwkList 목록 API·public/protected 시그니처·의존성·공통 crypto/cmm 코드는 유지한다. 부모가 실제 diff·관련 회귀·포맷/Graphify·보고·커밋을 소유한다.

## 2. 진입 근거·검증 계획

Stage 1의 테스트13/13·포맷/Graphify 종료0, 독립 정적 대조·허용 파일 검토 및 Stage 커밋 생성을 확인하고 자동 진입했다. 현재 HEAD는 위 Stage 1 커밋이다.

신규 JWK와 Stage 1 회귀의 정확한 두 FQCN을 함께 지정하고 dry-run 안전성 확인 뒤 `--rerun-tasks --offline`로 실행했다.

| 명령 | 종료 코드·결과 |
|---|---|
| `./gradlew.bat :now-cm:now-cm-token-jwt:spotlessJava --offline --console=plain` | 0, 포맷 준비. 출력이 있는 테스트 파일만 한정 반영했고 JwtKey는 clean 출력이 없어 원문 유지. 이후 실제 spotlessCheck로 두 파일 정합성 확인 |
| `./gradlew.bat :now-cm:now-cm-token-jwt:test --tests com.nowone.cm.token.jwt.JwtKeyTest --tests com.nowone.cm.token.jwt.JwtTokenGeneratorTest --dry-run --offline --console=plain` | 0, 생성/게시 태스크 없음 |
| 위 test 명령의 `--rerun-tasks --offline --console=plain` 실행 | 0, **24/24**, 실패/오류/skip 0 |
| `./gradlew.bat :now-cm:now-cm-token-jwt:spotlessCheck --offline --console=plain` | 0 |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | **0**, 44,241노드·106,761엣지·2,243커뮤니티. HTML 없음 |

로그: `build/reports/task227/stage2-format-preparation.log`, `stage2-test-dryrun.log`, `stage2-test.log`, `stage2-spotless.log`, `stage2-graphify.log`. XML은 다음 경로로 보존했다.

| XML(모두 `build/reports/task227/stage2-xml/` 아래) | timestamp(UTC) | SHA-256 |
|---|---|---|
| `TEST-com.nowone.cm.token.jwt.JwtKeyTest.xml` | 2026-12-08T15:50:40.902Z | `6B4E45BCDC37EFE8431A6A13456EDBEE687AD0DC42ED0EA77A0073EF62661CC4` |
| `TEST-com.nowone.cm.token.jwt.JwtTokenGeneratorTest.xml` | 2026-12-08T15:50:42.630Z | `0BEC9B6BB137A1469E8DE96D6E430202BB180847B0460F4FD869111BB8418DAD` |

타입 오류·원인 보존, Builder 독립성/중복 순서/metadata 우선, 빈 집합, 불변/외부 사본, RSA 정수의 고정 공개 바이트 벡터와 실제 합성 RSA2048 왕복을 확인했다. 독립 정적 검토에서도 승인된 D7~D9의 위반은 발견되지 않았다. 검토자는 명령을 실행하지 않았으며 부모가 실제 결과를 확인했다.

Graphify에는 SQL 파서 미설치 17파일·부분 구문 180파일·심볼 미추출 236파일과 커뮤니티 이름 변경 안내가 있다. 보조 그래프의 완전성/이름 최신성 한계이며 해당 의존성을 설치하거나 LLM labeling을 실행하지 않았다.

## 3. 제한

운영 키·서버·DB·외부 네트워크·소스 생성 테스트를 사용하지 않는다. 고정 합성 공개 파라미터는 인코딩 검증용이며 개인키 보유·서명 가능한 실제 운영 키로 주장하지 않는다.

검증 실패·범위 밖/새 설계·예산·파괴적 조작·외부 연동·사용자 변경 충돌이면 즉시 중단하며 미완료 Stage를 커밋하지 않는다. 최종 결과·통합·Issue 종료는 별도 승인 대상이다.

## 4. 완료·다음 단계

J02/J03의 공개 JWKS 경로는 승인 범위의 단위/계약 회귀에서 통과했다. 외부 라이브러리와의 실제 교차 파싱이나 레거시 배열 소비자의 전환은 검증하지 않았으며 배열 출력으로의 자동 폴백도 없다. 출력 의미의 호환성 변경은 수행계획 D7 승인에 근거한다.

허용 두 Java 파일과 이 보고서만 Stage 2 커밋에 포함한다. 최종 결과보고서·다른 모듈·Gradle/설정은 포함하지 않는다. 커밋 확인 후 기존 Stage 1~3 Batch 승인 범위의 Stage 3(payload 시간/provider·RS/PS 통합)로 자동 진입한다.
