# #329 Stage 3 — Studio 초안·게시·Revision 복원

선택 앱에 별도 Studio를 연결해 JSON 편집, 검증, 읽기 전용 업무 미리보기, 초안 저장, 게시, 이력 조회 및 이전 Revision 복원을 명시적인 작업으로 구분했다. 기존 관리자 API와 서버의 권한·낙관적 잠금·이력 저장 계약을 사용한다.

## 실제 격리 JAR 결과

- build/329/studio-root/m6.json 및 build/329/studio-compat/m6.json. 기존 M5/Stage 2 회귀와 실제 두 편집기 동시 편집 시험 PASS.
- 첫 편집기가 Revision 1을 게시한 뒤 두 편집기가 동일 Revision을 열었다. 첫 초안 저장으로 편집 Revision 2, 두 번째 초안은 REVISION_CONFLICT, 두 번째 입력 원문과 기존 게시본 Revision 1 유지. 첫 편집기의 명시적 게시로 Revision 3, 이력 1 복원으로 새 게시 Revision 4. 복원한 문서 제목·JSON 일치와 구 실행기 연구소 6명 조회 확인.
- 미리보기 실제 HR 조회 6명, 게시 API 호출 0 및 업무 mutation 0. 무권한 게시 HTTP 403, 게시본 유지. 지원하지 않는 5개 위젯 workspace는 신규 미리보기/게시 차단.
- 신규 3개 Vitest RED(Studio API 미구현) 이후 GREEN 3/3, 전체 76/76. typecheck/codegen, lint, format, 앱·라이브러리 빌드 및 독립 JS/TS 소비자 PASS. 최초 preview 어댑터 필수 콜백·Tree 초기 확장의 정적 검사 실패를 해결하고 동일 검사를 재실행했다.

## 실행기·저장 형식 호환성

| 문서/Revision | 구 실행기 | 신규 실행기·Studio | 쓰기 및 전환 판정 |
| --- | --- | --- | --- |
| 기존 HR 템플릿, #323 게시 2 및 상태 필드 없는 이력 1 | #323의 조회·이력 조회 근거 | Stage 1 스키마·고정 예제 검증 | 역사적 증거 범위는 조회, 신규 실행기 기본 전환 보류 |
| 실제 M6 HR 템플릿 게시 1·3·복원 4 | 복원 4 제목 및 연구소 6명 실행 | 실제 6명 미리보기, 초안 2, 충돌 보존, 과거 복원 | 관리자 권한·현재 Revision 일치 시 게시/복원, 403 거부 확인 |
| nowone.page/1 부서 바인딩 | 기존 변환 계약 | 사본 v2 변환 및 동일 관계 확인 | 원본 변경 없음, 구 실행기 실제 신규 저장 비교는 후속 검증 |
| nowone.page/2 단순 HR Tree/Grid | 기존 지원 계약 | 카탈로그 및 HR 미리보기 지원 규격 | 모델 대역 및 신규 문서 미리보기 검증은 Stage 4 |
| 업무 확장/5개 위젯 workspace | 기존 카탈로그 검증 | 실제 신규 Studio 호환성 검사 거부 | 게시·기본 실행기 전환 차단 |

복원은 서버가 이전 버전을 다시 확인하고 새 Revision을 기록하며, 미리보기는 업무 데이터를 변경하지 않는다. 다른 회사와 전문 업무의 전환은 해당 수락 조건 검증까지 보류한다.
- 전 도메인 stage quick/gate/boundaries/architecture PASS. 증거 aiworks/quiality/2026-12-18/hyper-waterfall/23-23-48_all/2026-12-19_00-07-36_stage/evidence.json.
