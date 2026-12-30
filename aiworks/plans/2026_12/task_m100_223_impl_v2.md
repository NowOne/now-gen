# 구현계획서 v2 — #223 token 회사 식별자 설정 보완

- Issue: github:NowOne/now-msa#223 · `m100` · `local/task223`.
- 근거: [수행계획 v2](task_m100_223_v2.md), [구현계획 v1](task_m100_223_impl.md), [중단 결과보고 §4](../../report/2026_12/task_m100_223_report.md).
- 사용자 “승인”으로 환경 설정 변경·계획 개정·Stage 1~3 Batch 재개를 확인했다. 재개 시각 2026-12-08 21:49:48 KST.

## 1. v1에서 달라지는 부분만

`MsgCryptoSsoManualIntegrationTest.test_tokenByCode`는 기존 코드·키·client 설정과 별도로 `NOW_CRYPTO_SSO_CORP_ID`를 요구한다. 누락 시 키 준비·HTTP 생성·transport 호출 전에 고정 설명으로 실패한다.

실제 token 요청을 구성하는 경로에서 메시지를 암호화한 다음 `encrypted.put(CmParam.CORP_ID, 설정값)`을 수행한다. 요청 필드는 `corpuid`이며 암호화 내부 data나 client ID를 대체하지 않는다. 로그인·checktoken에는 새 필드를 추가하지 않는다.

기존 `MsgCryptoServiceTest.ssoManualGuardAndResponseContract`는 누락 설정 시 transport 0회, 설정된 token 요청에서 `corpuid`가 바깥 요청 맵에 보존되는지 검사한다. 검사 대상이 직접 구성한 가짜 맵이 아니라 실제 요청 구성 경로가 되도록 테스트 내부 helper와 fake transport를 활용한다. 실제 외부 연결은 실행하지 않는다.

## 2. 나머지 설계·순서 유지

v1의 Stage 1~3, 9클래스 58계약 기준선, 단계별 정확한 선택자, 소스·버퍼 소유권, fixture 원인 분류 전 보존, 코드 리뷰·제한 포맷·검증·Stage 커밋·최종 보고·강제 중단 조건은 변경하지 않는다.

수동 검사를 작성하는 과정에서 반환된 배열을 소유 객체 정리 후 재사용하지 않도록 확인한다. 필요한 사본은 소유 객체 정리 전에 확보하고 성공·실패 모두 정리한다. 기존 프로덕션 API나 fixture는 바꾸지 않는다.

## 3. 범위·검증 책임

새 소스 경로는 추가하지 않는다. 이번 보완 쓰기는 기존 두 테스트 파일만 담당 작성자가 수행하며 문서·WSM은 Orchestrator가 작성한다. 모든 작성자 완료를 대조한 뒤 Orchestrator가 Stage 1 지정 검증을 실행한다. 결과와 실제 XML·명령·직접 종료 코드를 기록한다.

파일 허용 목록은 수행계획 v2 §5의 22경로다. 예산은 재개 후 110분·누적 30파일·누적 6커밋이다. 최종 결과·최종 문서 커밋·통합·Issue 종료는 별도 승인이다.
