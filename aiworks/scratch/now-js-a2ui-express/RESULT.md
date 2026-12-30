# now-js 공식 A2UI Express 전환 결과

[승인 계획](PLAN.md)과 [조사·화면 목록](RESEARCH.md)에 따라 관리자 56개와 독립 체크리스트의 기본 렌더링에 공식 Express 원문을 사용한다. 인증과 UI25D는 공통 제목 영역에 한정한다. 저장 문서는 기존 JSON을 유지한다. 이 결과의 기준은 `a9f8f6cef`이며 최종 승인 전 전용 브랜치에서 검증했다.

## 달라진 작성 방법

- [부서 사용자 원문](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept-user.a2ui.expr)처럼 `.a2ui.expr`에 배치, 위젯, 제목 경로와 이벤트를 작성한다. Vite와 Node가 같은 [공식 컴파일러 연결 코드](../../../now-ui/now-js/src/a2ui/express/compiler.js)를 사용한다. [등록부](../../../now-ui/now-js/src/a2ui/pages.js)는 그 결과와 업무 클래스를 연결한다. 기존 화면 로더는 진입과 정리를 맡는다.
- [사용 방법](../../../docs/manual/a2ui/architecture.md)에 따라 관리자 JSON 편집기와 Studio에서 **Express로 배치 편집**을 선택한다. 제목, 방향, 슬롯 순서와 관리자 위젯의 접근성 이름을 편집할 수 있다. 업무 원본·필드·바인딩과 버전은 그대로 둔다. 임의의 신규 업무나 데이터 원본을 생성하지 않는다.
- 로그인·비밀번호 변경 템플릿 4종은 고정 제목에 적용했다. UI25D의 4개 템플릿과 10개 보기에서는 제목만 렌더링한다. 로그인 정보, 인증 처리와 Phaser 장면은 Express 적용 범위에서 제외했다.
- API, DB, 권한 정책과 저장 형식의 변경은 없다. 실제 외부 LLM 호출, 운영 배포 및 기본 브랜치 통합은 하지 않았다. AI 작성 생산성의 개선 폭은 이번 검사의 측정 대상이 아니다.

고정 화면은 빌드에서 컴파일하고 동적 입력은 변환을 요청한 경우에만 컴파일한다. 수동 변환과 AI 제안 모두 사용자의 별도 저장 단계가 필요하다.

```mermaid
flowchart LR
  A[".a2ui.expr"] -->|Vite compilePage| B["컴파일된 화면"]
  B -->|fromExpress| C["업무 클래스와 연결"]
  C -->|messages| D["공식 Lit 렌더러"]
  E["수동 편집"] -->|JSON으로 변환| F["Worker"]
  G["Studio 모델 응답"] -->|완결된 블록| F
  F -->|applyLayout| H["기존 문서 사본"]
  H -->|관리자 JSON 적용| D
  H -->|Studio 검증| I["미리보기"]
```

[편집기 브라우저 검사](../../../scripts/test/nowjs-a2ui.test.cjs)에서는 잘못된 위젯 이름을 넣었을 때 원래 JSON이 유지됐다. 이어서 다음 한 줄을 사용했을 때 제목만 변경됐다. 적용 전에는 저장 버튼이 비활성 상태였고 적용 후 변경한 제목이 화면에 표시됐다.

```text
heading = Text(text="Express test")
```

## 수락 조건별 근거

### AC-01·02 · 컴파일과 기본 화면

고정 잠금 설치에서 `@a2ui/agent@0.4.1`과 `@a2ui/lit@0.17.3`이 같은 `@a2ui/web_core@0.19.1`을 사용했다. Node와 개발·배포 Chrome에서 내보낸 스키마가 일치했다. [단위 검사](../../../now-ui/now-js/test/express.test.mjs)는 사용자 정의 19종 각각에서 허용된 속성과 잘못된 속성, 추가 Surface·모델 변경·미등록 이벤트·위젯 바꿔치기 등을 검사한다.

기준 브랜치의 각 화면에서 수집한 `messages(true)`, `messages(false)`, `layoutSpec`, `adapter`, `operation`을 변경 후 같은 호출과 깊은 비교로 대조했다. 56개 × 2개 언어의 순서, ID, 바인딩, 액션과 초기 데이터가 일치했다. 로컬 원본은 `build/ex-original.json`이다. 임시 복사본의 본문 한 줄에서 Row를 Column으로 변경한 후 Vite를 다시 실행했다. 산출물에서 해당 컴포넌트의 종류만 바뀌었다. 체크리스트는 각 항목의 클릭과 재진입 초기화를 확인했다.

### AC-03 · 업무별 결과

아래 표는 격리된 H2와 임시 파일 경로를 사용한 결과다. 주 조회와 재조회 수치는 일반 서버의 동일 세션 안에서 비교한다. 단건 조회는 존재 여부를 1 또는 0으로 나타낸다. 오류 복구 열은 별도 테스트 데이터의 정상 조회 건수와 강제 오류 후 재시도 건수다. 56개 모두 일치했고 오류 검사 중 변경 요청과 브라우저 예외가 없었다.

조회 권한을 제한한 계정의 직접 GET과 Ajax POST를 기존 화면과 대조했다. 43개는 양쪽 모두 200이었다. CMS 13개는 두 방식 모두 직접 요청에서 500, Ajax에서 403을 반환하고 관리자 본문을 노출하지 않았다. 기존 직접 요청의 상태 코드 문제는 이번 변경에서 다루지 않았다.

기존 화면과 비교 가능한 주 조회는 작업명, 첫 페이지의 건수와 응답에 포함된 ID 집합을 대조했다. 52개가 일치했다. 단건은 응답 존재 여부 기준이다. tree, test1, index는 기존 경로에 대응 조회가 없다. hr-vugroup은 전체 그룹 16개 중 `groupType=VG`인 2개를 조회했다. 회사 선택은 생성 시각이 같은 행의 정렬 결과가 달라, 양쪽에 같은 순서가 적용되도록 H2에서 생성 시각을 구분한 뒤 비교했다. 비교 원본은 `build/ex-case-compare2.log`와 `build/ex-case-compare3.log`다.

| Express 원문 | 배포 | 주 조회 | 조회 / 재조회 | 오류 전 / 복구 | GET / POST | 개별 업무 확인 | 검사 |
|---|---|---|---:|---:|---|---|---|
| [/adm/tree](../../../now-ui/now-js/src/a2ui/pages/common/tree.a2ui.expr) | 기본 | listWithPageHrGroup | 7 / 7 | 16 / 16 | 200 / 200 | 실습 트리 조작. 서버 저장 없음 | 서버 |
| [/adm/select-company](../../../now-ui/now-js/src/a2ui/pages/corp/select-company.a2ui.expr) | 기본 | listWithPageCorpCompany | 2 / 2 | 22 / 22 | 200 / 200 | 회사 선택 후 세션 확인 | cms2 |
| [/adm/test1](../../../now-ui/now-js/src/a2ui/pages/common/test1.a2ui.expr) | 기본 | listWithPageAmResource | 62 / 62 | 62 / 62 | 200 / 200 | 링크 이동과 뒤로 가기. 저장 없음 | extra7b |
| [/adm](../../../now-ui/now-js/src/a2ui/pages/common/index.a2ui.expr) | 기본 | listWithPageFlmAttach | 1 / 1 | 0 / 0 | 200 / 200 | 폴더 선택과 업로드 취소, 업로드 후 항목 ID 재조회 | 서버 |
| [/adm/corp-company](../../../now-ui/now-js/src/a2ui/pages/corp/corp-company.a2ui.expr) | 기본 | listWithPageCorpGroup | 1 / 1 | 2 / 2 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/corp-company-view](../../../now-ui/now-js/src/a2ui/pages/corp/corp-company-view.a2ui.expr) | 기본 | getCorpCompany | 1 / 1 | 1 / 1 | 200 / 200 | 회사명 취소, 실패, 수정 후 재조회 | extra7b |
| [/adm/corp-group](../../../now-ui/now-js/src/a2ui/pages/corp/corp-group.a2ui.expr) | 기본 | listWithPageCorpGroup | 1 / 1 | 2 / 2 | 200 / 200 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/corp-schema](../../../now-ui/now-js/src/a2ui/pages/corp/corp-schema.a2ui.expr) | 기본 | listWithPageCorpSchema | 0 / 0 | 0 / 0 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/share-config](../../../now-ui/now-js/src/a2ui/pages/share/share-config.a2ui.expr) | 기본 | listWithPageShareGroup | 12 / 12 | 12 / 12 | 200 / 200 | 설정 수정 실패·취소·저장, 신규 등록·수정·삭제 | biz, extra7b |
| [/adm/share-serverkey](../../../now-ui/now-js/src/a2ui/pages/share/share-serverkey.a2ui.expr) | 기본 | listWithPageShareServerKey | 2 / 2 | 2 / 2 | 200 / 200 | 등록 실패·재시도, 활성화, 사용 중 폐기 거절, 키 전환 후 폐기 | crud6 |
| [/adm/share-code](../../../now-ui/now-js/src/a2ui/pages/share/share-code.a2ui.expr) | 기본 | listWithPageShareCode | 59 / 59 | 58 / 58 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/share-ipfilter](../../../now-ui/now-js/src/a2ui/pages/share/share-ipfilter.a2ui.expr) | 기본 | listWithPageShareIpFilter | 0 / 0 | 0 / 0 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/share-authcode](../../../now-ui/now-js/src/a2ui/pages/share/share-authcode.a2ui.expr) | 기본 | listWithPageShareAuthCode | 0 / 0 | 0 / 0 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/share-group](../../../now-ui/now-js/src/a2ui/pages/share/share-group.a2ui.expr) | 기본 | listWithPageShareGroup | 20 / 20 | 20 / 20 | 200 / 200 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/share-history](../../../now-ui/now-js/src/a2ui/pages/share/share-history.a2ui.expr) | 기본 | listWithPageShareHistory | 1 / 1 | 0 / 0 | 200 / 200 | 복원 취소, 사유와 원래 사용자 확인, 반복 복원 거절 | extra7b |
| [/adm/share-solidcache](../../../now-ui/now-js/src/a2ui/pages/share/share-solidcache.a2ui.expr) | 기본 | listWithPageShareSolidCache | 5 / 5 | 5 / 5 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/share-dbcache](../../../now-ui/now-js/src/a2ui/pages/share/share-dbcache.a2ui.expr) | 기본 | listWithPageShareDbCache | 2 / 2 | 2 / 2 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/ct-client](../../../now-ui/now-js/src/a2ui/pages/ct/ct-client.a2ui.expr) | 기본 | listWithPageCtClient | 3 / 3 | 12 / 12 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/hr-user](../../../now-ui/now-js/src/a2ui/pages/hr/hr-user.a2ui.expr) | 기본 | listWithPageHrUser | 8 / 8 | 24 / 24 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/hr-dept](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept.a2ui.expr) | 기본 | listWithPageHrGroup | 5 / 5 | 14 / 14 | 200 / 200 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/hr-dept-user](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept-user.a2ui.expr) | 기본 | listWithPageHrGroup | 5 / 5 | 14 / 14 | 200 / 200 | 소속 등록·수정, 삭제 취소와 비활성, 저장값 확인 | 서버 |
| [/adm/hr-vugroup](../../../now-ui/now-js/src/a2ui/pages/hr/hr-vugroup.a2ui.expr) | 기본 | listWithPageHrGroup | 2 / 2 | 2 / 2 | 200 / 200 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/hr-vugroup-user](../../../now-ui/now-js/src/a2ui/pages/hr/hr-vugroup-user.a2ui.expr) | 기본 | listWithPageHrGroup | 2 / 2 | 2 / 2 | 200 / 200 | 연결 취소·실패·재시도, 수정, 삭제 취소와 비활성 | ops8, biz |
| [/adm/hr-group](../../../now-ui/now-js/src/a2ui/pages/hr/hr-group.a2ui.expr) | 기본 | listWithPageHrGroup | 7 / 7 | 16 / 16 | 200 / 200 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/hr-group-user](../../../now-ui/now-js/src/a2ui/pages/hr/hr-group-user.a2ui.expr) | 기본 | listWithPageHrGroup | 7 / 7 | 16 / 16 | 200 / 200 | 연결 취소·실패·재시도, 수정, 삭제 취소와 비활성 | ops8, biz |
| [/adm/am-role](../../../now-ui/now-js/src/a2ui/pages/am/am-role.a2ui.expr) | 기본 | listWithPageShareGroup | 4 / 4 | 4 / 4 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/am-role-subject](../../../now-ui/now-js/src/a2ui/pages/am/am-role-subject.a2ui.expr) | 기본 | listWithPageShareGroup | 4 / 4 | 4 / 4 | 200 / 200 | 사용자 연결 실패·재시도, 회수 취소와 회수 | am2 |
| [/adm/am-role-perm](../../../now-ui/now-js/src/a2ui/pages/am/am-role-perm.a2ui.expr) | 기본 | listWithPageShareGroup | 4 / 4 | 4 / 4 | 200 / 200 | 부여, 회수 취소와 회수 후 목록 확인 | work2 |
| [/adm/am-perm](../../../now-ui/now-js/src/a2ui/pages/am/am-perm.a2ui.expr) | 기본 | listWithPageAmPerm | 6 / 6 | 6 / 6 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/am-perm-subject](../../../now-ui/now-js/src/a2ui/pages/am/am-perm-subject.a2ui.expr) | 기본 | listWithPageShareGroup | 4 / 4 | 4 / 4 | 200 / 200 | 사용자 연결 실패·재시도, 회수 취소와 회수 | am2 |
| [/adm/am-resource](../../../now-ui/now-js/src/a2ui/pages/am/am-resource.a2ui.expr) | 기본 | listWithPageAmResource | 3 / 3 | 3 / 3 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/am-menu](../../../now-ui/now-js/src/a2ui/pages/am/am-menu.a2ui.expr) | 기본 | listWithPageAmResource | 62 / 62 | 62 / 62 | 200 / 200 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/am-menu-perm](../../../now-ui/now-js/src/a2ui/pages/am/am-menu-perm.a2ui.expr) | 기본 | listWithPageAmResource | 62 / 62 | 62 / 62 | 200 / 200 | 권한 2건 부여, 회수 취소와 회수 | am2 |
| [/adm/am-resource-perm](../../../now-ui/now-js/src/a2ui/pages/am/am-resource-perm.a2ui.expr) | 기본 | listWithPageAmResource | 3 / 3 | 3 / 3 | 200 / 200 | 권한 2건 부여, 회수 취소와 회수 | am2 |
| [/adm/am-entity-hash](../../../now-ui/now-js/src/a2ui/pages/am/am-entity-hash.a2ui.expr) | 기본 | listWithPageAmEntityHash | 0 / 0 | 0 / 0 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/login-user-info](../../../now-ui/now-js/src/a2ui/pages/login/login-user-info.a2ui.expr) | 기본 | listWithPageLoginUserInfo | 4 / 4 | 25 / 25 | 200 / 200 | 계정 등록·삭제, IP 취소, 암호 초기화·지정, 상태 수정 실패·재시도 | login8, crud5 |
| [/adm/login-alk](../../../now-ui/now-js/src/a2ui/pages/login/login-alk.a2ui.expr) | 기본 | listWithPageLoginAlk | 0 / 0 | 1 / 1 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/login-history](../../../now-ui/now-js/src/a2ui/pages/login/login-history.a2ui.expr) | 기본 | listWithPageLoginHistory | 1 / 1 | 1 / 1 | 200 / 200 | 등록 실패와 재시도, 메시지 재조회. 이력 행은 상세 조회 | matrix |
| [/adm/login-inuser](../../../now-ui/now-js/src/a2ui/pages/login/login-inuser.a2ui.expr) | 기본 | listWithPageLoginInUser | 1 / 1 | 1 / 1 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/login-config](../../../now-ui/now-js/src/a2ui/pages/login/login-config.a2ui.expr) | 기본 | listWithPageLoginConfig | 41 / 41 | 41 / 41 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/flm-attach](../../../now-ui/now-js/src/a2ui/pages/flm/flm-attach.a2ui.expr) | 선택 | listWithPageFlmAttach | 1 / 1 | 0 / 0 | 200 / 200 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/flm-file-folder](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-folder.a2ui.expr) | 선택 | listWithPageFlmFileFolder | 5 / 5 | 5 / 5 | 200 / 200 | 하위 폴더 등록 실패와 재시도, 수정·비활성 | ops8, treetest3 |
| [/adm/flm-file-manager](../../../now-ui/now-js/src/a2ui/pages/flm/flm-file-manager.a2ui.expr) | 선택 | listWithPageFlmFileFolder | 5 / 5 | 5 / 5 | 200 / 200 | 업로드·이동·복사, 다운로드 내용 일치와 식별자 분리 | copy9, work2, 서버 |
| [/adm/cms-content](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content.a2ui.expr) | 선택 | listWithPageCmsContent | 2 / 2 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/cms-board](../../../now-ui/now-js/src/a2ui/pages/cms/cms-board.a2ui.expr) | 선택 | listWithPageCmsBoard | 0 / 0 | 10 / 10 | 500 / 403 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/cms-content-board](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-board.a2ui.expr) | 선택 | listWithPageCmsBoard | 0 / 0 | 10 / 10 | 500 / 403 | 게시판 선택, 등록 실패·재시도, 수정, 삭제 취소와 비활성 | trees |
| [/adm/cms-content-media-ref](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-media-ref.a2ui.expr) | 선택 | listWithPageCmsContentMediaRef | 0 / 0 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/cms-content-pub-event](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-pub-event.a2ui.expr) | 선택 | listWithPageCmsContentPubEvent | 0 / 0 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/cms-content-review](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-review.a2ui.expr) | 선택 | listWithPageCmsContentReview | 0 / 0 | 10 / 10 | 500 / 403 | 조회 전용 목록과 상세. 등록·수정·삭제 없음 | extra7b |
| [/adm/cms-content-revision](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-revision.a2ui.expr) | 선택 | listWithPageCmsContentRevision | 4 / 4 | 10 / 10 | 500 / 403 | 조회 전용 목록과 상세. 등록·수정·삭제 없음 | extra7b |
| [/adm/cms-preview-token](../../../now-ui/now-js/src/a2ui/pages/cms/cms-preview-token.a2ui.expr) | 선택 | listWithPageCmsPreviewToken | 0 / 0 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/cms-content-taxon](../../../now-ui/now-js/src/a2ui/pages/cms/cms-content-taxon.a2ui.expr) | 선택 | listWithPageCmsTaxon | 0 / 0 | 10 / 10 | 500 / 403 | 분류 연결 실패·재시도, 순서 변경, 해제와 취소 | extra7b |
| [/adm/cms-route](../../../now-ui/now-js/src/a2ui/pages/cms/cms-route.a2ui.expr) | 선택 | listWithPageCmsRoute | 1 / 1 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/cms-taxon](../../../now-ui/now-js/src/a2ui/pages/cms/cms-taxon.a2ui.expr) | 선택 | listWithPageCmsTaxon | 0 / 0 | 10 / 10 | 500 / 403 | 하위 등록 실패 후 재시도, 수정, 삭제 취소와 비활성화 | treetest3 |
| [/adm/cms-webhook](../../../now-ui/now-js/src/a2ui/pages/cms/cms-webhook.a2ui.expr) | 선택 | listWithPageCmsWebhook | 0 / 0 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |
| [/adm/cms-webhook-event](../../../now-ui/now-js/src/a2ui/pages/cms/cms-webhook-event.a2ui.expr) | 선택 | listWithPageCmsWebhookEvent | 0 / 0 | 10 / 10 | 500 / 403 | 등록 실패와 입력 유지, 재시도, 저장값 확인, 수정·삭제 | matrix |

보조 검사인 `forms`에서는 공통 진입점 4개(tree, index, test1, select-company)를 제외한 52개 화면의 작업 버튼을 기록했다. 이 가운데 26개에서는 등록 폼의 입력 항목도 수집했다. 이 자료는 업무별 저장·재조회 근거와 구분했다.

추가로 CMS에서 제출·반려·승인, 발행, 미리보기와 권한 거절을 확인했다. 암호 초기화와 지정은 테스트 계정의 상태와 변경 시각으로 확인했다. 로그인 화면의 실제 비밀번호 변경 제출은 별도로 수행하지 않았다. 민감값과 파일 본문은 기록하지 않는다.

검사에 사용한 JAR과 재검사 범위를 구분했다.

- 최종 구현 `5d2c385f0`의 일반·최소 JAR은 `build/ex-reviewed`에 격리했다. 일반 서버 2회에서 56개 전부 진입·조회·재조회, 실제 저장 문서·Studio와 UI25D를 검사했다. 최소 배포, 접근, 오류 복구, 파일 이동·업로드 재시도, 권한 부여와 회수, CMS 제출 검사는 이 빌드의 `build/ex-recheck-이름.log`로 다시 확인했다. 25개 화면의 등록 실패 후 재시도와 저장값 확인, 이 중 24개 화면의 수정과 삭제도 다시 통과했다(`build/ex-recheck-matrix.log`).
- 앞서 `dd54683bb`에서 서버 4·5회차와 최소 배포, 그룹·폴더·트리 업무를 확인했다. `build/ex-verified-*.log`가 추가 근거다. 나머지 개별 업무와 비교·복귀 실험은 AI 확장의 Express 전용 모듈을 지연 로드하기 전의 격리본을 포함한다. 모든 업무 명령을 최종 JAR에서 반복한 것은 아니다.
- 마지막 수정은 원문을 파싱할 때의 ID 검사와 컴파일·페이지 연결 시 초기 모델 경로 검사다. `build/ex-jar-check2.log`에서 일반·최소 배포본 각각의 컴파일된 Express 58개가 이전 검사본과 바이트 단위로 일치했다. 업무 클래스 56개는 가져오는 JS의 파일명 해시를 제외한 내용이 같았다. 입력 검사와 Worker 등 공통 모듈은 달라졌으므로 위와 같이 재검사했다.

검사 이름은 전용 작업 트리의 `build/ex-case-이름.log`를 가리킨다. matrix의 첫 재실행 원본은 `build/ex-matrix-retry.log`이고 서버는 `build/ex-server6-browser.log`와 `build/ex-server7-browser.log`다. 화면별 추가 실험은 기존 전환 검사용 임시 스크립트를 격리 JAR에 맞춰 실행했다. 이들 로그와 스크립트는 로컬 빌드 자료다. 저장소에 남는 통합 검사는 [서버 E2E](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)와 [Studio E2E](../../../now-cm/now-cm-webui/src/test/js/a2ui-stage-e2e.cjs)를 포함한다.

### AC-04 · 동적 입력과 저장

- 수동 편집에서 잘못된 입력 보존과 정상 변환을 확인했다. Worker에 직렬화한 카탈로그를 전달하고 입력 16,000바이트, 64개 노드, 변환 8초를 제한한다. 제목과 본문 아래 위젯까지 고정된 구조만 원본 사본에 반영한다.
- Studio에서 선택한 제공자에 익명 슬롯 템플릿을 전달했다. 테스트 제공자의 완성 응답 블록을 공식 파서와 컴파일러로 변환한 뒤 원본, 필터와 바인딩 보존 및 서버 검증을 확인했다. 미리보기 실패와 응답 취소, 원본 변조, 이력 복원, 충돌, 게시·중지, 재시작 뒤 최신 문서 복원과 원본 권한 회수 차단도 검사했다. 자동 저장이나 게시 동작은 추가하지 않았다.

### AC-05·06 · 배포와 반복 검사

- 일반 서버 56개, 최소 JAR 40개와 제외 16개를 확인했다. 기본값을 none과 share-code로 각각 구성한 격리 서버에서 390px와 1280px 사용자 입력 폼을 점검했다. 공통 코드를 등록·수정하고 복귀한 화면에서 저장값을 재조회한 6가지 조합이 통과했다.
- 로그인과 UI25D는 실제 서버에서 제목 로딩을 확인했다. 추가로 4개 인증 템플릿에서 배포 모듈 적용 전후 폼 ID·메서드·입력 이름·값·비활성 상태를 대조했다. UI25D는 보기 0~6, 8~10에서 기존 동작을 검사했다.
- `pnpm test` 265건, `pnpm build`, `pnpm build:nowjs`, 카탈로그 일치 및 문서 검사 통과. `pnpm test:browser all a2ui ui25d`에서 개발과 배포 각 4건을 반복 확인했다. `scripts/test-a2ui.ps1` 163건 통과. `-CoreOnly`는 대상 119건 통과, AI 확장 전용 44건 제외.
- `UI25D_E2E=true`, `A2UI_E2E=true`와 `scripts/a2ui-domains.gradle`을 적용해 관리자 서버의 일반·최소 JAR 빌드와 `*A2ui*Test`를 두 번 실행했다. 매회 47건 통과, 실패·건너뜀 0건. 일반 페이지 번들에는 Agent·ANTLR 모듈이 없고 화면 순회 시 AI 확장 요청은 0건이었다. 브라우저에서 변환을 선택할 때만 별도 Worker를 로드한다. 이 빌드의 Worker 크기는 압축 전 677,840바이트다. Vite는 Agent 패키지 내 파일 도구용 Node 모듈의 외부화 경고를 출력했다. 개발·배포의 실제 변환은 정상 동작했다.

## 실패와 조치

- 구현 전에 공식 의존성·원문 부재, 체크리스트의 양방향 연결, 편집기와 UI25D 제목 검사를 실패로 확인했다. 관련 원본은 `build/ex-*-red.log`에 있다.
- 초기 적용에서 편집 잠금 복귀 시 비동기 지연, Worker에서의 DOM 참조, 기존 레이아웃 생성 순서에 의존한 상속 검사가 실패했다. 초기 구성을 동기 복제하고 Worker에 스키마만 전달했다. 상속 검사는 컴파일된 배치를 바꾼 뒤 순서·페이지 크기·복귀를 확인한다.
- 기존 비교 화면에서 선택 확장이 Express 모듈을 미리 가져와 4건이 실패했다. Express를 명시한 경우에만 해당 모듈을 읽도록 바꾼 뒤 163건을 다시 통과했다.
- 등록 검사 실행 도중 JAR 재빌드가 겹쳐 두 화면이 중단됐다. 고정 복사본에서 전체 25개를 다시 확인했다. 파일 이동의 첫 보조 검사는 접힌 트리에서 대상 폴더를 찾지 못했다. 트리를 펼치고 업로드 실패·재시도, 다운로드, 이동 후 원래 폴더에서 사라지고 대상 폴더에 같은 ID가 있는지 확인했다.

- 독립 검증에서 동일 ID 재선언과 미등록 모델 경로가 통과했다. `build/ex-duplicate-red.log`와 `build/ex-path-red.log`에서 각각 재현했다. [원문 파싱](../../../now-ui/now-js/src/a2ui/express/compile.js)에서 공식 SDK가 반환한 선언 목록을 검사하고 [모델 검사](../../../now-ui/now-js/src/a2ui/express/model.js)를 빌드와 업무 연결에 적용했다. 중복 선언으로 기존 제목을 덮어쓸 수 없으며 미등록 경로는 화면 진입 전에 거절한다. 회귀 검사와 브라우저 재검사에서 정상 입력은 통과했다.

## 재현 명령

전용 작업 트리 루트에서 설치된 Chrome과 Playwright Core를 사용했다. [검사 환경](../../../docs/manual/a2ui/testing.md)의 준비 절차를 따른다. Node 검사와 서버 반복에 사용한 핵심 명령은 다음과 같다.

```powershell
pnpm --dir now-ui/now-js install --offline --ignore-scripts --frozen-lockfile
pnpm --dir now-ui/now-js test
pnpm --dir now-ui/now-js build
pnpm --dir now-ui/now-js build:nowjs
pnpm --dir now-ui/now-js test:browser all a2ui ui25d
node scripts/export-a2ui-catalog.mjs --check
./scripts/test-a2ui.ps1
./scripts/test-a2ui.ps1 -CoreOnly
$env:UI25D_E2E='true'
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:minimalBootJar :now-mvc-server:now-admin-mvc-server:test --tests '*A2ui*Test' --rerun
python -B scripts/check-docs.py
```

## 품질 검사

보완 후 첫 최종 실행은 개별 검사 실패가 없었지만 두 단계 사이에 `pnpm build:nowjs`가 `src` 아래의 무시된 배포 파일을 갱신해 입력 지문이 달라졌다. 이 실행은 `BLOCKED`로 구분했다. 빌드 후 같은 상태에서 단계·최종 검사를 연속 재실행했다.

`aiworks/quiality/2026-12-25/hyper-waterfall/08-06-39_all`의 기준 검사 583건, 단계 검사 583건·경계 11건·아키텍처 3건, 최종 검사 1,131건·계약 11건·추가 검사 71건이 모두 통과했다. 두 차례 모두 단계와 최종 검사에서 해당 회차의 동일 후보를 확인했다. 별도 Issue 번호 없이 진행한 작업으로 결과 기록은 이 문서에 보관한다. 통합 시 프로덕션 그래프를 갱신한다.

## 검증 1회차 · FINAL

- 검증 HEAD dd54683bb08b61adcceb54e4e33a8bc40808ff81 · 트리 a844c1213e6bf481cf1cbd18cb5764ac007a790e
- 판정 FAIL

구현에 참여하지 않은 `/root/verify`가 2026-12-25 08:51:34~08:55:20 KST에 기준 대비 161개 파일을 대조했다. Express와 A2UI 테스트 8건 및 카탈로그 검사를 직접 실행했다. 112개 언어별 메시지와 56개 편집 문서 왕복을 직접 확인하고 서버·접근·복구·쓰기와 품질 검사 근거를 확인했다.

- DEF-01. 공통 코드 원문의 title과 편집 응답의 heading을 재선언할 때 기존 제목이 바뀌었다. 컴파일러가 같은 이름의 마지막 선언만 남겨 결과 단계의 검사가 이를 발견하지 못했다. 중복 ID 거부 조건 미충족으로 승인을 보류했다.
- DEF-02. `$/title`을 `$/bogus`로 바꾼 정적 문서가 통과했다. 동적 제목 경로는 이미 거부됐고 업무 호출은 관찰되지 않았다. 정적 모델 검사도 같은 수정에 포함했다.
- 개별 업무 기록의 빌드 출처를 구분하고 추가 실행 대상과 재사용 근거를 AC-03에 명시했다.

## 검증 2회차 · FINAL

- 검증 HEAD 5d2c385f01756e70c0d4681ccb0abfa48ad96c6d · 트리 ca7d93e123c28293696416d713f7c0e14c6d55aa
- 판정 PASS

구현에 참여하지 않은 `/root/verify`가 2026-12-25 09:15:36~09:16:55 KST에 Full HIGH INTERACTIVE로 재검증했다. `local/task-now-js-a2ui-express`에서 기준 `a9f8f6cefc013153d1e94dfbba60b19377fa6b16` 대비 162개 파일과 1회차 이후 6개 변경 파일을 대조했다. 검증 전후 HEAD와 트리, 인덱스가 일치했다. 작업 트리는 깨끗했고 `git diff --check`가 통과했다.

**직접 재검사 결과**로 DEF-01과 DEF-02가 해소됐다. 56개 화면 각각에서 정적 title, 수동 편집과 모델 응답의 heading 재선언을 거부했다. 같은 원문의 `$/title`을 `$/bogus`로 바꿔 컴파일 단계와 업무 연결 단계에서 각각 거부되는지 확인했다. 5가지 입력·실행 조건에 대한 총 280건이 모두 통과했다. 다음 두 명령도 각각 테스트 10건 통과와 카탈로그 일치로 종료됐다.

```powershell
node --test now-ui/now-js/test/express.test.mjs now-ui/now-js/test/a2ui.test.mjs
node scripts/export-a2ui-catalog.mjs --check
```

| 수락 조건 | 판정 | 검증자가 확인한 근거 |
|---|---|---|
| AC-01 | PASS | 동일 웹 코어, 19종 위젯의 허용·오류 동작, 브라우저 스키마 |
| AC-02 | PASS | 전환 전 112개 메시지·배치·어댑터·조회 비교와 56개 편집 문서 왕복, 체크리스트 양방향 연결 |
| AC-03 | PASS | 56행과 최종 서버 두 회차·접근·복구 원본 대조, 신규 후보의 쓰기 재검사 및 개별 업무 기록 |
| AC-04 | PASS | 중복 선언 차단과 원본 유지, 업무 필드 보존, 저장·게시·복원 및 권한 회수 |
| AC-05 | PASS | 배포 구성, 화면 복귀, 인증과 UI25D 제목, 화면 폭별 동작 |
| AC-06 | PASS | 단위·브라우저·서버 반복 기록, AI 요청 부재, 최신 품질 원본과 후보 JAR 대조 |

검증자는 두 배포 구성에서 실제 후보 WebJar와 `ex-reviewed`의 내용이 같음을 직접 확인했다. 이전 격리본 세 개와의 Express 산출물·업무 클래스 비교도 일치했다. `09-07-53_final` 보류 후 `09-11-32_stage`와 `09-15-19_final`의 후보와 입력 지문이 일치했다. 새로운 차단 결함이나 회귀는 발견되지 않았다. 일부 개별 업무 근거 재사용, 제한 계정의 기존 CMS 응답, 실제 모델 미호출 및 운영 미배포는 위에 기록한 범위와 같다.

최종 승인과 `local/devel` 통합은 대기 중이다.
