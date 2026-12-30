# #207 구현계획서 v1 — REST 요청 암호 정책을 서버에서 강제

- 공식 이슈: [NowOne/now-msa#207](https://github.com/NowOne/now-msa/issues/207) · `m2` (V1.0.0) · `HIGH`.
- 작업: `local/task207` / `../wt/task207/now-msa`. 기준 커밋: `71f46f1a29c656e7c4eb8579a02fdd5fec9aacac`.
- [수행계획서 v1](task_m2_207.md) §4–5의 Stage 1~3은 Batch 범위로 승인됐다. **이 구현계획서와 소스 수정·단계별 로컬 커밋은 별도 승인 대기 중이다.**

## 1. 변경 지점과 계약

변경 대상은 `now-cm/now-cm-webmvc` 내부 REST 복호화 진입점 `AbstractHttpDataCryptoService.decryptParameter`다. 호출부인 `CmCryptoHttpFilter.doRestEncrypt`는 복호화가 반환된 뒤에만 요청 래퍼를 갱신하고 다음 체인을 호출한다. 이 순서와 기존 오류 전달 경로는 유지한다.

| 입력/경계 | 구현할 계약 |
|---|---|
| REST 선택값 없음 또는 공백 | 기존 `MsgDecrypt` 기본 정책과 같은 `ARIA_GCM_NOPAD`를 MVC에서 명시적으로 선택한다. |
| REST 선택값 있음 | 서버의 고정 목록 `ARIA_GCM_NOPAD`, `AES_GCM_NOPAD`와 일치하는 값만 허용한다. 목록 밖 값에 대해 키 번들을 만들거나 복호화를 시작하지 않고, 입력을 반향하지 않는 기존 `CRYPTO_ERROR` 계열 예외로 종료한다. |
| 인증 태그 및 별도 MAC | 승인 모드의 인증 태그 검증은 공용 암호 서비스에 그대로 맡긴다. 별도 MAC이 제출된 경우 기존 검증을 보존하되, 승인된 인증 암호 자체의 검증을 대체하지 않는다. |
| GraphQL / 비암호화 요청 | 운영 소스 및 API 계약은 변경하지 않는다. GraphQL은 현재 고정 AES-GCM 계약의 정상 요청·응답을 테스트로 확인한다. |

이 검증에서 실제 운영 키, 실제 요청 데이터, 운영 서비스는 사용하지 않는다. HTTP 상태 코드 재설계, 범용 암호 모듈 수정, TLS·인가 정책은 범위 밖이다.

## 2. Stage별 작업과 완료 기준

### Stage 1 — 정상 REST 호환성 기준 고정

- `AbstractHttpDataCryptoServiceTest`를 추가한다. 서비스는 기존 기본 구현, 요청은 모의 Servlet, 암호화는 현재 프로젝트 구현과 임시 키를 사용한다. 정상 입력은 `MsgEncrypt` 등의 기존 API로 만든다.
- 선택값이 없는 기존 기본 모드와 AES-GCM을 명시한 정상 입력이 원래 값을 반환하는지 검증한다. 실제 인증 암호를 사용하는 검증이므로 암호 서비스 자체를 모의 객체로 대체하지 않는다.
- 필요한 경우 모듈 `build.gradle`에만 기존 버전의 Servlet API를 테스트 런타임에 연결한다. 신규 라이브러리나 버전 변경은 없다.
- 저장소에서 확인 가능한 클라이언트와 미확인 외부 소비자를 구분해 기록한다. 정상 기준이 승인 범위에서 성립하지 않으면 Stage를 커밋하지 않고 `BLOCKED` 처리한다.

### Stage 2 — REST 서버 정책 구현

- `AbstractHttpDataCryptoService`에 비공개 정책 선택 로직을 두고 검증을 통과한 서버 선택값만 기존 빌더로 전달한다. 공통 암호 서비스와 공개 API 시그니처는 수정하지 않는다.
- 테스트에서 허용값과 기본값, 정책 밖 값의 일관된 거부, 인증 태그 검증, 별도 MAC이 제공된 경우의 기존 검증을 확인한다. 실패 검증은 정책 및 정상 방어 계약에 한정한다.
- Stage 1 정상 REST 계약이 유지되고 비승인 모드가 복호화에 전달되지 않아야 한다. 키 번들 및 기존 리소스 정리 코드는 유지한다.

### Stage 3 — GraphQL 회귀 및 최종 확인

- 같은 테스트 클래스에 현재 GraphQL AES-GCM 정상 왕복 회귀를 추가하되 운영 GraphQL 소스는 건드리지 않는다.
- 대상 모듈 전체 테스트·빌드·Spotless와 누적 diff를 확인한다. Stage 3 보고서와 최종 보고서에 전환 절차, 실제로 확인한 임시 키 계약, 운영 소비자 미검증 및 되돌릴 단위를 기록한다.
- 호환되지 않는 소비자는 서버의 승인 모드로 전환하고 로컬 계약을 검증해야 한다. 운영 일정을 단정하거나 호환성 때문에 정책을 임의로 완화하지 않는다.

## 3. 검증·보고·중단

| 시점 | 명령 및 증거 |
|---|---|
| 기준선 | Worktree에서 `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain` 종료 `0`, 24개 태스크 실행, `test NO-SOURCE`. 수행계획 §4 참조. |
| Stage 1·2 | `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest' --offline --console=plain`와 `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain`. 로그, 종료 코드, JUnit XML 건수·실패를 기록한다. |
| Stage 3 | `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain`. 모듈 전체 결과와 앞선 정상·정책·GraphQL 계약의 실패 0건을 확인한다. 작업 내용과 결과가 승인 목록에 한정되는지 Orchestrator가 대조한다. |
| 변경마다 | `git diff --check` 및 허용 파일 대조를 수행한다. 소스 변경 이후 Worktree에서 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .`를 실행하고 결과를 기록한다. 생성된 그래프 파일은 커밋하지 않는다. |

기존에 없던 테스트가 실제 실행되어야 하며 `NO-SOURCE`, 실패, 회귀 초과 또는 확인할 수 없는 필수 검증으로 자동 진행하지 않는다. 검증 실패나 §5 허용 파일 이탈을 발견하면 기존 완료 Stage만 유지하고, 미완료 Stage는 커밋하지 않은 채 `workflow.hold: BLOCKED`로 기록한다. 최종 승인·통합·Issue 종료는 별도다.

소스와 테스트 변경은 수행계획 §5의 목록에 한정한다. 각 Stage 결과 문서를 해당 변경과 함께 로컬 커밋하고, 마지막에는 최종 보고서와 todo 상태를 기록한다. 롤백 단위는 Stage 커밋이며 운영·외부 변경은 하지 않는다.
