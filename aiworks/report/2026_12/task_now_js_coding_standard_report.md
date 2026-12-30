# now-js JavaScript·TypeScript 코딩 표준 및 가독성 정리

작업지시자의 요청에 따라 JavaScript·TypeScript 전용 [코딩 표준](../../../docs/manual/webui/javascript-typescript-coding-standards.md)을 작성하고 전체 `now-js` 소스·테스트·예제·개발 설정에 적용했다. 독립적인 이슈 번호가 없는 Light MEDIUM 작업으로, 단일 패키지의 형식과 개발 검사 도구를 정리했다. 작업 기준 `62dadc627dfc4e355445f88a10e1fe2bb2688e1e`, 작업지시자 최종 승인 완료(2026-12-18 19:26 KST, “커밋”). 승인 범위는 검증된 변경의 로컬 커밋이다.

## 적용 내용

- 공백 4칸, 100자 기준, 작은따옴표 우선, 세미콜론과 중괄호를 적용했다. ESLint Stylistic 5.10.0으로 제어문 앞뒤, 선언 그룹, 반환·예외, 함수·클래스 메서드 경계의 빈 줄을 검사한다. 같은 객체의 초기화 과정과 연속 선언은 묶을 수 있도록 규칙을 구성했다.
- `pnpm format`은 ESLint 자동 수정 뒤 Prettier를 실행한다. 객체 메서드와 테스트의 역할 구역은 문맥에 맞게 직접 구분했다. GraphQL 생성 타입은 해당 파일의 Prettier 설정을 읽어 동일한 결과를 재현한다. 실행 의존성의 기존 버전은 유지했다.
- 패키지 AGENTS·README 및 설계·개발 매뉴얼에서 새 전용 코딩 표준을 연결했다.

## 검증 결과

| 검사 | 결과 |
| --- | --- |
| 변경 전 기준선 | 타입·린트·포맷·Vitest 49/49, 세 빌드와 독립 소비자 검사 PASS |
| 규칙 도입 검증 | 기존 559건의 빈 줄 및 중괄호 위반 확인 후 수정. JS/TS 각각 제어문·반환 예제 RED 4건 → GREEN 0건 |
| 최종 패키지 | `pnpm lint`, `pnpm format:check`, `pnpm typecheck`, `pnpm test`, `pnpm build`, `pnpm build:sample`, `pnpm test:consumer` PASS. Vitest 49/49, codegen check PASS |
| 반복 포맷 | 재실행 시 패키지 diff 동일, lint 및 format check 통과 |
| 의미 비교 | 설정과 생성기 변경을 제외한 JS/TS 파일 30개에서 구문 구조 일치. 비교 시 문자열 표기와 포맷 및 제어문 단일 문장 중괄호를 정규화했다. |
| 배포 자산 | #327 통합 JAR에 포함된 신규 앱의 JS/CSS와 기존 표본의 JS/CSS 4개 파일이 재빌드 결과와 바이트 단위로 일치. 라이브러리 공개 JS/TS 소비 검증 PASS |
| 잠금 파일·문서·그래프 | frozen lockfile offline 재설치 성공, 문서 검사 오류 0, Graphify 갱신 PASS(53,436 노드·133,534 간선) |

제품 동작 변경 없이 자동 가독성 기준을 도입했다. 빈 줄로 표현되는 모든 업무 의미를 도구가 판정할 수 있는 것은 아니므로, 선언과 초기화·테스트 준비와 검증·긴 객체 메서드 경계는 코딩 표준의 검토 기준과 함께 관리한다. 병합된 #327의 실제 앱·표본 배포 자산에 변화가 없음을 확인하여 별도의 관리자 JAR 재실행은 생략했다.
