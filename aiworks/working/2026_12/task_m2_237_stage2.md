# #237 Stage 2 — 공급자 계약·Microsoft 단일 tenant

- Issue #237 / V1.0.0(m2) / `local/task237` / BATCH.
- 사용자 `모든 승인. 마지막까지 진행해.`의 Stage 1~5 사전 승인 범위다.
- 이전 단계 커밋: `4628287e316ab99806ce60a7ffefa08833154021`.
- 현재 단계 소스·테스트·리뷰·정착 검증 완료, 로컬 단계 커밋 준비. 실제 해시는 성공 후 WSM/후속 보고에 기록한다.

## 변경·검토

- OAuth lane: raw JSON 공급자 ID 해석·정수 정밀도·선택 필드, Google 기본 프로필 URL·GitHub User-Agent·Facebook fields. 기존 endpoint/scope/site·LinkedIn 레거시 ID는 유지한다.
- Microsoft lane: 비파괴 tenant 치환·GUID/domain/common 계열 단일 검증 tenant 고정·issuer/tid/JWK issuer 결합 검증. 원격 주소는 신뢰 설정/discovery에서만 선택한다.
- Nimbus가 custom JWK issuer를 보존하지 않아 JWKS 원문을 신뢰 issuer로 제한한 뒤 기존 캐시/검증기에 전달한다. 키 누락/변형/불일치는 실패한다.
- Oracle MS 보안 리뷰에서 차단급 문제 없음.
- Oracle OAuth 리뷰가 built-in subclass의 기존 UserInfo 변환 override 호출 의미 누락을 지적했다. 같은 OAuth 담당자가 raw 필수 검증 후 기존 유효 sub 응답의 dynamic legacy 훅 호출을 복원했다. 부모가 실제 호출 경로와 회귀 XML/로그를 확인했다.
- 두 writer의 쓰기 범위를 분리했고, 모두 정착한 뒤에만 통합 검증/포맷을 실행했다. 최종 수정은 OAuth 2파일에 한정한다.

## 실행 증거

로그: `C:\Users\nowone\AppData\Local\Temp\opencode\sns-task237\stage2\`.

- 통합 compileTestJava·수정 11파일 한정 포맷·최초 3클래스 진단: 각각 종료 코드 0, 80건 failure/error/skip 0. 로그 `combined-*`.
- 최초 hook-fix dry-run은 `--tests` 옵션 위치 오류로 종료 코드 1(태스크 미실행), 수정한 dry-run은 종료 코드 0. 두 로그를 보존했다.
- 수정 2파일만 `spotlessJavaApply --init-script ...\hook-fix-format.gradle --offline --console=plain`: 종료 코드 0.
- 최종 정확한 핵심 명령:

```powershell
.\gradlew.bat :now-cm:now-cm-sns:test --tests com.nowone.cm.sns.service.abst.OidcTokenValidationTest --tests com.nowone.cm.sns.service.impl.MicrosoftOidcInitializationTest --tests com.nowone.cm.sns.service.impl.OauthProviderProfileTest :now-cm:now-cm-sns:spotlessCheck --offline --console=plain --rerun-tasks
```

종료 코드 **0**, `hook-fix-focused.log`에 실제 7개 태스크 실행 및 EXIT_CODE=0. XML은 OIDC **22**, Microsoft **25**, OAuth **45**, 합계 **92**건이며 failures/errors/skipped 모두 **0**이다. 부모가 모듈 XML 3개와 외부 로그 원문을 확인했다.

- `git diff --check`: 종료 코드 0.
- Graphify: Stage 1 최초 update는 종료 코드 0(44,835노드/107,506간선). HTML/wiki 부재를 부모 확인했다. SQL parser/부분 파싱 경고·문서 의미 미갱신 한계가 있다. Stage 2 정착 후 update는 별도 배경 실행 중이며 아직 성공으로 세지 않는다.
- Skill: Java standards·테스트 경계 설계·Oracle 읽기 리뷰·부모 증거/범위 확인.

## 남은 범위

전송 제한 시간 전체·키 회전/스냅샷 변경·Map 소유권·민감 로그는 Stage 3, 소비자·create-only 연결은 Stage 4다. 실제 공급자 앱 권한/로그인·API 수명·다중 tenant 및 분산 state는 이번 fixture 통과로 입증하지 않는다.
