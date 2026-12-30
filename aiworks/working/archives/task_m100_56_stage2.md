# 단계 완료 보고서 - Streaming 계약 및 동기 처리 동등성 Stage 2

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #56 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task56 |
| 대상 모듈 | now-cm-parser |
| 단계 | Stage 2 - BackpressurePublisher single dispatcher ordering/terminal/cancel 계약 |
| 상태 | 완료 |

## 2. 작업 내용

- `BackpressurePublisher`를 state monitor + **단일 signal dispatcher** 구조로 재작성했다.
  - state monitor는 demand/cancel/terminal 상태 전이, signal 예약, wait 해제만 수행하고, 외부 subscriber callback(`onNext`/`onError`/`onComplete`)은 단일 dispatcher(producer/run thread)를 통해 직렬 전달되며 callback은 lock 밖에서 호출된다.
- **신호 순서·단일성**:
  - onNext는 dispatcher가 예약·전달하므로, terminal(invalid/error/complete)은 이미 예약된 onNext가 모두 전달된 뒤에만 전달된다.
  - terminal 이후 추가 onNext/onComplete는 없다.
  - cancel이 signal 예약보다 먼저 linearize되면 무신호, invalid/terminal이 먼저 linearize되면 terminal exactly once.
  - callback 안에서 request/cancel을 재진입해도 deadlock이 없다.
- **invalid request**: `request(n<=0)`는 `terminalReserved`+`pendingError`로 예약하고, demand 대기 중인 producer를 즉시 깨워 종료시킨다. 반복된 invalid request·이후 요청은 종료 상태로 무시되어 `onError`가 정확히 한 번만 전달된다.
- **cancel**: cancel 후에는 어떤 신호도 보내지 않으며, cancel 후 request·invalid request는 무시된다.
- **cancel-race**: `onSubscribe` 단계에서 cancel되어 executor가 producer를 시작하기 전이면, `run()` 진입 직후 cancelled를 확인해 producer(parse/emitter) 작업을 건너뛰고 terminal 신호 없이 종료한다.
- `BackpressurePublisherTest` 13개를 구현했다.

## 3. 관련 파일

| 파일 | 내용 |
|---|---|
| `now-cm/now-cm-parser/.../parse/streaming/support/BackpressurePublisher.java` | single dispatcher, terminalReserved·pendingError, cancel-race skip 재작성 |
| `now-cm/now-cm-parser/src/test/java/com/nowone/cm/parser/parse/streaming/BackpressurePublisherTest.java` | backpressure·invalid once·cancel·terminal once·ordering·재진입 13개 |

## 4. 검증 결과

```bash
./gradlew :now-cm:now-cm-parser:test
```

결과: **성공**

- `request(1)`당 `onNext` 1회(backpressure).
- 반복 `request(0)`/`request(-1)` → `onError` 1회만.
- cancel before executor start → producer 미실행·무신호(spy producer).
- cancel 후 request/invalid → 무신호, terminal 후 cancel·invalid → 무신호.
- 정상 완료 `onComplete` 1회, producer 예외 `onError` 1회.
- blocking onNext 후 invalid → 예약된 onNext 전달 뒤 `onError`(ordering).
- blocking onNext/onError 중 동시 cancel·request가 차단되지 않음(재진입 deadlock 없음).

## 5. 승인 기록

본 작업은 사용자 사전 일괄 승인(사용자 지시 "모두승인. 마지막까지 완료")에 따라 진행되었다. Stage 2의 BackpressurePublisher 계약 보강 결과를 기록한다.

## 6. 다음 단계

Stage 3: ParentChild 동기·streaming session 위임과 identity 통일.

---

**작성일**: 2026-09-11

**작성자**: AI Agent

**상태**: 완료