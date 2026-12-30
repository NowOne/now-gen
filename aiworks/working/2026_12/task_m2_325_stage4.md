# #325 M2-04 단계 결과

기존 관리자 셸 언어 전환을 선택 앱에서 연결해 표시 문구만 갱신한다. 실제 연구소의 직무 필터, 선택 ID와 행 원문을 유지하고 진행 중 요청의 표시도 현재 언어에 맞게 바뀌는 것을 확인했다. 기존 화면의 언어 처리 및 원본 번들은 그대로 유지한다.

## 공통·HR 메시지 대조

| 기존 키 또는 신규 표본 키 | ko | en | 치환·원본 |
| --- | --- | --- | --- |
| common.button.search | 검색 | Search | 없음 |
| common.button.select | 선택 | Select | 없음 |
| domain.title.hrDeptUser | 부서 사용자 | Dept User | 없음 |
| domain.hrGroupUser.userName | 이름 | Name | 없음 |
| domain.hrGroupUser.jobOid | 직무 아이디 | jobOid | 원본 코드 |
| enums.hrGroupType.DEPT | 부서 | Department | DEPT 불변 |
| enums.hrGroupType.VG | 가상그룹 | Virtual Group | VG 불변 |
| error.name_required (기존 공통 키 참고) | {{name}}이 없습니다. {{name}}을 선택하세요. | No {{name}} selected. Please choose a {{name}}. | 양언어 name |
| hr.jobCode (표본) | 직무 코드 | Job code | 조회 조건 그대로 |
| hr.result (표본) | 조회 결과 {{count}}명 | Users found: {{count}} | 양언어 count |

기존 [공통 ko](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/message_ko.js)·[en](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/message_en.js), [HR ko](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/hr_message_ko.js)·[en](../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/locales/hr_message_en.js)를 대조했다. 기존 공통/HR 키의 사용 의미를 유지하고 표본 UI의 신규 키는 양쪽 언어에 정의한다. 미확인 키는 키/원본 코드로 표시하며 원본 업무값은 번역하지 않는다.

## 검증

- RED 모듈 누락 실패 후 21/21 GREEN. 고정 Node/pnpm, typecheck, lint, format:check, build, build:sample, test:consumer 전체 PASS.
- 최종 선택 JAR SHA256 `17564971472d2be3655ba80681c72d0d4153ceb366bd117097afaf1306245661`의 실제 앱 검사 `build/325/run-2907065006590330696/app.json`. 기존 공통/HR 키 ko/en 일치, 선택·필터·원문 모두 유지, 언어를 바꾼 조회 중 로딩 표시 유지, 역순 후 최신 1행만 표시.
- 같은 JAR의 외부 설정 없는 루프백 H2 `m2-check` 비test 프로필 직접 확인 `csrf.json`. 정상 헤더 HTTP 200·6행, 빈 목록 0행, 무헤더 HTTP 403 `CSRF_TOKEN_IS_INVALID`·데이터 없음. 기존 test 프로필에서는 #322 조건에 맞춰 세션·API 거부를 별도 검증했다.
- JAR 검사에서 #324 통합 앱 대비 기존 base 536개와 dist/js 4개, HR 템플릿 및 페이지 JS 해시 일치. 신규 앱 JS/CSS 2개 별도 포함.
- 문서 검사 및 Graphify 갱신 통과. 단계 품질 검사는 동일 기준선에서 실행한다.
