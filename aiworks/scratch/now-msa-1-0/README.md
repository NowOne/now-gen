# now-msa 1.0 이슈 등록 기록

**2026-12-16 · [V1.1.0](https://github.com/NowOne/now-msa/milestone/5) · 1~8차 48건 등록**　[PRD](../../../docs/prd/now-msa/PRD.md#start) · [기존 이슈 대조표](../../../docs/prd/now-msa/ISSUE-MAP.md) · [현재 검증 결과](../../../docs/prd/now-msa/STATUS.md#board)

첫 작업은 **개인 설정 없이 클라이언트 시험 9건을 실행하는 것**이다. 한 가지 환경 의존성으로 여러 시험이 실제 요청을 확인하기 전에 멈췄다. 이 원인을 먼저 없애야 뒤에 남는 계약 오류를 구별할 수 있다.

개발 순서와 실제 선행 번호는 [이슈 대조표](../../../docs/prd/now-msa/ISSUE-MAP.md#v110)에서 확인한다. 첫 작업은 [#270](https://github.com/NowOne/now-msa/issues/270), 종합 검증은 [#317](https://github.com/NowOne/now-msa/issues/317)이다. 아래 6건은 등록 전 초안이며 개발 범위는 GitHub 본문을 따른다.

## 먼저 준비한 6건

표의 위에서 아래로 진행하는 것을 권장한다. 실제 선행 조건은 별도로 표시했다. 모든 건은 중요도 상이며 아직 착수하지 않았다.

| 공식 이슈 | 이슈 초안 | 이 작업에서 확인할 결과 | 의존 관계 |
| --- | --- | --- | --- |
| [#270](https://github.com/NowOne/now-msa/issues/270) | [클라이언트 시험의 개인 설정 의존 제거](issues/01-client-tests.md) | 개인 파일이 없는 환경에서 4건과 5건이 각각 요청·응답을 검증한다. | 독립 |
| [#271](https://github.com/NowOne/now-msa/issues/271) | [관리자 시험 설정 격리](issues/02-admin-test-context.md) | 서버 기본 컨텍스트와 이벤트 리스너 시험이 함께 통과한다. | 독립. 이후 로그인·권한 회귀 검증에 사용한다. |
| [#272](https://github.com/NowOne/now-msa/issues/272) | [생성기 임시 경로 호환성](issues/03-generator-temp-path.md) | macOS와 CI에서 별도 경로 보정 없이 미리보기와 기존 파일 보호를 검증한다. | 독립. 최초 생성 실증에 사용한다. |
| [#273](https://github.com/NowOne/now-msa/issues/273) | [HR 없는 최소 서버 로그인](issues/04-minimal-login.md) | 기본 계정으로 보호된 조회에 성공한다. 설치된 HR 조회에 실패하면 접근을 거부한다. | 02를 포함한 기본 검사 결과를 확인하고 시작한다. |
| [#274](https://github.com/NowOne/now-msa/issues/274) | [별도 소비 프로젝트의 버전 기반 빌드](issues/05-independent-build.md) | 플랫폼 소스가 없는 환경에서 지정 버전으로 빌드한 뒤 같은 계정으로 로그인한다. | 04 결과를 재사용한다. 저장소의 버전 확인은 앞당길 수 있다. |
| [#275](https://github.com/NowOne/now-msa/issues/275) | [두 회사의 데이터 격리](issues/06-company-isolation.md) | 같은 업무 키로 A → B → A 순서로 조회해도 다른 회사 정보가 보이지 않는다. | 기존 서버에서 먼저 재현할 수 있다. 04 이후 재검증하며 05가 막혀도 진행할 수 있다. |

### 1차 세 건을 마친 뒤 확인할 것

같은 커밋에서 기본 시험 전체를 다시 실행해 [이전 실행 결과](../../../docs/prd/now-msa/GAP-ANALYSIS.md#evidence)와 비교한다. 이전 실패 10건은 경로 보정 후의 9건과 1건이다. 보정 전 생성기 실패 2건을 더해 12건으로 집계하지 않는다. 서버 브라우저 시험 1건은 별도 환경에서 확인하고 미실행을 통과로 집계하지 않는다.

## 등록 검증

기존 이슈 269건은 유지했다. 새 이슈의 제목·본문·선행 번호·라벨·마일스톤을 GitHub에서 다시 읽어 대조했다. 등록 요청 범위는 8차까지이며 구현과 완료 판정은 남아 있다. 제품 소스와 구조 변경이 없어 Graphify 갱신을 생략했다.
