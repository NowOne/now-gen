# GitHub #58~#74 통합 결과와 독립 검증

2027-01-02 · NowOne/now-gen · Windows, OpenJDK 25, H2, Chrome

**요청 범위 17건의 수락 조건을 통과했다.** 기존 모듈 구조를 유지하고 번호 순으로 각 작업을 검증·커밋한 뒤 `local/devel`에 통합했다. 각 이슈에 요약을 남기고 완료로 종료한 뒤 다음 번호로 진행했다. 17건 모두 GitHub에서 `CLOSED / COMPLETED`로 다시 확인했다. 아래 커밋은 로컬 이력이며 원격 브랜치에 푸시하거나 운영에 배포하지 않았다.

구현에 참여하지 않은 검증자 3명이 #58~#63, #64~#69, #70~#74로 나눠 이슈와 코드, 시험을 대조했다. #74 통합 시점 `a926ba82`에서 발견한 아래 5건을 `6133c4bc`에서 수정하고 각 검증자가 다시 확인했다. 교정 통합 커밋 `1d74d6bc`의 파일 트리가 교정 커밋과 일치한다. 다른 작업의 동시 통합분은 위 17건에 포함하지 않았다.

## 독립 검증에서 수정한 동작

| 이슈 | 재현 조건 | 수정 후 확인 |
|---|---|---|
| #60 | 초기 자원의 Client 식별자 불일치와 로그인 Client 기준의 선택 | H2·PostgreSQL 초기 자원 각 56건의 참조를 맞추고 대상 자원 기준으로 판정했다. H2 메뉴·자원 양쪽에서 권한 수 0→1→2→1→0과 남은 권한 이름을 확인했다. |
| #62 | 운영자가 표준 코드와 확장형 고정 코드의 상태까지 변경 | 상태 변경을 거절하고 허용된 표시명은 보존했다. 공통 업무 시험 178건을 통과했다. |
| #64 | 세 번째 파기 권한 검사에서 철회되면 선점 정보가 남음 | 거절 시 선점 트랜잭션을 롤백했다. 원본 파일, 행 전체와 부모 집계의 보존 및 거절 감사를 확인했다. |
| #70 | 이력 대상 외 필드 편집 후 초기화하면 다음 편집의 첫 취소가 누락 | 초기화 후 새 이력에서 첫 변경을 취소해 초기값으로 복귀했다. |
| #71 | 이전 답을 바꿔 건너뛴 단계의 잘못된 숫자가 제출을 차단 | 건너뛴 단계는 검증에서 제외하고 다시 선택할 경우 입력값을 보존했다. |

#73·#74는 H2 관리자 서버에서 로그인해 명령 팔레트로 기존 등록 폼을 열고 즐겨찾기를 추가·고정한 다음 재접속 후 상태와 삭제 결과까지 확인했다. 기존 화면 설계 시험에서도 방문 기록과 화면 저장 요청을 구분했다.

## 전체 검증

전체 도메인을 검사했을 때 #58·#62·#68·#69에서 구체 빈을 직접 주입하는 의존 6건이 드러났다. `083858b9`에서 공통 코드 배치, 배포 정의 반영, HR 필드 정책은 내부 인터페이스에, 결재 요청은 기존 `ApprovalService.Action`에 연결했다. 관련 검증자 2명이 교정분의 회사·권한·트랜잭션 경계를 다시 검토했다. `local/devel` 통합 커밋 `00279c85`의 파일 트리가 이 코드와 일치한다.

| 검사 | 결과 |
|---|---|
| 구조와 모듈 조립 | `checkArchitectureLayout`, `checkComponents` 통과. 112개 모듈, BOM 104개, 참조 331개 확인 |
| 전체 도메인 아키텍처 | `:now-quality:qualityArchitecture -Pdomain=all`에서 빈 주입 1건과 도메인 경계 15건 모두 통과 |
| 변경 모듈 | 공통 업무 178건, HR 386건 재실행. 실패·건너뜀 0건. 두 모듈과 HR 결재 모듈의 Spotless 검사 통과 |
| 전체 Gradle | `test -Pdomain=all` 성공. XML 3,535건 중 3,502건 통과, 실패·오류 0건, 건너뜀 33건. 최종 실행에서 1,300건을 다시 실행했고 입력이 같은 2,202건은 기존 결과를 확인했다. |
| 관리자 UI | 타입 검사, 단위 시험 84건, 빌드와 Chrome 미리보기 58개 화면 통과 |
| H2와 Chrome | 실서버에서 화면 58개를 열었다. 실패 0개, 빈 목록 18개였다. 등록·수정·삭제 후 재조회 21개 시나리오와 재기동 후 권한 회수, 파일 업로드·재조회·취소 후 접근 거부를 확인했다. |
| 배포 형식 | 관리자 실행 JAR과 H2에서 부서 조회, 첨부 재시도와 취소, 취소 후 지연 전송 거절을 확인했다. 공통 코드 동시 수정과 첨부 모듈 유무에 따른 CMS 저장도 통과했다. |
| 요구와 문서 | 요청한 요구 17건이 모두 충족 상태다. 전체 저장소는 제품 요구 181개 중 충족 167개, 부분 6개, 미구현 3개, 해당 없음 5개다. 별도 세부 조건 233개 모두 연결됐으며 문서 검사 오류는 0건이다. |

별도 실행한 6건까지 합치면 **총 3,508건 통과, 27건 미실행**이다. 전체 Gradle 검사에 사용한 명령은 `gradlew.bat --offline --build-cache --console=plain --max-workers=4 test -Pdomain=all --continue -x installNowJsDependencies`이다. 이미 설치된 UI 의존성을 썼다. XML의 시험 건수를 합산했으며 같은 시험의 재실행 횟수는 더하지 않았다. 기본 설정에서 건너뛴 33건 중 `A2uiBrowserTest` 2건, `CmsAttachmentBrowserTest` 2건, `NowJsViteJarTest` 1건, `ShareCodeBrowserTest` 1건을 통합본에서 별도로 실행해 모두 통과했다. 나머지 27건은 CMS 인수·배포·복구, 직원 게시판, 회사·일반 브라우저, Google SSO 및 알림 전달 등 조건부 시험이며 통과 수에 포함하지 않았다.

## 작업 전부터 재현되는 검사 실패

| 검사 | 대조 결과 |
|---|---|
| 도메인 인자 없는 `:now-quality:test` | [기본 설정](../../../gradle/quality.gradle)은 `now-am`만 불러온다. 착수 전 `5813717c`과 #74 통합본 및 1차 교정본에서 `BeanDependencyTest`가 보고한 AM 컨트롤러와 `GqlService` 사이의 참조 16건과 실패 문구가 동일했다. 전체 도메인을 지정하면 이 16건이 사라진다. 전체 도메인에서 별도로 발견한 이번 변경의 6건은 위와 같이 교정했다. |
| `python -B tools/verification/check_workflow.py --all` | 검증 도구 단위 시험 243건 중 242건 통과, 1건 실패. [도메인 등록표](../../../gradle/quality-domains.json)의 `adapters/integration`과 `adapters/integration/chat-web`이 겹친다. `5813717c`에서도 같은 경로의 소유자가 2개로 판정됐다. |

두 검사를 통과로 집계하지 않았다. 기존 검사 규칙과 채팅 모듈의 소유 범위는 변경하지 않았다.

## 적용 전 확인할 사항

- #58은 최초 소비자인 공통 코드 서비스에 연결했다. 파일당 100행, 2 MiB, XLSX 10시트가 한도다. 비동기 실행기는 인증과 회사 정보를 복원해야 한다.
- #60의 초기 데이터 수정은 새 설치에 적용된다. 기존 설치에서는 자원과 Client의 참조 일치 여부를 확인해야 한다. #63은 기존 `now_share_group`에 nullable 열 `deletion_id VARCHAR(36)`, `prior_status VARCHAR(20)`이 필요하다. 과거 삭제 이력을 추정하지 않는다.
- #64의 승인·감사 원장, #65의 회사별 중복 방지, #66의 외부 공유 정책, #67의 PDF 변환기는 선택형이다. 중복 방지는 불변 파일과 하드 링크를 지원하는 로컬 저장소에서 검사했다. 공유 링크는 단일 인스턴스에서 24시간 유효하며 재시작하면 사라진다. 관리자의 파일 경로에는 기존 인증·인가가 적용된다. 익명 다운로드는 제공하지 않는다. 외부 정책과 PDF 변환기는 시험용 구현으로 확인했다.
- #68·#69의 HR 필드는 회사별 허용 목록을 따른다. 승인 반영에는 HR 결재 모듈과 회사별 `now_hr_field_change` 테이블이 필요하다. 폼과 검색의 변경 영향은 검토 항목이며 자동으로 재작성하지 않는다.
- #74는 사용자·회사·Client별로 즐겨찾기 50개와 최근 방문 20개를 서버에 저장한다. 다중 인스턴스에서는 원자적 갱신과 잠금을 지원하는 공유 저장소가 필요하다.
- 실제 PostgreSQL, GraalVM Native Image, macOS 기기와 다중 서버 환경은 검증 범위에서 제외했다. 운영 DB와 파일을 변경하지 않았다. 이 결과는 [출시 판정](../../../docs/requirements/release.md)과 별개다.

## 이슈별 결과와 종료 근거

번호를 누르면 GitHub의 종료 요약을, 제목을 누르면 작업별 수락 조건과 검증 범위를 볼 수 있다. 작업 커밋은 각 통합 커밋의 두 번째 부모와 일치한다.

| 이슈 | 결과보고서 | 요구 | 작업 커밋 | 통합 커밋 |
|---|---|---|---|---|
| [#58](https://github.com/NowOne/now-gen/issues/58#issuecomment-8298997845) | [메타데이터로 XLSX·CSV 양식과 검증 결과 제공하기](github-nowone-now-gen-58.md) | REQ-077 | `e2e93897` | `19d535db` |
| [#59](https://github.com/NowOne/now-gen/issues/59#issuecomment-8299071822) | [일괄 실행 자격을 판정하고 유효 대상 확인받기](github-nowone-now-gen-59.md) | REQ-122 | `58259e02` | `b66acd35` |
| [#60](https://github.com/NowOne/now-gen/issues/60#issuecomment-8299153171) | [그리드 일괄 동작과 배치를 연결하고 권한 재판정하기](github-nowone-now-gen-60.md) | REQ-121 | `4e6eb0be` | `8b2785a8` |
| [#61](https://github.com/NowOne/now-gen/issues/61#issuecomment-8299223157) | [허용 범위별 캐시 초기화·감사·통계 제공하기](github-nowone-now-gen-61.md) | REQ-105 | `20b4ddc9` | `8f1ee525` |
| [#62](https://github.com/NowOne/now-gen/issues/62#issuecomment-8299291174) | [공통 코드 배포 시 허용된 운영 변경 보존하기](github-nowone-now-gen-62.md) | REQ-108 | `684efce1` | `de69fe83` |
| [#63](https://github.com/NowOne/now-gen/issues/63#issuecomment-8299385374) | [같은 삭제 작업의 트리만 원위치나 대체 위치에 복원하기](github-nowone-now-gen-63.md) | REQ-113 | `5d364eaf` | `9e54fcb4` |
| [#64](https://github.com/NowOne/now-gen/issues/64#issuecomment-8299565410) | [보존·승인 정책을 확인한 뒤 영구 삭제하기](github-nowone-now-gen-64.md) | REQ-029 | `b4bae0c8` | `f37505a9` |
| [#65](https://github.com/NowOne/now-gen/issues/65#issuecomment-8299623185) | [회사별 파일 중복 저장 방지 선택하기](github-nowone-now-gen-65.md) | REQ-055 | `11487808` | `9ae7e5b9` |
| [#66](https://github.com/NowOne/now-gen/issues/66#issuecomment-8299683214) | [내부 파일 공유와 외부 공유 허용 범위 관리하기](github-nowone-now-gen-66.md) | REQ-058 | `87cfd42f` | `59f116d6` |
| [#67](https://github.com/NowOne/now-gen/issues/67#issuecomment-8299765276) | [선택형 문서 변환과 원본 권한을 따르는 미리보기 제공하기](github-nowone-now-gen-67.md) | REQ-060 | `33395a9a` | `c9343aee` |
| [#68](https://github.com/NowOne/now-gen/issues/68#issuecomment-8299856017) | [정적 모델에 허용된 사용자 필드 추가하기](github-nowone-now-gen-68.md) | REQ-034 | `2c9b1102` | `41f0ba1f` |
| [#69](https://github.com/NowOne/now-gen/issues/69#issuecomment-8299936133) | [필드 변경의 영향 분석과 버전별 승인 적용하기](github-nowone-now-gen-69.md) | REQ-035 | `85df531d` | `3d4fcabd` |
| [#70](https://github.com/NowOne/now-gen/issues/70#issuecomment-8299981399) | [폼과 편집기에서 실행 취소·다시 실행 지원하기](github-nowone-now-gen-70.md) | REQ-168 | `65043836` | `34c37f01` |
| [#71](https://github.com/NowOne/now-gen/issues/71#issuecomment-8300034657) | [A2UI 단계형 폼에서 분기·검증·중단 후 재개하기](github-nowone-now-gen-71.md) | REQ-140 | `25596e0d` | `390cb509` |
| [#72](https://github.com/NowOne/now-gen/issues/72#issuecomment-8300101607) | [입력기·모달·화면 순서에 맞춰 단축키 처리하기](github-nowone-now-gen-72.md) | REQ-169 | `62f4790b` | `523493aa` |
| [#73](https://github.com/NowOne/now-gen/issues/73#issuecomment-8300212176) | [명령 팔레트에서 허용된 메뉴와 화면 동작 실행하기](github-nowone-now-gen-73.md) | REQ-170 | `6295ad84` | `01a2f11e` |
| [#74](https://github.com/NowOne/now-gen/issues/74#issuecomment-8300333427) | [사용자·회사·Client별 즐겨찾기와 최근 방문 관리하기](github-nowone-now-gen-74.md) | REQ-171 | `93ed9e77` | `a926ba82` |
