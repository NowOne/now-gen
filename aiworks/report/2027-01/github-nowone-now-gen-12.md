# CMS 운영자와 직원 사용성 시험 중간 보고

[GitHub #12](https://github.com/NowOne/now-gen/issues/12) · [REQ-040.13 및 REQ-040.17~19](../../../docs/requirements/cms-v110.md) · AC-07·10 · 2027-01-01

**실제 참여자 관찰 전으로 완료 판정은 보류한다.** `8760b23` 기반 `local/task12`에서 시험 코드와 관찰 자료를 추가했다. 기존 `/adm/cms-content` 글 편집기의 미리보기 초점 복귀를 수정했다. 화면 선언과 API는 유지했다. [#11](github-nowone-now-gen-11.md)과 같은 후보의 SHA-256이 `2b8b5333699d1539857066b49d75fa679b23b31e76d84971cfb55ed1aaaa96ac`인지 대조하고 역할별 새 DB에서 실행했다.

## 실제 관찰

[진행표](cms12/observer.md) · [직원 과업지](cms12/tasks/staff.md) · [운영자 과업지와 자료](cms12/tasks/operator.md) · [익명 배정표](cms12/round1.csv) · [기기·접근성 확인표](cms12/checks.csv)

| 역할 | 기본 배정 | 관찰 | 목표 |
|---|---|---|---|
| 일반 직원 | 3명 × 5개 | 0건 | 무도움 90% 이상, 목록에서 글쓰기 1회, 오게시·무단 접근·입력 유실 0건 |
| 초보 비개발자 운영자 | 3명 × 6개 | 0건 | 무도움 90% 이상, 의도치 않은 공개·입력 유실 0건 |

공지 60초, 사진 뉴스 180초, 페이지 수정과 검토 요청 60초, 메뉴 연결 120초, 예약 30초 이내가 목표다. 게시 중단은 확인 포함 2회 이내다. 실제 관찰이 없어 성공률·중앙값·최장 시간·사고 건수 모두 미정이다. 실기기, 실제 한글 입력기와 화면 읽기 프로그램, 권한 변경 전 관리자의 예측과 직원의 예상 독자 설명도 확인이 필요하다. 미달 과업은 원인과 조치를 기록하고 별도 회차로 재시험한다.

## Chrome 159.0.8154.113 자동 시험

[후보 운영자 결과](cms12/baseline/admin-results.json) · [후보 직원 결과](cms12/baseline/staff.json) · [수정 후 운영자 결과](cms12/working-admin.json) · [수정 후 직원 결과](cms12/working-staff.json)

- 운영자는 1440px와 320px에서 키보드로 검색, 빈 결과에서 복귀, 입력 오류 확인, 긴 제목 편집, 미리보기, 저장 실패 후 재시도, 게시와 비로그인 조회를 확인했다. 조합 이벤트는 모의 입력이며 이름·상태·오류는 브라우저 접근성 트리와 DOM으로 확인했다.
- 직원은 320px와 1366px에서 자유게시판과 개발팀 게시판의 독자 표시, 한 번에 글쓰기, 댓글 전송 실패 후 재시도, 답글 대상, 등록 후 초점, 삭제 취소, 수정·삭제 및 개발팀만 읽기 전용으로 바꾸는 흐름을 확인했다. 댓글과 답글 등록 후 해당 항목에 초점이 갔다. 새 글 등록 직후 제목은 보였으며 초점은 두 게시판 모두 문서 본문(BODY)에 있었다. 실제 낭독 시작 위치는 관찰 대상이다.
- 첫 직원 시험의 가림 검사는 빈 댓글 입력란 중앙을 기준으로 실패했다. 첫 줄 커서 위치와 버튼 중앙을 각각 검사하도록 바꿔 강제 스크롤 없이 재시험했다.

### 미리보기 종료 후 초점 복귀

#11 후보에서 운영자 검사 66개 중 65개가 통과했다. 1440px에서 키보드로 미리보기를 닫으면 2초를 기다려도 편집기 안으로 초점이 돌아오지 않았다. 준비 중 버튼이 비활성화될 때 직전 대상이 입력란이 아니면 복귀할 요소를 기억하지 못했다. 기존 입력란 복귀 동작을 유지하고 그 외에는 미리보기 버튼을 기억하도록 변경했다. 수정한 작업 트리의 내장 서버에서는 두 폭 모두 버튼으로 복귀했고 66개가 통과했다. 직원 시험도 양쪽 모두 통과했다. #11 설치 파일에는 수정이 포함되지 않았다.

### 후보 화면 근거

| 확인 항목 | PC | 320px 모의 |
|---|---|---|
| 목록 | [1440](cms12/baseline/admin-1440-list.png) | [320](cms12/baseline/admin-320-list.png) |
| 검색 결과 없음 | [1440](cms12/baseline/admin-1440-empty.png) | [320](cms12/baseline/admin-320-empty.png) |
| 오류 안내 | [1440](cms12/baseline/admin-1440-validation.png) | [320](cms12/baseline/admin-320-validation.png) |
| 입력 | [1440](cms12/baseline/admin-1440-edit.png) | [320](cms12/baseline/admin-320-edit.png) |
| 미리보기 | [1440](cms12/baseline/admin-1440-preview.png) | [320](cms12/baseline/admin-320-preview.png) |
| 저장 중 | [1440](cms12/baseline/admin-1440-pending.png) | [320](cms12/baseline/admin-320-pending.png) |
| 저장 실패 | [1440](cms12/baseline/admin-1440-failure.png) | [320](cms12/baseline/admin-320-failure.png) |
| 게시 완료 | [1440](cms12/baseline/admin-1440-published.png) | [320](cms12/baseline/admin-320-published.png) |
| 긴 제목 | [1440](cms12/baseline/admin-1440-long-title.png) | [320](cms12/baseline/admin-320-long-title.png) |

[부서 글](cms12/baseline/team-draft.png) · [재시도](cms12/baseline/team-retry.png) · [답글 대상](cms12/baseline/team-target.png) · [읽기 전용](cms12/baseline/team-readonly.png)

### 회귀 검사

CMS 종단 간 시험 1건, UI 단위 시험 75건, CMS 화면·직원 UI 검사 9건, 집계 시험 6건이 통과했다. UI 빌드도 통과했다. 집계 시험에 사용한 가상 입력은 실제 관찰 자료에 포함하지 않았다.

### 재현

Chrome과 UI 의존성이 설치된 저장소 루트에서 `CHROME_PATH`와 `NODE_PATH`를 각각 Chrome 실행 파일과 `ui/runtime/node_modules` 절대 경로로 지정한다. `NOW_CMS_JAR`에 #11 JAR 경로를 지정하고 `NOW_CMS_USABILITY=both`로 아래 시험을 실행하면 원래 후보를 확인한다. 기존 초점 문제가 재현되면 실패로 보고한다. `NOW_CMS_USABILITY=working`은 수정한 작업 트리를 검사한다. 결과는 각각 `build/accept12`, `build/accept12-working`에 남는다.

```powershell
.\gradlew.bat :now-admin-mvc-server:test --rerun --tests "*CmsInstallAcceptanceTest.usability*"
```
