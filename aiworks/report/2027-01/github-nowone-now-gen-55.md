# GitHub #55 · 알림 읽음·확인·기한·상위 보고 구분하기

- [공식 이슈 #55](https://github.com/NowOne/now-gen/issues/55) · [REQ-068](../../../docs/requirements/product-04.md#req-068--확인) · [검증표](../../../docs/requirements/coverage.md#req-068)
- 완료일은 2027년 1월 2일이다. 검증 대상은 `4bb1da0`에서 분기한 `local/task55`의 변경 작업 트리다.

## 변경 결과

[Notice](../../../components/notice)는 JPA로 요청과 전달 이력, 수신 설정, 양식 버전을 저장한다. 기존 JDBC 저장소와 프로필은 제거했다. [DBML](../../../database/dbml/notice.dbml)의 업무 테이블 4개와 잠금 테이블 1개 모두 단일 기본키 `oid`를 쓴다. 기존 업무 키는 유일 제약으로 남겼다. 처음 등록하는 이벤트에도 서버 간 잠금이 필요해 스키마별 고정 행 64개를 사용한다.

관리자 알림함은 최근 알림과 확인 대기를 구분한다. 결재 배정 알림이 첫 적용 업무다. `Action.noticeAckDueAt`이 기한을 제공한 경우에만 상위 보고를 검사한다. 관리자 호스트가 같은 회사의 유효한 부서 책임자를 찾지 못하면 보고를 보류한다.

## 수락 조건과 결과

| 조건 | 확인한 결과 |
|---|---|
| 열람과 확인 분리 | Chrome에서 목록만 읽으면 읽음 시각이 없었다. 개별 열람과 확인 후 서로 다른 항목에 최초 시각을 보존했다. 확인 대기에서 사라졌고 재접속 후 확인 상태가 유지됐다. |
| 기한과 보고 | 기한과 같은 시각은 기한 내 확인으로 판정했다. 기한을 넘겼어도 확인된 건과 기한 없는 건은 보고하지 않았다. 수신함 접속 없이 작업자가 미확인 건을 보고했다. 두 작업자의 동시 보고와 사용자 확인 경합에서도 중복 등록이 없었다. |
| 권한과 업무 보존 | 타 회사·타 사용자·수신 자격 상실·미전달 건의 변경을 거절했다. 거절·롤백 후 원본과 설정을 보존했다. 담당자의 확인 후에도 결재는 대기 상태였고 별도 승인 시에만 한 번 반영했다. |
| 기존 계약과 이관 | H2에서 네 테이블의 기존 데이터와 발송 이력을 복사하고 JPA로 검증했다. 기존 알림은 확인과 보고 대상에서 제외했다. CMS 업무 롤백, 동시 중복 등록, 재시도, 파일 DB를 여는 세 JVM의 복구를 확인했다. |
| 선택 설치 | 독립 호스트에서 배달과 보고가 동작했다. 관리자에서 프로필을 끄거나 채팅 호스트에서 스타터를 빼면 알림 테이블이 생성되지 않았다. |

## 검증 범위

- OpenJDK 25, H2, 로컬 Chrome에서 검증했다. DBML 파서로 다섯 테이블의 단일 기본키를 확인했고 설치 SQL과 37개 열의 자료형·필수 여부 및 인덱스를 대조했다.
- 전체 Gradle 빌드, `checkComponents`, 관리자 `minimalBootJar`, Spotless를 통과했다. 일반 JUnit 결과는 3,428건 통과, 32건 조건부 미실행, 실패 0건이다. 이 중 Notice 스타터 21건과 관리자 Notice 3건은 모두 실행했다.
- 전 도메인 `qualityFull` 1,327건과 `qualityArchitecture` 16건을 통과했다. 일반 시험과 겹치는 결과는 합산하지 않았다.
- UI 단위 시험 82건, Node 계약 17건, CMS 화면 정합성 9건, A2UI 카탈로그, TypeScript와 Vite 빌드, 문서·Java 색인 검사가 통과했다.
- `project-test changed --offline`은 품질 표본 통과 뒤 앱 업데이트로 중단됐다. 남은 브라우저 검사는 `project-test e2e`로 각각 재실행했다. 인사 1건, CMS 1건, A2UI 2건 모두 통과했고 누락이 없었다. A2UI는 관리자 화면 58개와 H2 변경 시나리오 21건을 확인했다. 이 수치는 일반 빌드 통계와 별도로 집계했다.

재현할 때는 [브라우저 환경](../../../docs/review/checks.md)을 준비하고 `NOW_NOTICE_BROWSER=true`를 설정한다. 일반 빌드와 품질 표본은 별도로 실행한다.

```powershell
.\gradlew.bat --offline -Pdomain=all --continue build checkComponents :now-admin-mvc-server:minimalBootJar -x :now-cm-gen:test
.\gradlew.bat --offline -Pdomain=all qualityFull :now-quality:qualityArchitecture
python -B project-test e2e hr --offline
python -B project-test e2e cms --offline
python -B project-test e2e a2ui --offline
```

## 적용과 제약

[설치와 이관](../../../docs/requirements/product-04.md#기존-알림-이관)에 따라 기존 DB를 백업하고 스키마와 잠금 초기 행을 준비한 뒤 `notice-jpa`를 사용한다. 주기적 보고는 회사별 작업자 설정 또는 외부 스케줄러가 필요하다.

저장소의 명시적 실행 지침에 따라 소스 생성기를 호출하는 `:now-cm-gen:test`는 제외했다. 일반 빌드에서 건너뛴 시험은 별도 브라우저·배포 환경, 외부 서비스 등 실행 조건이 있는 항목이다. 운영 DB, H2 이외 DB의 이관 및 잠금, GraalVM Native Image는 검증하지 않았다. 이 보고서는 구현 검증 시점의 결과다. 로컬 통합 이력은 Git에서, 종료 상태는 공식 이슈에서 확인한다. 운영 환경에는 적용하지 않았다.

## 2027년 1월 2일 · 로컬 통합 검증

구현과 문서 커밋 `83a8259`를 `local/devel`에 `dc41964`로 통합했다. 통합본에서 컴포넌트 경계와 회귀 시험 93건을 확인했다. 실패와 건너뜀은 모두 0건이었다.

| 실행 대상 | 통과 |
|---|---:|
| Notice 독립 실행·저장·이관·프로세스 복구 | 21 |
| 결재 통합 | 58 |
| 웹 공통 수신자·권한 | 5 |
| Notice를 설치하지 않은 채팅 호스트 | 1 |
| CMS 첨부와 알림 | 5 |
| 관리자 알림함·Chrome 재접속·선택 설치 | 3 |

두 브랜치의 변경을 합친 뒤 Java 모듈 통계를 다시 생성했다. 문서 107개와 링크 8,468개, 요구사항 검증표 및 Java 색인 검사가 통과했다. 원격 푸시와 운영 배포는 하지 않았다.
