# #273 HR 포함 최소 서버 구현 결과

[이슈 #273](https://github.com/NowOne/now-msa/issues/273)의 HR 필수 구성, 기본 계정 로그인, 보호된 조회를 구현하고 검증했다. 작업지시자가 최종 검증 PASS 결과와 로컬 통합을 승인했고, `local/devel` 통합 검증도 통과했다.

## 구현

- 관리자 앱을 재사용하는 `minimalBootJar`를 추가했다. HR, 계정·권한, 공통 구성은 최소 JAR에 담고 CMS 의존성·스키마와 선택 업무 메뉴·설정은 전체 관리자 배포에 둔다.
- 기존 [인증·HR 구성](../../../docs/adr/now-msa/0004-now-msa-account-lifecycle.md)을 사용한다. HR 사용자 조회에 실패한 연결 계정에서는 인증을 거부한다.
- [실행 방법](../../../now-mvc-server/README.md#hr-포함-최소-서버-실행)과 [실행 JAR 검증](../../../scripts/check-hr-minimal-server.py)을 추가했다. 배포 명령은 WebUI 번들을 포함한다.

## 검증 결과

| 검사 | 결과 |
| --- | --- |
| 변경 전 조립 | 기존 관리자 JAR을 최소 JAR 검사에 넣자 CMS 의존성 검사가 실패했다. |
| 배포 자산 회귀 | 이전 빌드의 관리자 기본 번들이 HTTP 404였다. 정식 빌드 후 두 JAR가 로그인 스크립트 2개와 관리자 번들 4개를 HTTP 200으로 제공했다. |
| 기본 계정과 보호된 조회 | 루프백과 메모리 H2에서 최소·전체 JAR를 각각 시작했다. 기존 HR 연결 관리자 계정에 검증 전용 임시 비밀번호를 설정했다. 로그인 후 `hrUser.listWithPage.totalCount`가 양수였고 GraphQL 오류는 없었다. |
| 거부 경계 | 비로그인, 인증된 계정의 조회 권한 없음, 비밀번호 오류, 계정 잠금·비활성, 연결 HR 사용자 부재에서 보호된 데이터가 반환되지 않았다. |
| 전체 관리자 회귀 | 기준과 후보 시험 201건 상태가 일치했다. 200건 통과, 실패 0건, 기존 브라우저 시험 1건 건너뜀. Spotless와 문서 검사가 통과했다. |
| 도메인 기준선·최종 | CMS·관리자 qualityFull의 기준선 277건과 후보 2회 각 277건이 전부 통과했다. 아키텍처 2건, 측정 20건, Python 품질 검사 85건이 통과했다. |
| 독립 검증 | 1회차에서 배포 명령의 자산 누락을 발견했다. 수정한 후보의 2회차는 PASS다. [검증 보고](../../working/2026_12/task_m5_273_verify.md) |

2026-12-16, `local/task273`의 코드·문서 후보 `6b548c353aae824f42353712bbef90087483b70e`를 검증했다. 분기점은 `88f897a842d13a21f00d0d944473403e2f014890`이고, 후보 트리는 `e670485afc366047a3bc59f61ebaee93e988ad17`다. 도메인 원본 증거와 대시보드는 로컬 `aiworks/quiality/2026-12-16/hyper-waterfall/23-34-24_now-cms_now-mvc-server`에 있다.

[AC-01](../../../docs/prd/now-msa/STATUS.md#ac-01)에서 이번에 증명한 기본 계정은 HR 연결 계정이다. 사람 없는 시스템 계정은 별도 기능 검증 항목이고, 사설 저장소 소비 프로젝트 기동은 [#274](https://github.com/NowOne/now-msa/issues/274)의 범위다.

<a id="local-devel-integration"></a>

## local/devel 통합 검증

작업지시자가 2026-12-16 KST 대화에서 #273 최종 결과와 `local/devel` 통합을 승인했다. 승인 대상 검증 후보는 `6b548c353aae824f42353712bbef90087483b70e`다. `local/devel`을 `88f897a842d13a21f00d0d944473403e2f014890`에서 `f96a8ea7879db478b65b7f894cf38d1941550776`으로 fast-forward했다. 승인된 검증 후보와 통합 커밋의 차이는 결과 기록 네 파일이다.

2026-12-17 KST, 통합 트리 `8b16db95c4e2825b382f4825f1f5ff50cd42aeb5`에서 다음 검사를 실행했다.

- WebUI 번들 생성을 포함해 최소·전체 관리자 JAR를 새로 조립했다. 두 JAR에서 기본 계정 로그인, 보호된 HR 조회, 접근 거부 6종과 화면 스크립트 제공을 실제 HTTP로 확인했다.
- 관리자 시험 200건 통과, 실패 0건, 기존 `A2uiBrowserTest` 1건 건너뜀. 승인 후보의 201건과 시험 식별자·상태가 일치했다. Spotless와 문서 검사도 통과했다.
- 전체 도메인 `qualityFull -Pdomain=all` 1,115건 통과. 이전 `local/devel` 통합 기준과 시험 식별자, 모듈, 판정이 모두 일치했다.

통합 검증은 PASS다. 로컬 원본은 `aiworks/.scratch/workflow/evidence/task273_local_devel/`에 기록했다.
