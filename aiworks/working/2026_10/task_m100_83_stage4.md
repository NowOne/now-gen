# #83 단계 4 구현 보고서

## 구현

- 게시판·분류는 실제 등록된 `WubtreeInfo`와 `cmTree` fragment로 전환했다. 부모 이동은 도메인 명령으로 제공하며 일반 드래그 이동은 막았다.
- 콘텐츠-게시판·콘텐츠-분류 화면은 콘텐츠 선택 Grid, 대상 Tree, 연결 목록 Grid를 조합했다. 분류 연결은 리비전 선택값을 전달한다.
- 도메인 입력 dialog에 필수값·정수·JSON·HTTPS 검증을 추가했다. 서버 검증을 대체하지 않는다.
- 한국어·영어 동작 메시지를 추가했다. 동적 상세는 `.text()`로 출력하고 행 버튼의 속성값을 escape한다.
- 회사 미선택 초기화 중단, 중복 submit 및 복수 입력 dialog 차단, 파기 후 응답 무시, 이벤트·dialog 정리를 반영했다.

## 검증

- `CmsTemplateRenderingTest`: 실제 CMS 템플릿 13종과 공통 fragment를 Thymeleaf로 조립하고 필수 Grid/Tree wrapper 및 중복 DOM ID 부재를 확인했다. 전체 관리자 layout 렌더링은 검증하지 않는다.
- 별도 브라우저 DOM에서 실제 jQuery 4.0.0과 최신 `cm.cms.js`를 로드했다. UI/전송 어댑터를 대체해 13종 모듈 초기화 및 입력 화면 7종의 dialog·submit·요청 변수 생성을 확인했다. 실제 Grid/Tree 라이브러리 이벤트·DB 저장 성공을 입증하지 않는다.
- 기본 `bootRun`의 로그인 화면은 `/admin/loginForm` 템플릿 해석 오류로 실패한다. 공통 소스는 변경하지 않고 검증 실행에만 `--spring.thymeleaf.prefix=file:…/templates/`를 지정해 로그인 화면 표시를 확인했다.
- 로그인된 관리자 세션을 이용한 13개 화면 업무 흐름과 반응형·전체 접근성 검증은 남아 있다. 단계 5 최종 완료로 처리하지 않는다.
