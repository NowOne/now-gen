---
type: Report
title: "연동·관리자 서버·생성기에서 유지할 경계"
description: "연동과 관리자 서버, 생성기의 운영 Java 검토에서 유지해야 할 책임 경계와 시험 근거를 정리한다."
tags: [연동, 서버, 생성기]
---
# 연동·관리자 서버·생성기에서 유지할 경계

[시작점](../guide/README.md) · [연동 모듈 지도](../ref/now-inter.md) · [서버](../ref/now-mvc-server.md) · [도구](../ref/now-misc.md)

이번 검토의 대상은 앞서 변경한 파일을 제외한 운영 Java 202개다. 모듈별 숫자는 이번에 읽은 파일 수다. 아래 시험명은 변경 시 확인할 근거이며 모든 파일에 직접 단위 시험이 있다는 뜻은 아니다.

```mermaid
flowchart LR
    FORM["일반·관리자 화면"] --> WEB["web-common · 요청 필드와 버퍼"]
    SEC["security-impl · 인증 제공자"] --> API["common · 업무 계약"]
    WEB --> API
    API -. 구현 .-> IMPL["common-impl"]
    IMPL --> DOMAIN["HR·LOGIN·CT·SHARE 연동"]
    MVC["관리자 서버 · 설정과 빈 선택"] --> SEC
    MVC --> FORM
    GEN["now-cm-gen"] --> PLAN["출력 계획 · 미리보기"]
```

## 연동 모듈

| 모듈 | 호출 경로와 유지할 차이 | 확인할 시험 |
|---|---|---|
| `common` 27 | `AuthCheck`는 계정 인증, `LoginCheck`는 SID 갱신과 두 만료 시점, `Logout`은 종료 요청을 전달한다. 공통 필드만 보고 요청을 합치면 수명 관리가 섞인다. `AjaxGqlDTO.Result`의 단건과 완성된 응답 맵도 구분한다. | `AjaxGqlDTOTest.java`는 읽기 전용 맵을 단건으로 감쌀 때 입력을 변경하지 않는지, 이미 구성된 맵의 키가 유지되는지 확인한다. |
| `common-impl` 28 | `HrLoginAccessListener`는 HR 변경을 독립 계정에 적용하지 않는다. `DefaultLoginSessionInterService`는 SID·회사·사용자를 함께 대조한다. `DefaultEventHistoryService`는 요청별 순번을 붙이고 `DefaultRollbackEventInterService`는 대상과 이전 OID를 확인한 뒤 발행을 지연한다. | `HrLoginAccessTest.java`에서 계정 제한과 HR 제한의 독립 해제, `DefaultEventHistoryServiceTest.java`에서 ADD의 이전 값 제외와 동일 요청의 순번, `RegisteredEventListenerRollbackTest.java`에서 이력 롤백 시 복구 생략을 본다. |
| `security-impl` 18 | `AbstractSecurityConfig`가 인증 제공자와 실패·만료 처리기를 조립한다. 메뉴 이동, 401·403 상태, CSRF 구분은 각 처리기에 남기고 GraphQL과 AJAX 본문만 공유한다. | `SecurityErrorResponseTest.java`는 JSON 요청이 GraphQL 경로와 겹칠 때 오류 형식, 만료된 API의 401, 브라우저용 이동 전략을 구분한다. |
| `web-admin-impl` 6 | `DefaultAdminTemplateHtmlHttpAction.prepareMenu`에서 로그인·권한·관리자 뷰를 순서대로 확인한다. 회사 locale은 로그인 사용자 기준이며 Client 결정과 별도다. | `A2uiPageControllerTest.java`의 접근 결정·미등록 경로 검사와 `ClientResolutionTest.java`의 호스트·경로 경계 검사를 함께 본다. |
| `web-common-impl` 15 | `DefaultSnsAuthHttpAction`의 시작 시점 Client와 일회성 상태를 콜백에서 소비한다. `PersistHttpParamService`는 삭제와 읽기를 결합한다. 세션 후처리 실패 시 해당 SID만 닫는다. | `DefaultSnsAuthHttpActionTest.java`는 연속 시작 시 교체를, `PersistHttpParamServiceTest.java`는 DB 소비 실패 후 세션 값 재사용 금지를, `DefaultLoginHistoryTest.java`는 다른 로그인 SID 보존을 검사한다. |

두 비밀번호 변경 액션은 이전 검토에서 만든 `web-common`의 [PasswordChange](../../adapters/integration/web-common/src/main/java/com/nowone/web/http/action/PasswordChange.java)를 공유한다. 키가 없으면 복호화기를 호출하지 않는다. 키가 있으면 현재·새 비밀번호 암호문만 넘긴다. `PasswordChangeTest.java`는 UTF-8 변환과 성공·실패 직후의 평문 버퍼 초기화를 함께 검사한다. 관리자 오류 화면과 일반 요청의 예외 전파는 다르므로 각 액션에 남긴다.

### 솔루션에서 교체할 인증 구현

`CommonBeanConfig`의 기본 키 서비스와 `serverKeyPairService`는 다른 빈이다. `AuthenticationBoundaryTest.java`는 서로 다른 가상 바이트를 넣어 `ServerKeyPairInterService.publicToBase64()`가 공개 필드만 선택하는지 확인한다. 이전 필드 선택 오류만으로 운영 환경에 키가 노출됐다고 단정할 수 없다.

`AlwaysTrueTwoFactorInterService`는 문자 배열을 받는 모의 구현이다. 실제 추가 인증을 요구하는 솔루션은 `TwoFactorInterService`에 검증기를 연결해야 한다. 현재 `SecurityAuthenticationProvider`가 전달하는 문자열과 누락값은 모의 구현이 거절한다. 인증값은 기록하지 않는다. 이 시험은 실제 인증 공급자의 검증 성공을 보장하지 않는다.

## 관리자 서버 41개

- `ClientConfig`의 첫 일치 매핑을 `RequestClientResolver`가 사용한다. 사용 기간이나 사용자 소속이 맞지 않으면 거부한다. `ClientResolutionTest.java`는 만료된 Client와 허용되지 않은 기본값을 확인한다. `AdminSessionControllerTest.java`는 불완전한 인증과 컨텍스트 경로 안의 페이지 접근을 확인한다.
- `FileHttpBrowseController`와 `DefaultFileUploadService`의 경계는 파일 소유권과 실제 저장이다. `FileHttpContractTest.java`는 공통 업로드 모듈만 스캔했을 때 엔드포인트가 생기지 않는지, 취소 시 논리 파일 삭제를 호출하지 않는지 검증한다.
- `AsyncConfig`는 작업에 요청 문맥을 전달한다. `RegisteredEventListenerAsyncTest.java`는 바인딩된 문맥과 문맥 없는 작업을 구분한다. 검토 당시의 빈 CMS 설정 클래스와 파일 제외 목록은 [스타터 조립](../design/architecture.md#solution-assembly)으로 정리했다.
- `GlobalErrorAdviceContractTest.java`는 API 오류 JSON과 일반 화면 오류 뷰를 구분한다. `GraphQlDataFetcherExceptionResolverContractTest.java`는 GraphQL 공개 오류와 원 예외의 연관을 확인한다.

## 생성기 67개

`SourceGenMain` → `DbmlParser` → `SourceGenerateService` → `OutputPlan` 순으로 읽는다. 실제 선택 목록은 열거형이 결정한다. Flutter·RSocket용 추상 클래스가 있어도 기본 산출물로 등록된 것은 아니다. `now-quality`는 시험 전용으로 운영 Java가 없다.

[공통 리소스 렌더러](../../tools/ai/src/main/java/com/nowone/cm/gen/source/generator/abst/AbstractResourceGenerator.java)는 빈 별칭과 키 조립을 공유한다. 일반·트리 템플릿 선택, 구현·이벤트 패키지, 저장소·서비스 REST 클라이언트 이름은 각 생성기가 맡는다. 기존 템플릿의 `resouceName` 철자를 유지한다.

- `ResourceGeneratorTest.java`는 단일 키 추출문, REST 클라이언트 두 주입 방식, 구현과 리스너의 경로를 검사한다.
- `GraphQlGeneratorTest.java`는 복합키 순서와 트리 전용 동작을 확인한다. 이 시험은 렌더링 수준이다. 실제 DBML 입력 가능 범위는 `DbmlGenerationTest.java`의 잘못된 모델 거절·바이너리 키·경로 충돌·무기록 미리보기로 확인한다.
- 변경 전후 같은 템플릿으로 14종을 메모리에서 렌더링했다. 일반·트리, 도메인 접두어 유무, 키 1·2·10개의 168개 조합에서 생성일 행을 제외한 ID·경로·파일명·본문이 일치했다. 생성된 프로젝트의 실행 성능을 측정한 결과는 아니다.
