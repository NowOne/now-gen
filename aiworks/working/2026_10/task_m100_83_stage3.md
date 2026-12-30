# #83 단계 3 구현 보고서

## 상태

- 작업지시자의 「모두 승인 끝까지 진행」 지시에 따라 단계 3·4 구현과 단계 5 검증을 진행했다. 아래 최초 중간 기록의 후속 작업은 최신 결과를 우선한다.
- 커밋·원격 push·이슈 종료를 수행하지 않았다.
- 관리자 스키마 13개 파일 유지 및 CMS 서버 GraphQL 미사용 결정을 변경하지 않았다.

## 이번 변경

- 이전 자동 수정에서 손상된 쿼리 파일 5개의 JavaScript 문법과 GraphQL 본문을 복구했다.
- 검증기에서 누락된 operation 집합 저장을 복구하고 Query/Mutation 종류를 구분했다.
- 앞선 디렉터리 되돌림으로 유실된 13개 UI 설정의 `compOid` 숨김 항목을 다시 반영했다. pagejs 고정값과 함께 사용하는 클라이언트 설정이며 서버 보안 경계가 아니다.
- 실제 공통 팩토리와 CMS 등록 파일을 Node.js에서 실행하는 `scripts/export-cms-queries.cjs`를 추가했다. 중복 키·문법 오류·잘못된 등록을 실패로 처리한다. npm 의존성을 추가하지 않았다.
- `CmsGraphqlSchemaTest`에서 공통 SDL과 CMS 13개 파일을 조립하고 실제 등록 문서를 GraphQL Java Validator로 검증한다.
- 반환 타입별 선택 필드를 수정했다. 폐기된 `useYn`·`execStatus` 및 조회 응답에 없는 `webhookSecret`을 요청하지 않는다. 미리보기 발급 응답은 토큰 원문을 포함한 전용 반환 타입을 사용한다.
- 리비전·리뷰의 없는 CRUD 루트 호출을 제거하고 `cmsContent.revisions/reviews(cntOid)` 경유 읽기 전용 목록을 등록했다. 화면의 기존 목록·상세·버튼 연결은 아직 후속 수정이 필요하다.
- 실제 관리자 매핑 파일 및 권한 적용 여부에 대한 계획서의 잘못된 단정을 정정했다.

## 검증

- CMS info 전체 JavaScript 문법 검사: 통과.
- 공통 팩토리를 포함한 실제 쿼리 등록 실행: 137개 문서 추출, 중복 등록 없음.
- `./gradlew :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.CmsGraphqlSchemaTest --console=plain`: 4개 테스트 통과. 최초에는 실제 필드·루트 오류로 실패했고 계약 수정 후 통과했다.
- 해당 Gradle 실행의 Closure Compiler 태스크 통과. 추적된 minified 산출물은 변경된 상태로 보존했다.
- 정적 검사 성공은 화면 구동 성공을 의미하지 않는다. 최종 정적 검사·diff 검사 결과는 작업 응답에서 별도 보고한다.

## 최초 중간 기록의 후속 항목

1. 리비전·리뷰 화면에서 콘텐츠 선택값 `cntOid` 전달, 읽기 전용 목록과 로컬 상세 연결. 기본 `listWithPage`·CRUD 호출을 사용하지 않도록 pagejs/info 보완.
2. 상태별 도메인 버튼·입력·응답/오류 처리 연결. 미리보기 토큰 원문은 발급 시에만 표시.
3. 회사 미선택 시 요청 차단 및 실제 서버 tenant 격리 확인.
4. 메뉴 리소스 존재와 권한 적용을 구분해 실제 서버 URL 허용/거부 검증. `perm_hash_oid` 연결은 아직 입증하지 않았다.
5. resolver 바인딩·실행 및 브라우저 화면 검증. 문서 Validator는 resolver를 실행하지 않는다.
6. 단계 1·2의 보고/승인 기록 정리 후 단계 3 완료 보고. 단계 4로 자동 진행하지 않는다.

## 전체 진행 승인 이후 반영 결과

- `CmsPage` 모듈과 13개 pagejs를 연결했다. 회사 미선택 시 초기화를 중단하며 tenant 입력은 계속 숨김·고정한다.
- 리비전·리뷰는 콘텐츠 OID를 전달하는 읽기 전용 목록과 로컬 상세로 연결했다. 기본 `listWithPage`·CRUD 호출은 사용하지 않는다.
- 콘텐츠 작성·리비전 편집·검토 요청/승인/반려, 발행 예약/즉시 발행/취소/발행 해제/실패 재예약, 경로 해석·대표 지정, 미디어 순서 변경, 토큰 발급/폐기, 웹훅 실패 재시도 등을 도메인 operation에 연결했다.
- 본문 포맷은 도메인 상수의 HTML/MARKDOWN/JSON을 사용한다. 취소된 발행 이벤트의 재예약은 노출하지 않고 FAILED만 재예약한다.
- 토큰 원문은 발급 응답 dialog에만 표시한다. 일반 조회에서 토큰 원문·해시와 웹훅 secret을 표시하지 않는다.
- 실제 쿼리 등록 문서는 138개로 늘었으며 GraphQL Java Validator 검증 4개 테스트가 통과했다.
- `node --test scripts/test-cms-page.cjs`: 상태별 동작·읽기 전용·회사 미선택 차단·전송과 비동기 오류·13종 진입점을 검증하는 7개 테스트 통과.
- `bash scripts/verify-cms-webui.sh`: PASS 14 / FAIL 0.
- 전체 CMS 회귀 673개, 관리자 대상 테스트 6개(SDL 4·권한 1·템플릿 1) 통과.
- resolver/controller의 기존 회귀 테스트도 통과했으나 로그인된 HTTP 요청부터 DB 저장까지 이어지는 E2E는 검증하지 않았다. 이 한계는 단계 5에서 추적한다.
