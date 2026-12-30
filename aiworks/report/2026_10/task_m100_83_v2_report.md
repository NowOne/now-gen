# #83 CMS 관리자 E2E 테스트 상세 보고서

## 1. 문서 정보

- 수행일: 2026-10-27
- 대상 이슈: #83 — GraphQL·WebUI 콘텐츠 관리 화면 구현
- 작업 브랜치: `local/task83`
- 목적: 지금까지 수행한 브라우저 E2E의 절차·관찰 결과·결함·재검증·한계를 기록한다.
- 구분: 기존 [구현 결과보고서](task_m100_83_report.md)에 대한 후속 상세 보고서다. 신규 테스트를 수행한 기록이 아니라 기존 수행 결과의 정리다.
- 작업 상태: 최종 검수 대기. 커밋·push·merge·이슈 종료는 수행하지 않았다.

## 2. 환경과 사전 조건

| 항목 | 내용 |
| --- | --- |
| 실행 서버 | `now-mvc-server/now-admin-mvc-server`, 로컬 8021 포트 |
| 로그인 주소 | `http://localhost:8021/mng/login` |
| 인증 | 작업지시자가 실제 브라우저에서 로그인. 비밀번호를 수집하거나 계정 권한을 임의로 변경하지 않음 |
| 거부 확인 계정 | 로그인 ID `test`, 표시 이름 `Test(테스트)` |
| 허용 확인 계정 | 로그인 ID `bandisso`, 표시 이름 `Bandisnc`, 시스템 관리자 역할 |
| 회사 | `corpcompany0001`, 화면 표시 `나우원` |
| DB | 검증 서버의 인메모리 H2와 개발용 초기 데이터 |
| 화면 구성 | Grid 9종·Tree 2종·복합 2종 |
| 통신·영속성 | 실제 관리자 GraphQL endpoint와 실제 JPA 저장 경로 |

### 2.1 검증 서버 실행 조건

기본 classpath 설정에서는 로그인 템플릿 `/admin/loginForm`을 해석하지 못했다. 공통 로그인 소스를 변경하지 않고 검증 실행에만 파일 기반 Thymeleaf prefix를 지정했다.

```bash
./gradlew :now-mvc-server:now-admin-mvc-server:bootRun \
  --args='--spring.thymeleaf.prefix=file:/Users/nowone/nowworks/now-msa/now-cm/now-cm-webui/src/main/resources/templates/' \
  --console=plain
```

위 절대경로는 수행 환경의 경로이며 다른 환경에서는 저장소 위치에 맞춰 바꿔야 한다. 이 조건에서의 성공을 기본 배포 설정의 정상 동작으로 확대하지 않는다.

### 2.2 증거 해석 기준

- **실제 E2E**: 로그인된 브라우저에서 실제 화면을 조작하고 서버 응답·목록·트리·상태 변경을 관찰한 결과다.
- **실제 API 검증**: 로그인된 브라우저에서 기존 공통 GraphQL 전송 경로를 호출한 결과다. 화면 입력·클릭을 포함한 E2E와 구분한다.
- **임시 설정 검증**: 결함 진단 중 브라우저 UI 생성 경계에 수정 설정을 적용한 결과다. 새 배포물 검증으로 간주하지 않았다.
- **최종 배포물 검증**: 수정된 서비스·WebUI JAR를 생성하고 서버를 재기동한 뒤, 임시 UI 설정 변경 없이 다시 수행한 결과다.
- 화면 표시·목록 반영·서버 오류·브라우저 console을 관찰했다. 전체 HAR·스크린샷 묶음을 별도 증거 파일로 저장한 것은 아니다.

## 3. 화면 13종 접근·초기화 결과

아래 경로는 모두 `http://localhost:8021` 기준이다. 거부 계정은 13종 모두 접근 거부 화면을 반환했고, 허용 계정은 13종 모두 접근이 허용됐다.

| 번호 | URL | 형태 | 수정 배포물의 초기화 결과 |
| --- | --- | --- | --- |
| 1 | `/adm/cms-content` | Grid | DataTables 1개 |
| 2 | `/adm/cms-content-media-ref` | Grid | DataTables 1개 |
| 3 | `/adm/cms-content-pub-event` | Grid | DataTables 1개 |
| 4 | `/adm/cms-content-review` | Grid | DataTables 1개 |
| 5 | `/adm/cms-content-revision` | Grid | DataTables 1개 |
| 6 | `/adm/cms-preview-token` | Grid | DataTables 1개 |
| 7 | `/adm/cms-route` | Grid | DataTables 1개 |
| 8 | `/adm/cms-webhook` | Grid | DataTables 1개 |
| 9 | `/adm/cms-webhook-event` | Grid | DataTables 1개 |
| 10 | `/adm/cms-board` | Tree | 실제 트리 1개 |
| 11 | `/adm/cms-taxon` | Tree | 실제 트리 1개 |
| 12 | `/adm/cms-content-board` | 복합 | DataTables 2개·실제 트리 1개 |
| 13 | `/adm/cms-content-taxon` | 복합 | DataTables 2개·실제 트리 1개 |

최종 재검증에서 13종 모두 브라우저 console 오류와 CMS 오류 메시지가 없었다. 범용 Create 버튼도 노출되지 않았다. 이것은 **접근·초기화 검증**이며 모든 화면의 모든 업무 버튼을 검증했다는 뜻은 아니다.

### E2E-01. 계정별 화면 접근

1. `test`로 로그인하고 회사 선택 표시를 확인한다.
2. 위 CMS URL 13종을 같은 인증 세션으로 GET한다.
3. `bandisso`로 다시 로그인해 같은 URL 13종을 확인한다.

**관찰 결과**

- `test`: 13종 모두 `접근이 거부 되었습니다.` 오류 화면.
- `bandisso`: 13종 모두 화면 접근 허용.
- 거부 응답의 HTTP 상태는 **403이 아닌 200**이었다. 화면 접근은 거부됐지만 상태 코드 의미는 별도 공통 오류 처리 문제로 남겼다.
- 접근 검사기 우회·임의 권한 부여는 하지 않았다.

## 4. 실제 업무 시나리오

### E2E-02. 콘텐츠 작성·저장·재조회

1. `/adm/cms-content`에서 도메인 Add 버튼을 누른다.
2. 제목 `CMS E2E #83 20261027`, HTML 본문, 변경 메모를 입력한다. 소유자는 따로 입력하지 않는다.
3. Save를 누르고 dialog 닫힘·성공 메시지·목록 반영을 확인한다.
4. 기존 GraphQL 조회 경로로 저장된 콘텐츠 정보를 확인한다.

**결과: 성공**

- 콘텐츠가 DRAFT로 저장되고 작업중 리비전 OID가 생성됐다.
- 회사 `corpcompany0001`, 소유자·감사 사용자 `sysuseroid`가 반영됐다.
- 콘텐츠 OID: `NOW01M5XE2GP8EY2AT09WDDQC5JFS`
- 작업중 리비전 OID: `NOW01M5XE2GP9EBYTMWV6C8BPSDQ2`
- 이 데이터는 결함 수정 후 서버 재기동 시 초기화됐다. 현재 DB에 그대로 존재한다고 가정하면 안 된다.

### E2E-03. 검토 요청과 작성자 자신의 승인 거부

1. 위 콘텐츠 행의 Submit review를 누른다.
2. 피드백 `#83 E2E 검토 요청`을 입력하고 저장한다.
3. 상태와 행 버튼 변경을 확인한다.
4. 같은 작성자 계정으로 Approve를 실행한다.

**결과: 검토 요청 성공·자기 승인 거부 확인**

- 상태가 DRAFT→REVIEW로 변경됐다.
- Submit review 대신 Approve·Reject가 표시됐다.
- 작성자 자신의 승인 요청은 서버에서 거부됐고 dialog 안에 오류가 표시됐다.
- 별도 검토자의 승인 성공이나 승인 후 실제 발행까지 확인한 것은 아니다.

### E2E-04. 리비전·리뷰 읽기 전용 이력

1. `/adm/cms-content-revision?cntOid={콘텐츠OID}`에 접근한다.
2. `/adm/cms-content-review?cntOid={콘텐츠OID}`에 접근한다.
3. 목록 내용과 행 동작을 확인한다.

**결과: 성공**

- 리비전: versionNo 1, 저장한 제목, HTML 포맷을 표시했다.
- 리뷰: SUBMIT, 작성자, 입력한 피드백, DRAFT→REVIEW 전이를 표시했다.
- 두 목록의 행 동작은 Details만 제공했다. 없는 전용 CRUD 루트를 호출하는 동작은 사용하지 않았다.

### E2E-05. 발행 예약→취소

1. `/adm/cms-content-pub-event`의 Schedule을 누른다.
2. 콘텐츠·리비전 OID와 다음 날의 예약 시각을 입력한다.
3. SCHEDULED 행과 명령 버튼을 확인한다.
4. 해당 행의 Cancel을 실행한다.

**결과: 성공**

- 예약 후 SCHEDULED와 Cancel·Publish now 버튼이 표시됐다.
- 취소 후 CANCELED로 변경되고 행에는 Details만 남았다.
- 실제 즉시 발행·예약 워커 실행·공개 노출은 수행하지 않았다.

### E2E-06. 라우트 작성·저장

1. `/adm/cms-route`에서 Add를 누른다.
2. 콘텐츠 OID, locale `ko`, 경로 `/cms-e2e-83-20261027`을 입력한다.
3. 저장 후 목록을 확인한다.

**결과: 성공**

- 입력한 locale·경로·콘텐츠와 ENABLED 상태가 표시됐다.
- 경로 해석의 공개 콘텐츠 반환·대표 지정 등 모든 라우트 동작을 수행한 것은 아니다.

### E2E-07. 게시판·분류 작성과 트리 반영

수정된 배포물에서 각각 수행했다.

| 화면 | 주요 입력 |
| --- | --- |
| 게시판 | GENERAL, 코드 `E2E83`, 이름 `CMS E2E #83 게시판`, slug `e2e83-board` |
| 분류 | CATEGORY, 코드 `E2E83`, 이름 `CMS E2E #83 분류`, slug `e2e83-taxon` |

1. 각 Tree 화면의 도메인 Add를 누른다.
2. 위 값을 입력하고 저장한다.
3. 성공 메시지와 실제 트리의 노드 표시를 확인한다.

**결과: 두 화면 모두 성공**

부모 이동·순환 방지·기본 게시판 지정·전체 활성/비활성 조합까지 수행한 것은 아니다.

### E2E-08. 콘텐츠-게시판 연결→해제

1. `/adm/cms-content-board`에서 콘텐츠 선택 버튼을 누른다.
2. 대상 Tree에서 테스트 게시판을 선택한다.
3. Connect selected를 누른다.
4. 연결 목록을 확인하고 Unlink를 실행한다.

**결과: 수정된 배포물에서 성공**

- 연결 목록에 콘텐츠·게시판 OID와 ENABLED 상태가 표시됐다.
- Unlink·Reorder·Set primary 도메인 명령이 표시됐다.
- 해제 후 연결 목록에서 사라지고 Unlink 버튼이 없어졌다.
- Reorder·Set primary의 실행 성공은 이 시나리오에서 검증하지 않았다.

### E2E-09. 콘텐츠-리비전-분류 연결→해제

1. `/adm/cms-content-taxon`에서 콘텐츠를 선택한다.
2. 해당 콘텐츠의 리비전 선택값이 채워지는 것을 확인한다.
3. 대상 Tree에서 테스트 분류를 선택하고 연결한다.
4. 연결 목록을 확인한 뒤 Unlink를 실행한다.

**결과: 수정된 배포물에서 성공**

- 연결 목록에 콘텐츠·리비전·분류 OID가 표시됐다.
- 해제 후 연결 목록에서 사라지고 Unlink 버튼이 없어졌다.
- 재기동 전에는 분류 fixture를 API로 만든 진단 실행도 있었으나, 최종 재검증에서는 새 배포물의 분류 UI로 작성한 대상을 사용했다.

### E2E-10. 미리보기 토큰 발급→실제 JPA 저장→폐기

**사전 준비**: 서버 재기동으로 기존 데이터가 사라져, 기존 GraphQL 경로로 새 콘텐츠와 `ko` locale의 `/cms-e2e-83-token` 라우트를 만들었다. 이 준비는 API 호출이며 UI 작성 E2E와 구분한다.

1. `/adm/cms-preview-token`의 Issue token을 누른다.
2. 준비한 콘텐츠 OID·locale·경로·현재부터 1시간 후 만료 시각을 입력한다.
3. 발급 응답과 목록을 확인하고 응답 dialog를 닫는다.
4. 행의 Revoke를 실행하고 목록을 확인한다.

**최초 결과: 실패**

- 서버에서 `CmsPreviewTokenEntity ... must be manually assigned before calling persist()`가 발생했다.
- UI가 오류를 표시했으며 이 실행을 발급 성공으로 처리하지 않았다.

**수정 후 새 배포물 재검증: 성공**

- 발급 성공 응답에 OID와 원문 토큰이 있었다. 토큰 원문 자체는 문서·검증 출력에 기록하지 않았다.
- 목록에는 토큰 해시가 노출되지 않았다.
- 폐기 후 DISABLED로 바뀌고 Revoke 버튼이 없어졌으며 dialog가 닫혔다.
- 공개 검증 API를 통한 원문 토큰 사용·변조·만료 전체 시나리오는 이번 브라우저 E2E에서 수행하지 않았다.

## 5. 실제 API 보안 확인: tenant 입력 덮어쓰기

새 배포물의 로그인된 브라우저에서 기존 공통 GraphQL 전송 경로를 사용했다.

1. 콘텐츠·리비전 작성 입력의 `compOid`에 `foreign-company-e2e`를 보낸다.
2. 라우트 작성 입력에도 같은 조작값을 보낸다.
3. 저장 응답의 회사와 콘텐츠 소유자를 확인한다.

**결과**

- 콘텐츠·라우트 모두 `compOid=corpcompany0001`로 저장 응답이 반환됐다.
- 콘텐츠 소유자는 `sysuseroid`였다.
- 새 콘텐츠 OID: `NOW01M5XEV3VDEM7S4Y34531N5WS8`
- 새 작업중 리비전 OID: `NOW01M5XEV3VRETJ8JAPACXVEEXWM`
- 새 라우트 OID: `NOW01M5XEV3XMEBJTNQQKSSMVW1SQ`

이 결과는 **로그인 회사 값의 서버 주입** 증거다. 실제 다른 회사 소유 데이터를 준비한 조회·수정 차단 테스트는 아니므로 전체 tenant 격리 성공으로 해석하지 않는다.

## 6. 발견 결함과 수정 후 재검증

### 결함 A. Tree의 없는 Grid 검색 폼 초기화

- 증상: Tree 2종·복합 2종에서 `CmDatePicker.init`의 `Cannot convert undefined or null to object` 오류로 트리 초기화 중단.
- 원인: Tree에는 Grid 검색 폼이 없지만, 항목별 날짜 filter 설정이 남아 위젯 초기화를 시도했다.
- 진단: `filter=false`만 적용해도 공통 초기화가 항목별 위젯을 생성하는 것을 재현했다.
- 수정: CMS Tree에 한정해 `filter=false`와 항목별 `filter=null`을 적용했다. 공통 Grid/Tree 구현은 변경하지 않았다.
- 부수 보완: `toolbar.compShow.add=false`로 범용 Create 버튼의 도메인 입력 우회 노출을 막았다.
- 회귀: 실패하는 Node 테스트를 추가·보강한 뒤 통과 확인. 최종 배포물의 Tree/복합 초기화와 실제 저장·연결 동작도 재확인했다.

진단 중 브라우저에 임시 설정을 적용한 실행은 최종 배포물 결과와 구분했다. 별도 정적 서버를 통한 스크립트 로드는 CSP에 의해 차단됐으며 CSP를 완화하지 않았다. 이후 최종 검증은 재기동된 정상 배포 경로로 수행했다.

### 결함 B. 토큰 발급의 OID 미생성

- 증상: 실제 JPA persist가 식별자 미지정 오류로 실패.
- 원인: `DefaultCmsPreviewTokenService.issue()`가 OID 없는 DTO를 `super.add()`에 전달했다. 이 메서드는 ID를 만들지 않고 repository에 위임한다.
- 회귀 테스트: `DefaultCmsPreviewTokenServiceTest.issue_shouldAssignIdentifierBeforeRepositoryAdd`.
- 실패 확인: repository에 전달된 OID가 null이라 테스트가 실패했다.
- 수정: 발급 DTO 생성 시 `.oid(newOid())`를 설정했다.
- 재검증: 토큰 서비스 테스트 통과 후 서비스·WebUI를 재배포하고 E2E-10의 발급·폐기를 실제 DB 경로로 성공시켰다.

## 7. E2E가 아닌 보조 검증

아래 결과는 E2E 시나리오 수에 합산하지 않는다.

| 검증 | 결과 | 범위 |
| --- | --- | --- |
| CMS 대상 6모듈 테스트 | 674개 통과 | 기존 도메인/controller/JPA/실행 모듈 회귀와 토큰 ID 회귀 |
| 관리자 대상 테스트 | 6개 통과 | SDL·실제 등록 문서, H2 시드·접근 검사기, Thymeleaf fragment 조립 |
| Node 테스트 | 8개 통과 | 상태별 UI 계약, Tree filter 설정, 전송·비동기 오류, 진입점 |
| 정적 검사 | PASS 14 / FAIL 0 | 스키마·등록 이름·매핑·tenant UI 설정 |
| GraphQL 문서 검증 | 138개 문서 | 실제 공통 팩토리 출력과 SDL 정합성 |
| 별도 브라우저 DOM 검증 | 13종 모듈 초기화·입력 7종 요청 변수 생성 | 실제 jQuery·CMS 모듈, UI/전송 어댑터 대체. 실제 저장 증거는 아님 |
| `git diff --check` | 통과 | whitespace 검사 |

일반 자동 테스트는 총 688개다. **E2E 자동 테스트 688개를 실행했다는 뜻이 아니다.**

## 8. 미검증·잔여 사항

1. 별도 검토자의 승인 성공→실제 발행 완료·공개 노출.
2. 다른 회사 실데이터의 전체 조회·수정 격리, 회사 미선택 상태의 실제 브라우저 전환 흐름.
3. 외부 미디어 저장 연동, 실제 웹훅 전송·수신·서명 확인. 임의 외부 전송은 수행하지 않았다.
4. 부모 이동·정렬·대표 지정 등 모든 도메인 명령의 조합, 전체 반응형·접근성 감사.
5. 기본 classpath 로그인 템플릿 문제와 접근 거부 HTTP 상태 200 문제. 공통 동작은 이번 작업에서 수정하지 않았다.
6. 관리자 전체 테스트의 기존 `/hi/**`, `/api/hi/**` 관련 실패 2건. 대상 테스트 통과를 전체 관리자 테스트 통과로 확대하지 않는다.
7. 운영 DB 권한 시드 반영·운영 환경 검증. 개발용 로컬 환경만 사용했다.

## 9. 테스트 데이터·정리 상태

- 검증 데이터는 `CMS E2E #83` 등 구분 가능한 이름으로 작성했다.
- 재기동 전의 콘텐츠·예약/취소 이벤트·라우트·매핑 데이터는 인메모리 DB 초기화로 사라졌다.
- 최종 실행의 콘텐츠·라우트·비활성 토큰·게시판·분류는 검증 DB에 남겼다. 두 매핑은 UI에서 연결 해제했다.
- 검증용 브라우저 sessionStorage 키 `cmsE2e83Content`를 제거하고 콘텐츠 관리 화면으로 복귀했다.
- 진단용 정적 파일 서버는 종료했다. 관리자 검증 서버는 실행 상태로 유지했다.
- 사용자 기존 데이터를 삭제하거나 계정 권한·CSP를 임의 변경하지 않았다.
- 비밀번호와 토큰 원문은 이 문서에 저장하지 않았다.

## 10. 관련 기록

- [구현 결과보고서](task_m100_83_report.md)
- [단계 5 상세 실행 기록](../../working/2026_10/task_m100_83_stage5.md)
- [2026-10-27 작업 기록](../../todos/2026_10/todo_20261027.md)
