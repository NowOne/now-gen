# #279 2단계 — 플랫폼, 회사와 계정 유형의 비밀번호 정책

- m5, local/task279. 최초 승인 범위 일치, TDD 및 Java 규칙 적용.
- 기존 초기 설정의 길이 10~30, 소문자·숫자·특수문자 각 1개, 같은 문자 3연속 거부를 플랫폼 제약으로 적용한다.
- 회사 설정과 대상 계정의 `.standalone`(명시적 HR 미연결) 또는 `.hr-linked`(다른 계정) 설정을 함께 검증한다. 요청 회사와 대상 회사가 다르면 거부한다.
- RED: companyCannotReducePlatformMinimumLength 1건 실패(예외 없이 저장 경로 진행).
- GREEN: DefaultPasswordInterServiceValidationTest 9건 PASS. 플랫폼 경계와 문자 구성, 하위 완화, 계정 유형, 사용자 변경과 회사 격리를 확인했다.
- 품질 now-inter,now-login quick/gate/boundaries PASS. 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-48-05_now-login_now-inter/2026-12-18_17-54-27_stage/evidence.json`.
- 다음 단계: 자동 초기화 생성 결과가 강화 정책을 만족하도록 생성기와 검증 경로를 결합한다.
