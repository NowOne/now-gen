# [#259](https://github.com/NowOne/now-msa/issues/259) ArchUnit으로 모듈 의존 규칙과 예외 검증

[의존 규칙](../../../docs/manual/quality/am-architecture.md)에 AM 클래스와 Gradle 의존을 함께 적용했다. 최초 NO-SOURCE에서 실제 검사로 바뀌었다. 소스 정규식이 잘못 읽은 프로젝트 참조는 Gradle의 선언을 직접 조회해 해결했다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_259.md) → [독립 검증 FINAL 2차 PASS](../../working/2026_12/task_m4_259_verify.md) → 결과 기록

- local/task259 · 마일스톤 4 · 구현 c66a1d31b72eb2b2444771e7dcffd1f973f89b00
- :now-am:now-am-persistence-jpa:test --tests com.nowone.am.architecture.AmArchitectureTest :now-am:now-am-persistence-jpa:spotlessCheck. 1차 b5dea43d FAIL에서 타 모듈 변경을 캐시가 가릴 수 있었다. c66a1d31에서 재사용을 금지하고 2차에 --rerun 없이도 연속 두 번 330개 클래스와 기존 HR JPA 예외 1건을 검사했다. 매번 3건과 컴파일·Spotless가 통과했다.
- 업무 코드 구조 변경이 없어 Graphify 갱신은 생략했다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.
