# #329 Stage 1 — A2UI 문서 계약

공식 카탈로그와 고정 문서의 형식, 등록 동작, 관계와 참조를 확인하는 TypeScript 문서 검사기를 추가했다. v1 부서 Binding은 원본을 보존한 v2 사본으로 변환한다.

## 검증 근거

- 변경 전 동일 도구 Vitest 65/65, 전 도메인 qualityFull 1,128/1,128 PASS. 기준선 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-18_23-25-56_baseline/evidence.json.
- 초기 RED 4/4 신규 검증 API 미구현 확인. 테스트 상대 경로 오기로 실행 0건이었던 첫 시도는 RED에 포함하지 않았다. 경계 테스트에서는 잘못된 배치 역할이 통과하는 결함을 재현했다. 공식 61개 문서 회귀에서는 기존 위젯별 동작 맵이 거부되는 차이를 확인했다.
- GREEN 6/6, 61개 공식 템플릿과 고정 예제 3개, 중복·참조·미등록 동작·잘못된 관계·배치·직접 mutation 거부 및 v1 원본 보존. 전체 Vitest 71/71.
- 고정 Node 24.24.0/pnpm 10.34.10: typecheck/codegen, lint, format:check, test, build, test:consumer 모두 종료 0. CRLF 체크아웃 차이는 Git 내용 변경 없이 LF 작업본으로 해소했고 소비자 임시 폴더의 패키지 저장소 차이는 D: 오프라인 캐시를 사용해 해소했다.
- 공식 node scripts/export-a2ui-catalog.mjs --check 종료 0 및 기존 카탈로그 테스트 2/2 PASS.
- 실행기 연결 및 실제 JAR 검증은 Stage 2 이후 진행한다.
- 전 도메인 stage 품질 검사 quick, gate, boundaries, architecture 모두 PASS. 증거 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-18_23-36-27_stage/evidence.json.
