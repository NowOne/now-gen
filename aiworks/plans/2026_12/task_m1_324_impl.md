# #324 · M1 구현계획 v1

- 기준 커밋: 5d786c1a0c131ba90246ca6821da3757d3476f5c.
- 설계 기준: [M1 세부 기준](../../../docs/manual/webui/now-js-issues.md#issues-m1), [설계와 배포](../../../docs/architecture/now-js.md#page-loader).
- 단계 1은 JS의 JSDoc 계약을 유지하며 tsconfig에 TypeScript 소스·테스트를 포함하고 실제 TS 테스트 및 lint를 실행한다. 의도적 타입 실패와 동일 표본 응답을 확인한다.
- 단계 2는 필요한 기존 조회 표본 API만 공개하고 선언을 패키징한다. 타입과 런타임 경로를 소비자에서 검증한다. 내부 경로 차단 및 기존 Playground 진입을 재확인한다.
- 단계 3은 기존 `nowJsVite` 선택 표본의 계약을 보존하면서 신규 앱 출력과 Manifest를 분리하고 Gradle 생성 리소스를 연결한다. Context Path에서 실제 해시 CSS/JS 요청 및 기본 JAR 복귀(신규 앱 잔여 0, 기존 JS 해시 동일)를 확인한다.
- 변경 대상, RED/GREEN, 회귀 테스트의 실제 입력·관찰 결과와 실행 ID는 단계 보고서에 기록한다. 설계 결정·기존 라이브러리 버전 변경이 추가로 필요하면 범위/승인을 대조한다.
