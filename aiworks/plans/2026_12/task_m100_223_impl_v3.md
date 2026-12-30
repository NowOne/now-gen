# 구현계획서 v3 — #223 수동 SSO 기대 JSON 완전 일치

github:NowOne/now-msa#223 · `m100` · `local/task223`.

[수행계획 v3](task_m100_223_v3.md)의 위임된 선택을 반영한다. [구현계획 v1](task_m100_223_impl.md)·[v2](task_m100_223_impl_v2.md)의 나머지 구현·검증·Stage 1~3·중단 규칙은 유지한다. 재개 확인은 2026-12-08 22:06:27 KST다.

## 1. 검증 방식

신규 수동 클래스 안의 package-private 검증 factory가 해당 경로 기대 JSON을 파싱하고 predicate를 반환한다. 기존 Gson의 `GsonBuilder.setStrictness(Strictness.STRICT)`·`JsonElement`·`JsonObject`를 사용하며 새 의존성은 추가하지 않는다. factory는 HTTP·키 준비 전에 호출한다. 단일 인용·따옴표 없는 키·후행 토큰도 거부한다.

기대 루트가 비어있지 않은 객체가 아니면 고정 오류로 실패한다. 실제 복호 문자열을 JSON 객체로 읽어 `JsonObject` 구조 동등성으로 완전 비교한다. 객체 순서·표현 공백만 무시한다. 타입·배열 내용·추가/누락 필드·다른 값은 거부한다. `success`나 임의 서버 필드의 의미를 코드가 새로 정의하지 않는다. parse 예외 cause도 원문 진단에 남기지 않는다.

경로별 기대 설정은 수행계획 v3 §2의 세 환경변수다. 기존 corpuid의 token 전용 설정·암호화 후 바깥 맵 전달·default exclude·수동 태스크/환경 이중 opt-in은 유지한다.

## 2. 무통신 회귀

기존 `MsgCryptoServiceTest.ssoManualGuardAndResponseContract`에 실제 검증 factory를 사용하는 다음 경계를 추가한다.

- 기대값 누락·공백·잘못된 JSON·null·배열·빈 객체는 실패하며 transport 호출은 0회다.
- 동일 객체와 키 순서·표현 공백만 다른 객체는 통과한다.
- 임의 맵, 필드 누락·추가, 오류 필드 추가, 값·타입 변경은 실패한다.
- HTTP 상태·본문·`enc_d_a`와 transport 오류 검사는 각 경계를 독립적으로 검증한다.

기대 fixture와 실제 응답을 JUnit 실패 메시지에 직접 전달하지 않는다. 기대 fixture는 합성 자료로만 정의한다. 실제 외부 연결은 수행하지 않는다.

## 3. 책임·범위

같은 작성자가 수동 클래스와 기존 MsgCryptoServiceTest만 보완한다. Orchestrator가 전체 Stage 1 diff와 변경 두 파일을 대조한 뒤 제한 Palantir 포맷·작업 그래프·계획의 Stage 1 정확한 선택 테스트를 실행한다.

허용 목록은 수행계획 v3 §5의 24경로다. 재개 후 100분·누적 30파일·6커밋 상한을 유지한다. 결과를 통과로 가정하지 않고 새 XML·직접 종료 코드로 확인한다. 실패·새 설계 필요 시 즉시 BLOCKED로 중단한다.
