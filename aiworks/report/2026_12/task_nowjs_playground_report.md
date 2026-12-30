# now-js 운영 번들과 Playground 분리

운영 앱과 SPA, 라이브러리에서 표본을 제외했다. `createSampleSource`를 패키지에서 가져오던 소비자는 자체 데이터 소스를 제공해야 한다. 저장소의 [소비 예제](../../../now-ui/now-js/examples/consumer.ts)는 [로컬 표본](../../../now-ui/now-js/examples/playground/sample-source.js)을 사용한다. 공개 타입과 CSS 경로는 유지했다.

## 변경과 확인

- [구조 검사](../../../now-ui/now-js/test/helpers/structure.mjs)는 변경 전 루트에 있던 화면과 표본 파일 때문에 실패했다. 변경 후 `src` 루트에는 `main.ts`, `app.ts`, `index.ts`만 남았다.
- [공통 페이지 초기화](../../../now-ui/now-js/src/application/page.js)를 분리했다. [Vite 설정](../../../now-ui/now-js/vite.config.js)은 예제 모듈을 운영 번들에 넣으면 빌드를 중단한다. 메모리에서 앱과 SPA에 Playground import를 주입해 양쪽 모두 거부되는 것을 확인했다.
- Node 24.24.0, pnpm 10.34.10에서 `pnpm typecheck`, `pnpm lint`, `pnpm format:check`, `pnpm test`가 통과했다. 테스트 30개 파일의 177건이 성공했다. `pnpm test:consumer`로 오프라인 새 설치와 JS·TS 소비, 내부 경로와 잘못된 타입 거부를 확인했다.
- 저장소 루트에서 `node scripts/test/nowjs-spa-build.cjs`로 빌드별 출력 격리를 확인했다. `node scripts/test/nowjs-spa-dev.cjs`에서 SPA 스타일 교체 후 선택과 조회 결과가 유지됐다. Chrome에서 Playground와 개발 앱의 연구소 조회가 각각 6행이었다.
- `gradlew.bat --offline :now-cm:now-cm-webui:jar`를 기본, `-PnowJsVite=true`, `-PnowJsApp=true -PnowJsSpa=true`로 실행했다. 표본 설정에서만 고정 데이터가 검출됐다. 운영 JAR의 JavaScript 21개는 앱·SPA 산출물과 일치했다. `python -B scripts/check-docs.py`에서 오류가 없었다.

## 검증과 승인

공개 API 변경으로 위험도는 HIGH다. 작업지시자의 직접 정리 요청에 따라 `local/devel`에서 수행했다. 기준 커밋 `edba46589` 대비 보고서 작성 전 후보 트리 `bc8d2a53d787f2cdd8196043fb65b4f39229e99f`의 독립 검증 결과는 PASS다. 복구 시에는 진입점, 예제, 빌드 설정과 소비자를 같은 기준으로 함께 복원한다. 최종 승인 대기 중이며 커밋과 원격 반영은 하지 않았다.
