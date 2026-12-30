---
provider: github
project: NowOne/now-msa
issue: 232
milestone: m2
version: 2
risk: HIGH
status: IMPL_PLAN_APPROVED
---

# #232 구현계획 v2 — Kakao OIDC 생성·지연 초기화 회귀 테스트

## 1. 기준·승인 경계
- 기준 계약: [수행계획 v2](task_m2_232_v2.md)의 §3 수락 기준, §5 허용 파일, §6 V1~V6, §8 예산·중단·롤백 규칙을 그대로 따른다.
- 작업 브랜치·작업공간·기준 커밋은 수행계획 §1과 동일하다. 수행계획 v1 본문·버전은 변경하지 않는다.
- 사용자 명시 응답 `승인`으로 수행계획 v1 및 Stage 1~3 Batch 사전일괄 승인을 확인한 기존 근거를 보존한다.
- 구현계획 v1·소스 수정·검증·Stage별 로컬 커밋 승인도 보존한다. 현재 `implementation_plan`·`source_change`는 APPROVED다.
- Stage 1 완료, Stage 2 미완료·미커밋이다. 이번 최종 사용자 승인으로 Graphify 범위 확대·계획 v2 반영·남은 Stage 2~3 재개 승인을 확인했다.
- 승인 근거: 직전 `graphify-out/**` 범위 확대(HTML 제외), 계획 v2 반영 및 Stage 2~3 재개 요청에 대한 사용자 최종 명시 승인이다. 앞 타이포는 제외한다. 예산은 원래 시작 `2026-12-10T11:29:58+0900`, 만료 `2026-12-10T13:29:58+0900`을 유지하며 초기화·연장·대기시간 제외를 하지 않는다.
- 생산코드·기존 테스트·공유 fixture·빌드 설정·의존성은 변경하지 않는다. 필요성이 생기면 BLOCKED로 중단한다.

## 2. 변경 파일·실제 호출 경계
- 유일한 신규 Java 파일: `now-cm/now-cm-sns/src/test/java/com/nowone/cm/sns/service/impl/KakaoOidcInitializationTest.java`.
- package는 `com.nowone.cm.sns.service.impl`, 테스트 클래스는 `KakaoOidcInitializationTest`로 한다.
- 실제 `new KakaoOIDCSnsAuthService(clientId, clientSecret, issuerUrl, scope, redirectUrlPrefix, 7, kakaoClientSend, snsAuthOptions)`를 호출한다.
- 8인자 생성자에 로컬 issuer와 `basic`/`post`를 전달한다. 서비스 subclass·생성자 mocking·private reflection은 사용하지 않는다.
- 공개 API: `String getAuthUrl(String state, String nonce)`.
- 공개 callback API: `SnsUserInfo snsUserInfo(String code, String state, String nonce)`.
- 기본 외부 issuer를 사용하는 4인자 생성자와 6·7인자 생성자의 전수 조합은 수행계획대로 제외한다.

## 3. 테스트 사례·예상 식별자
각 메서드는 `String kakaoClientSend`를 받으며 `@ValueSource(strings = {"basic", "post"})`로 실행한다.
`@ParameterizedTest(name = "[{index}] mode={0}")`로 모드를 표시한다. 아래 ID는 클래스명 뒤에 붙이는 논리 ID다.

| 메서드 | 예상 논리 사례 ID |
|---|---|
| `constructsWithoutDiscoveryAndInitializesOnFirstAuthRequest` | `#constructsWithoutDiscoveryAndInitializesOnFirstAuthRequest[mode=basic]`, 동일 ID의 `mode=post` |
| `initializesOnFirstCallbackAndPreservesClientAuthentication` | `#initializesOnFirstCallbackAndPreservesClientAuthentication[mode=basic]`, 동일 ID의 `mode=post` |
| `defersDiscoveryFailureUntilFirstRequest` | `#defersDiscoveryFailureUntilFirstRequest[mode=basic]`, 동일 ID의 `mode=post` |

- 예상 신규 실행 사례는 6개이며 통과 수가 아니다. 실제 실행·결과는 XML로 확인한다.
- 첫 메서드: 생성 직후 discovery/token/JWKS 요청 모두 0건을 확인한다.
- 최초 `getAuthUrl` 후 discovery 1건, token/JWKS 0건을 확인한다.
- URL을 파싱해 로컬 authorization endpoint, client, scope, callback의 `/kakao`, state·nonce와 site `kakao`를 확인한다.
- 후속 `getAuthUrl`에 다른 state·nonce를 전달해 새 값 반영과 discovery 1건 유지를 확인한다.
- 둘째 메서드: 새 인스턴스에서 `getAuthUrl` 없이 첫 `snsUserInfo`를 호출한다.
- 서로 다른 fixture code로 callback을 두 번 호출하고 검증된 subject·site·선택 프로필 필드를 확인한다.
- 두 callback 후 discovery 1건·token 2건·JWKS 1건 및 두 토큰 요청 모두의 인증 방식을 확인한다.
- basic은 정확한 Basic 헤더와 본문의 client_secret 부재, post는 Basic 헤더 부재와 폼의 client_id/client_secret을 확인한다.
- state는 호출자가 관리하는 입력이다. 이 테스트를 서비스의 state 단회 소비 검증 증거로 해석하지 않는다.
- 셋째 메서드: discovery에 HTTP 200의 잘못된 metadata `{}`를 준비한다.
- 생성 시 요청 0건·생성 성공, 최초 `getAuthUrl`에서 `CmException`, discovery 1건·token/JWKS 0건을 확인한다.

## 4. 단일 파일 내부 fixture
- 테스트 파일 내부의 작은 `AutoCloseable` 로컬 HTTP fixture만 추가한다. 기존 `SnsTestServer`는 수정하지 않는다.
- `HttpServer`는 `127.0.0.1`의 동적 포트에 바인딩하고 각 사례가 독립 인스턴스를 소유한다.
- discovery·authorization·token·JWKS·callback URI는 모두 같은 로컬 origin으로 구성한다. 외부 redirect는 제공하지 않는다.
- discovery는 issuer, authorization/token endpoint, JWKS URI, code/public/RS256 및 basic/post 인증 metadata를 제공한다.
- 사례별 로컬 2048-bit RSA 키와 고정 kid를 생성한다. JWKS에는 공개키만 제공하며 개인키는 외부 전송·로그하지 않는다.
- token endpoint는 RS256 서명 ID Token과 가상 access token을 반환한다.
- claim은 로컬 issuer, 설정 client audience, 비어 있지 않은 sub, iat, 충분한 유효기간의 exp, 기대 nonce를 포함한다.
- 경로별 요청 수와 token 요청의 헤더·UTF-8 폼 본문을 thread-safe하게 기록한다. 단언은 테스트 스레드에서 수행한다.
- `SnsAuthOptions`는 connect/read 1000/2000ms와 RS256을 명시한다. 경과 시간의 좁은 경계값이나 sleep에 의존하지 않는다.
- try-with-resources로 서버를 닫고 별도 executor를 만들었다면 함께 종료한다. 전역 네트워크 설정·실계정·실제 비밀·DB는 사용하지 않는다.
- 명시 타입·객체명·상세 한국어 테스트 설명 및 기존 Palantir 포맷을 따른다.

## 5. Stage별 실행·허용 파일·커밋
아래 문서명은 수행계획 §5의 정확한 경로를 가리킨다. 승인된 문서의 최초 커밋 편입과 본문 변경은 구분한다.

| Stage | 허용 변경·산출물 | 검증·커밋 단위 |
|---|---|---|
| 1 | 수행/구현계획 승인본 최초 편입, todo·상태, `task_m2_232_stage1.md`; Java 변경 없음 | V1→V2→V5, 기준선 XML 요약·명령/exit·범위 검사 후 Stage 1 문서 커밋 |
| 2 | 신규 `KakaoOidcInitializationTest.java`, todo·상태, `task_m2_232_stage2.md`, 허용된 Graphify 산출물 및 v2 계획 2개 | V3→V4→V5 및 V6, 6사례 대응·범위 검사 후 테스트/Stage 2 보고 커밋 |
| 3 | todo·상태, `task_m2_232_stage3.md`; 테스트 재수정은 별도 판단 없이 중단 | V2→V5, 기준선 비교·독립 리뷰·범위 검사 후 Stage 3 보고 커밋 |

- 각 Stage에서 수행계획 §6의 diff·status 검사를 수행한다. 파일 허용 범위는 §5를 초과할 수 없다.
- Stage별 성공 커밋·검증·범위·예산 조건 충족 후 사전일괄 승인 출처를 기록하고 다음 Stage로 진행한다.
- Stage 3 승인 처리 후 `aiworks/report/2026_12/task_m2_232_report.md` 초안과 todo·상태를 별도 문서 커밋으로 남긴다.
- 기본 커밋은 Stage 3개와 최종 문서 1개다. 최종 보고 작성·커밋은 최종 결과 승인과 구분한다.
- 상태·Graphify의 Git ignore를 유지한다. 강제 추가하지 않으며 검증 부산물도 커밋하지 않는다.
- `graphify-out/**`의 HTML 생성·갱신은 금지한다. 비HTML Graphify 산출물 생성·갱신 및 실행 중 생성한 cache/lock 정리를 허용하며 Git ignore와 커밋 제외를 유지한다.

## 6. XML·검증 증거·중단
- V1~V6의 정확한 명령과 XML 위치는 수행계획 §6을 재사용한다. Stage 1 V1/V2/V5 및 Stage 2 V3/V4/V5 실행 근거는 보존하고 V6·남은 Stage 2~3을 재개한다. 과거 수치를 기준선으로 복사하지 않는다.
- Stage 1에서 기존 클래스별 tests/failures/errors/skipped와 모든 `(classname, testcase name)` 목록을 보고서에 보존한다.
- Stage 2에서 실제 XML 식별자·표시명·인자 순서를 §3의 논리 ID에 대응시킨다. XML 이름의 렌더링 형식을 추정하지 않는다.
- Stage 3 전체 실행에서도 동일 대응을 확인한다. 기존 사례 누락·skip 증가 0, 신규 사례 전부 실행·통과, failures/errors 0을 요구한다.
- 대상 실행과 전체 실행의 같은 사례는 고유 테스트 수에 중복 합산하지 않는다. 각 실행 명령·exit·보고서 경로를 함께 기록한다.
- V1~V5 등 필수 검증 실패는 즉시 BLOCKED다. 기준선 실패·누락 의존성·GenTest/예상 밖 task도 우회하지 않는다.
- V6의 도구 사용 불가·실행 실패만은 AGENTS와 수행계획의 직접 탐색 대체 규칙을 적용한다. 실패 원인·대체 검토·미갱신 범위를 명시하고 통과로 기록하지 않는다.
- Graphify의 추가 네트워크·HTML·승인된 `graphify-out/**` 밖 출력·파일 변경이 필요하면 대체안을 임의 적용하지 않고 BLOCKED로 중단한다.
- Stage 1 진입부터 120분/30파일/6커밋, Graphify 파일 수 제외, 미완료 Stage 미커밋 및 승인 후 역순 revert 규칙을 그대로 따른다.

## 7. Skill·다음 승인 요청
- Hyper-Waterfall·Skill Router·java-coding-standards의 이미 읽은 규칙을 적용해 설계했다.
- tdd·diagnosing-bugs·code-review는 실행 환경에 노출된 설치 Skill이다. 이번 설계에서는 실행하지 않았으며 승인된 후속 단계에서 필요 시 적용한다.
- Stage 1은 완료했고 Stage 2는 미완료·미커밋이다. 기존 V3/V4/V5 검증 근거를 보존하며 소스 변경 없이 재개한다. 저장된 문서의 형식·상태·범위는 별도로 검증한다.
- **이번 최종 사용자 승인으로 Graphify 범위 확대(HTML 제외), 계획 v2 반영 및 남은 Stage 2~3 재개 승인을 확인했다.**
- `total_stages: 3`을 유지하며 Stage 2에서 재개한다. 최종 결과 승인·통합·push·Issue 종료는 별도다.
