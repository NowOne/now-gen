# CMS 도메인 기반·공통 계약 정비 단계 1 완료보고서

## 1. 작업 식별

- GitHub 이슈: [#73](https://github.com/NowOne/now-msa/issues/73) `[CMS] 도메인 기반·공통 계약 정비`
- 브랜치: `local/task73`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_73.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_73_impl.md`
- 단계: 1~5 완료

## 2. 수행 내용

### 단계 1: 도메인 모델과 용어 정의

- `cms.dbml`의 13개 테이블을 CMS 소유 데이터로 1:1 매핑했다.
- Content, Revision, Draft/Live Revision, Publish Event, Route, Preview Token, Media Reference, Taxon, Webhook, Review, Board의 canonical 용어를 정의했다.
- `Board`와 `Taxon`을 분리했다.
  - Board: 콘텐츠가 게시되는 운영 공간
  - Taxon: 콘텐츠의 분류·탐색 축
- 금지할 동의어와 aggregate/종속 관계를 문서화했다.

### 단계 2: 상태·테넌트·공개 계약 정의

- `item_status`의 `ENABLED`, `DISABLED`, `TRASHED`, `DELETED`와 도메인 상태를 분리했다.
- `cnt_status`의 `DRAFT`, `REVIEW`, `PUBLISHED`, `ARCHIVED` 전이를 정의했다.
- `pub_status`의 `SCHEDULED`, `RUNNING`, `PUBLISHED`, `UNPUBLISHED`, `CANCELED`, `FAILED` 전이를 정의했다.
- webhook event `status`의 `PENDING`, `DELIVERING`, `SUCCESS`, `FAILED` 전이를 정의했다.
- Review `review_type`을 `SUBMIT`, `APPROVE`, `REJECT`로 정의했다.
- 모든 CMS row의 `comp_oid` tenant anchor 규칙과 허용·금지 동작을 정의했다.
- InterService, GraphQL, persistence REST, WebMVC의 공개 원칙을 정의했다.

### 단계 3: 모듈·보안·검증 책임 정의

- `now-cms`의 14개 모듈별 책임과 금지 사항을 정의했다.
- `now-corp`, `now-login`, `now-am`, `now-flm`과의 참조 경계를 확인했다.
- 행위별 최소 권한, tenant/resource/action 검증, webhook secret과 preview token 보호 원칙을 정의했다.
- 기능별 최소 검증과 모듈별 검증 책임을 정의했다.

### 단계 4: 문서 작성 및 일관성 검토

- `now-cms/GLOSSARY.md`를 신규 작성했다.
- `GLOSSARY-MAP.md`의 CMS 문서 상태를 작성 완료로 갱신했다.
- `cms.dbml`의 모든 테이블이 `now-cms/GLOSSARY.md` 소유 데이터 표에 존재하는 것을 확인했다.
- 13개 테이블 모두 `comp_oid VARCHAR(50) NOT NULL` 보유를 확인했다.
- Java DTO/Entity, Repository, GraphQL controller, persistence REST 소스와 문서 계약을 대조했다.
- 문서에서 발견한 기존 계약 공백 8건을 기록했다.

### 단계 5: 완료보고서 및 승인 요청

- 본 보고서를 작성했다.
- 작업지시자의 다음 단계 진행 승인을 요청한다.

## 3. 변경 파일

| 파일 | 변경 |
| --- | --- |
| `now-cms/GLOSSARY.md` | CMS 도메인 컨텍스트 신규 작성 |
| `GLOSSARY-MAP.md` | CMS CONTEXT 문서 상태 갱신 |
| `aiworks/plans/2026_10/task_m100_73.md` | 수행계획서 신규 작성 |
| `aiworks/plans/2026_10/task_m100_73_impl.md` | 구현계획서 신규 작성 |
| `aiworks/working/2026_10/task_m100_73_stage1.md` | 단계별 완료보고서 신규 작성 |

기존 `aiworks/todos/2026_10/todo_20261026.md`는 작업 시작 전부터 추적되지 않은 파일이므로 내용을 변경하거나 삭제하지 않았다.

## 4. 검증 결과

### 4.1 DBML 대조

- DBML 테이블 수: 13
- CONTEXT 소유 데이터 표에 누락된 테이블: 0
- `comp_oid NOT NULL`이 없는 CMS 테이블: 0
- DBML의 상태값과 문서의 상태값: 일치

### 4.2 Git 정적 검사

- `git diff --check`: 통과
- whitespace 오류: 없음
- Java/DBML/GraphQL/Gradle 소스 변경: 없음

### 4.3 빌드·테스트

이번 단계는 도메인 문서와 계획 문서만 작성하므로 Java 소스 변경이 없다. 따라서 Gradle compile/test는 수행하지 않았다.

## 5. 확인된 기존 계약 공백

1. `now-cms-inter`와 `now-cms-inter-default`에 구체적인 InterService source가 없다.
2. CMS 리소스의 now-am 권한 resource/action 이름이 정의되지 않았다.
3. CMS 실행 서버의 GraphQL 구현 모듈 dependency가 주석 처리되어 있다.
4. CMS WebMVC 화면 resource가 없다.
5. CMS JPA schema와 H2 schema/초기 데이터의 DBML 대응 검증이 필요하다.
6. tenant context가 `comp_oid`를 확정·강제하는 위치가 통합 서버 정책으로 확정되어야 한다.
7. webhook secret 암호화와 payload/response 로그 마스킹·크기 제한 정책이 필요하다.
8. Taxon/Board slug의 tenant별 유일성 계약은 DBML 인덱스와 함께 재검토해야 한다.

## 6. 남은 작업

- 작업지시자 승인 후 최종 결과보고서 작성
- 최종 결과보고서와 오늘 할 일 상태 갱신
- 승인 후 Git commit 수행

## 7. 승인 요청

위 단계 1~5의 결과와 검증 내용을 확인해 주세요. 승인하면 이슈 #73의 최종 결과보고서를 작성하고 오늘 할 일을 갱신하겠습니다. Git commit은 최종 보고서 준비 후 별도 승인 절차를 거쳐 수행합니다.
