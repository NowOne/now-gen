# #208 구현계획서 v1 — 요청 본문 상한과 불필요한 세션 생성 개선

- [GitHub #208](https://github.com/NowOne/now-msa/issues/208) · `m2` (V1.0.0) · `HIGH` · `local/task208`.
- 기준: `4c32cfac489fe069e0aceaa7d281d1c56b3358c7`. [수행계획서 v1](task_m2_208.md) §4–5의 Stage 1~3 Batch 범위는 승인됐다. **구현계획·소스 수정·단계별 로컬 커밋은 별도 승인 대기 중이다.**
- 변경 파일은 수행계획 §5에 한정한다. 운영 환경, 서버 등록·설정, 공용 HTTP 계약, 의존성 버전은 변경하지 않는다.

## 1. Stage 1 — 요청 컨텍스트에서 기존 세션만 읽기

- `CmRequestContextFilter.doFilterInternal`에서 요청 ID를 먼저 생성하고 `getSession(false)`를 한 번만 호출한다. 기존 세션이 있으면 실제 ID와 회사·스키마 속성을 그대로 사용한다. 없으면 요청 ID를 추적용 `sessionId` 대체값으로 사용하고 기존 `NO_SCHEMA` 기본값을 적용한다. 이 값은 실제 세션의 ID나 권한 증명이 아니며 맨 처음 바인딩할 때의 요청 컨텍스트에만 적용한다.
- 제외 URL, 예외 전달, `ScopedValue` 스코프 종료와 기존 MDC 정리를 유지한다. 필터 이후 핸들러의 명시적 세션 생성과 후속 요청의 실제 세션 조회는 허용한다.
- `CmRequestContextFilterTest`: 세션 미생성, 존재하는 세션 속성 및 없는 스키마의 기본값, 후속 처리의 세션 생성과 다음 요청의 실제 ID, 제외 처리 및 예외에서의 정리를 검증한다. 컨텍스트와 MDC는 체인 안팎에서 관찰하고 Spring 서버는 기동하지 않는다.

## 2. Stage 2 — 원시 본문의 읽기 바이트 제한

| 경계 | 구현 계약 |
|---|---|
| POST·PUT·PATCH 선언 길이 | 기존 상한 MB 환산과 제한 범위, 조기 검사, `400`과 고정 본문을 유지한다. 그 외 메서드의 동작은 바꾸지 않는다. |
| MVC가 직접 읽는 동기 원시 본문 | `CmPayloadSizeLimitFilter` 내부의 비공개 요청·스트림 래퍼를 사용한다. 원시 스트림을 필요할 때만 열며 `getInputStream()`과 `getReader()`의 접근 및 수명 계약을 보존한다. Reader의 문자셋을 존중하되 상한은 디코딩 전 바이트를 기준으로 적용한다. |
| 읽기 경계 | 단일·벌크 읽기, 가능한 건너뛰기 등 표준 읽기 경로에 같은 한도를 적용한다. 정확히 상한인 본문은 읽을 수 있고, 상한을 초과하는 데이터는 소비자에 전달하지 않는다. 단순 조기 EOF로 정상 본문처럼 잘라서 반환하지 않는다. 바이트 카운터를 위해 전체 본문을 메모리에 복사하지 않는다. |
| 초과 처리 | 필터가 소유하는 제한 초과 오류만 `400`으로 처리한다. 일반 I/O·서블릿 예외는 이전 계약대로 전달하고, 이미 커밋된 응답 상태를 강제로 다시 쓰지 않는다. Spring 예외 처리기가 먼저 응답하는 경우에는 기존 오류 처리와 충돌하지 않도록 한다. |
| 폼·multipart·기존 암호 래퍼 | 선언 길이 검사는 유지하되 추가 원시 스트림 래퍼를 적용하지 않는다. 본문 또는 파라미터를 필터가 사전 소비하지 않는다. 암호화 필터 순서와 캐시된 본문 처리에는 손대지 않는다. |

`CmPayloadSizeLimitFilterTest`에서 선언 길이와 실제 읽기 상한을 독립적으로 확인한다. 모의 Servlet과 로컬 메모리 스트림만 사용하고, 상한 바로 아래·정확히 상한·상한 초과, 길이를 모르는 정상 읽기, 입력 스트림/Reader 및 건너뛰기, 대상 이외 메서드, 일반 I/O 예외 전달을 검증한다. 열거나 읽지 않은 본문까지 필터가 검사한다고 가정하지 않는다. 이미 커밋된 응답, 운영 비동기·논블로킹 I/O를 새로 지원하거나 전송 전체 입장 제한을 보장하는 작업은 아니다.

## 3. Stage 3 — 기존 배선·소비자 회귀

- 같은 테스트 클래스에서 폼 파라미터, multipart 파서 위임과 기존 암호화 요청 래퍼가 새 원시 스트림 제한에 재래핑되지 않는지 확인한다. 두 필터의 모의 체인으로 요청 컨텍스트와 초과 처리의 조합을 확인한다. 기존 crypto·쿠키 테스트 11건도 포함해 실행한다.
- 최종 보고서에 계층별 책임을 기록한다. 프록시는 전송 입장 정책, 컨테이너는 폼과 multipart 파싱 한도, 기존 암호화 래퍼는 자체 캐시 제한, 크기 필터는 선언 길이와 대상 원시 본문의 읽기 한도를 맡는다. `max-swallow-size`는 입장 허용량으로 기록하지 않는다.
- 원격 프록시, 실제 컨테이너·운영 업로드, 부하 측정, 배포 타임아웃은 미검증으로 기록한다. 운영 설정이나 다른 의존 모듈을 변경해야 한다면 자동 진행하지 않는다.

## 4. 검증·중단·커밋

| 시점 | 명령 및 증거 |
|---|---|
| 기준선 | `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain` 종료 `0`. 기존 테스트 11건, 실패·오류·건너뜀 각 `0`. |
| Stage 1 | `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest' --offline --console=plain`와 대상 `spotlessCheck`. |
| Stage 2 | `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmPayloadSizeLimitFilterTest' --offline --console=plain`와 대상 `spotlessCheck`. |
| Stage 3 | `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain`. 두 신규 테스트 클래스와 기존 테스트 11건을 포함한 전체 모듈 결과 XML을 검토한다. |
| 공통 | `git diff --check`, 승인 파일 목록 확인. 소스 변경 후 `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 실행 및 증거 기록. 생성 그래프는 커밋하지 않는다. |

Orchestrator가 실제 명령·종료 코드, XML 건수와 누적 변경을 확인한다. Stage별 변경과 결과 문서를 같은 로컬 커밋에 담는다. 신규 실패, 회귀, 허용 범위 이탈, 필수 검증 불가 또는 미결 설계 판단이 발생하면 해당 Stage를 커밋하지 않고 `BLOCKED`로 기록한다. Stage 단위로 되돌릴 수 있으나 실제 되돌림, 최종 승인·통합·Issue 종료는 별도 승인 범위다.
