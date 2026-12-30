# CMS 도메인 기반·공통 계약 정비 최종 결과보고서

## 1. 작업 식별

- GitHub 이슈: [#73](https://github.com/NowOne/now-msa/issues/73) `[CMS] 도메인 기반·공통 계약 정비`
- 브랜치: `local/task73`
- 마일스톤: `m100`
- 수행계획서: `aiworks/plans/2026_10/task_m100_73.md`
- 구현계획서: `aiworks/plans/2026_10/task_m100_73_impl.md`
- 단계별 완료보고서: `aiworks/working/2026_10/task_m100_73_stage1.md`

## 2. 목표와 결과

`now-cms`의 DBML 기반 기본 소스를 후속 기능 개발에 사용할 수 있는 공통 도메인 계약으로 정비하는 것이 목표였다.

`now-cms/GLOSSARY.md`를 신규 작성하고 `GLOSSARY-MAP.md`의 문서 상태를 갱신하여 다음 내용을 확정했다.

- CMS 도메인의 책임과 책임이 아닌 영역
- 13개 소유 데이터와 Aggregate 관계
- canonical 용어와 금지할 동의어
- 행 lifecycle과 도메인 상태의 분리
- 콘텐츠, 발행 이벤트, 웹훅 이벤트, 리뷰 상태 전이
- `comp_oid` 기반 멀티테넌트 경계
- 14개 모듈별 책임과 의존 방향
- InterService, GraphQL, persistence REST, WebMVC 공개 원칙
- 외부 도메인 참조 경계
- 행위별 최소 권한과 민감정보 보호 원칙
- 기능별 최소 검증과 책임 분담
- 기존 계약 공백과 미결정 설계 질문

## 3. 이슈 완료 조건 충족 여부

| 완료 조건 | 결과 | 근거 |
| --- | --- | --- |
| `now-cms/GLOSSARY.md`에 책임, 용어, 소유 데이터, 계층, 외부 의존성, API, 보안, 검증 방법 기록 | 완료 | `now-cms/GLOSSARY.md` 2~13장 |
| 상태 전이표와 tenant boundary가 코드/스키마와 모순되지 않음 | 완료 | DBML 13개 테이블·상태값·`comp_oid` 대조 |
| 후속 이슈가 공통 계약을 참조할 수 있음 | 완료 | 모듈/공개 계약/검증 책임 및 미결정 항목 명시 |

## 4. 변경 파일

| 파일 | 변경 |
| --- | --- |
| `now-cms/GLOSSARY.md` | CMS 도메인 컨텍스트 신규 작성 |
| `GLOSSARY-MAP.md` | CMS CONTEXT 문서 상태를 작성 완료로 갱신 |
| `aiworks/plans/2026_10/task_m100_73.md` | 수행계획서 신규 작성 |
| `aiworks/plans/2026_10/task_m100_73_impl.md` | 구현계획서 신규 작성 |
| `aiworks/working/2026_10/task_m100_73_stage1.md` | 단계별 완료보고서 신규 작성 |
| `aiworks/report/2026_10/task_m100_73_report.md` | 최종 결과보고서 신규 작성 |
| `aiworks/todos/2026_10/todo_20261026.md` | #73 상태 완료로 갱신 |

## 5. 검증 결과

- DBML CMS 테이블 13개를 `now-cms/GLOSSARY.md` 소유 데이터 표와 대조: 누락 0
- DBML의 `comp_oid NOT NULL`을 가진 CMS 테이블 수와 문서 규칙 대조: 13/13 일치
- `item_status`, `cnt_status`, `pub_status`, webhook event `status`, review type 상태값 대조: 일치
- 기존 DTO, JPA Entity, Repository, GraphQL controller, persistence REST 소스와 모듈 책임 대조: 완료
- `git diff --check`: 통과
- Java/DBML/GraphQL/Gradle 소스 변경: 없음
- Java 소스 변경이 없는 문서 작업이므로 Gradle compile/test: 수행하지 않음

## 6. 확인된 후속 계약 공백

1. `now-cms-inter`와 `now-cms-inter-default`에 구체적인 InterService source가 없다.
2. CMS 리소스의 now-am 권한 resource/action 이름이 정의되지 않았다.
3. CMS 실행 서버의 GraphQL 구현 모듈 dependency가 주석 처리되어 있다.
4. CMS WebMVC 화면 resource가 없다.
5. CMS JPA schema와 H2 schema/초기 데이터의 DBML 대응 검증이 필요하다.
6. tenant context의 `comp_oid` 확정·강제 위치가 통합 서버 정책으로 확정되어야 한다.
7. webhook secret 암호화와 payload/response 로그 마스킹·크기 제한 정책이 필요하다.
8. Taxon/Board slug의 tenant별 유일성 계약을 DBML 인덱스와 함께 재검토해야 한다.

이 항목은 `now-cms/GLOSSARY.md`의 현재 확인된 계약 공백 및 미결정 설계 질문으로 보존했다.

## 7. 다음 개발 순서 권고

1. 이슈 #74: 콘텐츠 메타·리비전·draft/live 포인터
2. 이슈 #75: 콘텐츠 워크플로우·리뷰 이력
3. 이슈 #77: 예약 발행·발행 이벤트 워커
4. 이슈 #76: 다국어 라우팅
5. 이슈 #78: 게시판 트리·콘텐츠 매핑
6. 이슈 #79: 분류 체계·콘텐츠 분류 매핑
7. 이슈 #80: 콘텐츠 미디어 참조
8. 이슈 #81: 미리보기 토큰
9. 이슈 #82: 웹훅 endpoint·전달 워커
10. 이슈 #83: GraphQL·WebUI
11. 이슈 #84: 통합 실행 서버·운영 설정

각 이슈는 `AGENTS.md`에 따라 별도 브랜치, 수행계획서, 구현계획서, 단계별 승인과 보고서를 거쳐 진행한다.

## 8. 최종 상태

- 이슈 #73의 기능·문서 요구사항: 완료
- 소스 변경: 없음
- 최종 보고서: 작성 완료
- 오늘 할 일: 완료로 갱신
- Git commit: 작업지시자 승인 후 수행
- GitHub Issue 종료: 작업지시자 승인 후 수행
