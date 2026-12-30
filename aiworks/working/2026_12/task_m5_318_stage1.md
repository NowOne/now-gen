# #318 독립 Playground 검증

Node.js 24.24.0, pnpm 10.34.10, Vite 8.4.4, TypeScript 5.9.3, Vitest 4.1.12를 사용했다. 의존성과 Vite 산출물을 복사하지 않은 준비 폴더에서 동결 설치와 빌드가 성공했다. 작업 트리에서 타입 검사, 린트, 포맷, Vitest와 빌드가 통과했다.

Vitest는 표본 구현을 추가하기 전에 모듈 누락으로 실패했고, 구현 후 연구소 6명과 직무 코드 joboid05 1명 검증을 통과했다. 격리 복제에서 문자열 groupOid에 숫자를 전달하자 TS2345로 실패했다. 기대값을 6에서 5로 바꾼 Vitest도 실패했다. 원래 입력과 기대값으로 복구한 뒤 각각 종료 코드 0을 확인했다.

Chrome 159.0.8154.107에서 Spring Boot 없이 6명·1명 결과를 확인했다. CSS 변경 후 기존 문서 표식과 검색 결과가 유지되었다. 최종 단일 확인의 CSS 반영 시간은 771ms였다. 작업 트리의 build/task318-browser/dev.json과 dev-sample.png, build/task318-negative의 로그에 근거가 있다.
