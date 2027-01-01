# 홈페이지 A의 PostgreSQL 설치·이관 및 이전 버전 복귀

[GitHub #24](https://github.com/NowOne/now-gen/issues/24) · [REQ-180 AC-12](../../../docs/requirements/release.md) · 2027-01-01

## 대상과 중단 기준

사용자가 지정한 로컬 PostgreSQL 17.12의 신규 `now_deploy_24`에 한정했다. 전용 계정으로 접속하고 Java 25와 Spring Boot 실행 JAR을 127.0.0.1의 18224 포트에서 교체했다. 운영 서비스·다른 DB는 변경하지 않았다. 이 결과는 실제 서버와 브라우저로 확인한 시험 배포 범위에 한한다. 전체 출시 판정과 운영 전환은 별도다.

기존 사용자가 없는 독립 시험이므로 운영 중단 한도는 설정하지 않았다. 앱 종료 후 다른 연결이 남거나 원본 체크섬·DB·첨부가 일치하지 않으면 다음 단계로 전환하지 않는다. 각 전환에서 기존 스키마는 별도 이름으로 보존하고 새 public 스키마 복원과 이름 변경을 한 트랜잭션에서 진행한다. 후보 확인 후에는 성공 여부와 별개로 이전 버전으로 복귀한다.

| 역할 | 버전 | 실행 JAR SHA-256 |
|---|---|---|
| 이전 및 복구 | 1.0.0-verify.21 | `db82e60c9a243cc2760dd7bbe17bdae359fb5638cd8f96e86816fc428e55b9e5` |
| 후보 | 1.0.0-verify.23 | `31c784a81b32b82b4073f0e19a1e53114eeab9c7c2f4ca0ecffcd4df4df678b3` |

이전 버전은 #21 통합과 동일한 소스 트리 `5570012`에서 별도 조립했다. 후보는 [#23의 A 실행 파일](github-nowone-now-gen-23.md) 그대로다. #11의 기존 JAR은 PostgreSQL 캐시 검증에서 oid를 기대했으나 실제 쓰기는 bytea를 사용해 로그인 화면부터 실패했다. [#22 수정](github-nowone-now-gen-22.md)이 포함된 직전 버전을 복귀 기준으로 택했다.

## 결과

**지정 시험 환경에서 통과했다.** 두 버전의 DDL은 같아서 데이터 이관은 전체 논리 덤프와 새 스키마 복원 방식으로 진행했다. 아래 시간은 프로세스 종료부터 해당 단계의 Chrome 확인 완료까지다. 단순 포트 개방 시간과 구분했다.

| 단계 | 앱 중지부터 포트 개방 | 브라우저 확인까지 | 관리자 / 일반 직원 | 공개 공지·페이지 / 중단 뉴스 |
|---|---:|---:|---|---|
| [이전 버전](cms24/deploy24-previous.json) | 기준 | 기준 | 200 / 403 | 200·200 / 404 |
| [후보](cms24/deploy24-candidate.json) | 19.09초 | 26.02초 | 200 / 403 | 200·200 / 404 |
| [복귀](cms24/deploy24-restored.json) | 20.23초 | 26.66초 | 200 / 403 | 200·200 / 404 |

- 백업 1.11초, 후보 데이터 이관·대조 1.14초, 이전 데이터 복원·대조 1.08초. 전환 전후 각 단계에서 PostgreSQL 58개 테이블 466행을 앱 기동 전에 행 수와 정렬한 행 해시로 대조했다. 업로드 트리 17개 파일의 경로·SHA-256도 일치했다.
- Chrome 159.0.8154.113 새 세션으로 로그인하고 두 공개 URL의 제목·본문·공유 제목과 각 이미지 2개 및 PDF를 대조했다. 직원 로그인 후 관리자 API의 403 요청 ID를 Tomcat 접근 로그에서 확인했다. 일반 HTML 요청은 302로 이동하므로 JSON을 요청하는 실제 API 방식으로 대조했다. 각 단계의 요청 ID와 파일 해시는 표의 JSON에 있다.
- 검증 후 세 스키마 모두 콘텐츠 5건, 리비전 9건, 파일 항목 10건, 첨부 그룹 11건이었다. 소유자 없는 항목은 0건이고 없는 파일로 변경하는 음성 시험도 거부됐다. 앱은 종료했다. 전용 DB의 public에는 이전 버전 복구본이 남아 있으며 전환 전 스키마와 초기 실패 분석용 스키마도 같은 시험 DB에 보관했다.
- DB 덤프 SHA-256 `10818992c2b5bf7e352f18047581706c17bdbe80fe731593e4c11664a701ba9e`
- 외부 설정 SHA-256 `a71f5fd9ee34d66f18ace14d72cb671202e88e0660d6de3a36d7ed9d0af334df`

## 재현 조건과 제약

1. 전용 DB의 **첫 설치에만** [기본 DDL](../../../database/postgres/schema.sql)과 [시험용 보정](../../../tools/verification/test/deploy24.sql)을 순서대로 적용한다. DB 계정은 now_test24, 컨테이너는 now-gen-pg-db-1이다. 업무 첨부에서 일반 파일만 허용한 외래 키 오류는 소유자별 외래 키와 단일 소유자 검사로 처리했다. CMS 글 하나의 여러 첨부 그룹에 대한 중복 키 오류는 다른 업무의 유일성을 유지하면서 CMS에 다건을 허용했다. 리비전 선저장 오류는 커밋 시점에 부모를 검사하도록 조정했다.
2. `NOW_CMS_DEPLOY_FIXTURE=true`로 관리자 모듈의 `CmsDeploymentFixtureTest.export`를 실행한다. H2는 합성 계정 등 초기 표본 371건을 추출할 때만 사용한다. PostgreSQL에 `psql -X -1 -v ON_ERROR_STOP=1`로 seed.sql을 적용한다. 계정 파일과 원본 백업은 Git에 넣지 않는다.
3. [deploy24.py](../../../tools/verification/test/deploy24.py)의 config 단계로 외부 설정을 만든다. 권한·메뉴 SQL의 H2 전용 DATEDIFF와 LOCATE가 로그인 및 관리자 진입에서 실패해 동일 조건의 PostgreSQL 식으로 바꾼다. 세 단계 모두 `local-db,http-upload`, SQL 초기화 never, Hibernate validate, `spring.config.additional-location`에 postgres.yaml 경로를 사용했다. 작업 경로는 build/accept24 아래 previous, candidate, restored이고 각 경로에 cms.jar와 uploads를 둔다.
4. 이전 버전에서 NOW_CMS_ASSEMBLY=true로 accept-editor.cjs를 실행한다. [deploy24.cjs](../../../tools/verification/test/deploy24.cjs)에 같은 A2UI_ORIGIN과 ACCEPT_EVIDENCE, 각 DEPLOY_PHASE와 DEPLOY_TRACE를 지정한다. Tomcat 접근 로그는 버퍼링을 끄고 `%{X-Request-ID}i %m %U %s` 패턴을 사용한다. 앱 종료 후 Python 단계 backup, candidate를 실행하고 후보를 기동해 같은 브라우저 검사를 반복한다. 후보 종료 후 restored 단계로 복원하고 백업 JAR을 복사해 동일 검사를 반복한다.

**기본 DDL과 공통 제품 원본에는 시험 전용 보정을 반영하지 않았다.** 현재 PostgreSQL에서는 위 외부 설정과 보정 스키마가 필요하다. 운영 적용 전에는 첨부 소유 모델과 CMS 다중 첨부 제약을 공통 설계에 반영할지 검토해야 한다. 다른 DB나 실운영 데이터에 이 시험 스크립트를 적용하지 않는다.
