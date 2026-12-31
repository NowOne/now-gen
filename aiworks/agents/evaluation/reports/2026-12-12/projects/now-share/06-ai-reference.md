# now-share · 06 AI 기준 적합성

**AI 기준 코드는 개선 후 재평가. 구조 탐색과 그룹 이동·캐시 소비 표본은 조건부 적합하다. 도메인 전체를 복제 대상으로 권장하지 않는다.**

| 항목 | 내용 |
|---|---|
| 평가 회차 · 지시서 | [2026-12-12](../../README.md) · v3.1 · [06 단계](../../../../06-ai-reference.md) |
| 평가 시각 · 상태 | 2026-12-13 22:46 KST · COMPLETED |
| 평가 대상 | `:now-share:now-share-*` 11개. 상위 `:now-share`는 구조 집계에서만 취급 |
| 회차 기준 → 이번 검토 | `local/devel` @ `e26e1cea5` → `devel` @ `57d7d73f95dd87821e52a8641106a2cd871cb295` · 시작 시 clean |
| 범위 | [01 목록](../../01-project-discovery.md) · [02 구조](../../02-architecture-foundation.md) · [공통 06](../../shared/06-ai-reference.md) 연계. Gradle·소스·테스트 목록 전수 검색, 아래 경로 상세 표본 |
| 검증 수준 | 정적 검토. 두 커밋 사이 now-share 변경은 README에 한정. 조립 서버와 문서는 이번 커밋에서 다시 확인 |

## 프로젝트별 AI 적합성

J는 대표 코드의 발견 가능성·완결성, O는 작업 통제와 검출 가능성이다. [모듈 지도](../../../../../../../docs/modules/now-share.md#L19)에서 업무를 정하고 [용어집](../../../../../../../docs/specs/now-share/GLOSSARY.md#L38), [03의 계층별 표본](03-project-quality.md), 해당 계약 테스트만 먼저 읽으면 된다. O는 동일한 빌드·승인 정책을 공유하되 모듈별 검출 공백을 반영했다.

| 프로젝트 접미사 | J | O | 판정 | 권장 범위·제한과 근거 |
| --- | --- | --- | --- | --- |
| cmm | 3 | 2 | 조건부 적합 | DTO·Input 구조 참고. 이력 복사 시 신규 산출값 선별 필요 F-04-019 |
| inter | 2 | 2 | 개선 후 재평가 | 공개 경계 탐색만 권장. TTL 누락값 규약 필요 F-03-003 |
| inter-default | 2 | 2 | 개선 후 재평가 | 캐시 위임의 null 처리와 예외 정책 보완 F-03-003 |
| service | 3 | 2 | 조건부 적합 | 업무 계약 분리 참고. 복원 보장 범위는 유형별 확인 F-04-019 |
| service-default | 2 | 2 | 개선 후 재평가 | 그룹 구조 변경만 조건부 활용. 이력·무효화 경로 제외 F-04-019, F-03-004 |
| persistence | 3 | 2 | 조건부 적합 | 저장 인터페이스 분리 참고. 동시 처리 보장은 구현과 함께 확인 F-04-020 |
| persistence-jpa | 3 | 2 | 조건부 적합 | 일회 소비와 잠금 테스트를 함께 채택. 채번은 제외 F-05-015 |
| graphql-service | 2 | 2 | 조건부 적합 | Java 계약만 참조. 서버 SDL을 대조 F-02-003 |
| graphql-service-default | 3 | 2 | 조건부 적합 | 식별자 변환과 테스트를 함께 활용. 전체 리졸버 검증과 구분 F-02-008 |
| graphql-service-default-controller | 3 | 2 | 조건부 적합 | Mutation 진입점 참고. 권한·회사 경계는 관리 서버 검증 필요 F-04-003 |
| webmvc | HOLD | 2 | 판단 보류 | 조립 관계만 확인. 독립 화면 구현 표본 없음 F-02-002 |

## 권장 구현과 제한

| 분류 | 프로젝트·심볼 | 참고 범위 | 적용·해제 조건 |
|---|---|---|---|
| 권장 | persistence-jpa [ShareDbCacheConsumeContractTest](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheConsumeContractTest.java#L49) | 만료·동일 해시·병렬 소비·외부 취소를 별도 사례로 작성 | DB 교체 시 동일 계약 재검증 |
| 조건부 권장 | service-default [changeParentOrder](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java#L119) + [이동 검증](../../../../../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java#L90) | 일반 수정과 구조 변경 분리 | 부모 범위 잠금, 발행 시점, 하위 경로까지 동반 확인 |
| 조건부 권장 | graphql-service-default [캐시 수정 검증](../../../../../../../now-share/now-share-graphql-service-default/src/test/java/com/nowone/share/graphql/service/impl/DefaultShareDbCacheGqlServiceTest.java#L50) | 공개 ID와 내부 표현의 변환 검증 | 서버 SDL·권한 검증 추가 |
| 개선 후 사용 | inter-default [put](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareSolidCacheInterService.java#L52) | 기본값 비교는 [공통 서비스](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractSolidCacheService.java#L89) 참조 | F-03-003 기본 TTL 위임 검증 후 사용 |
| 개선 후 사용 | service-default [rollback](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L76) | [일반 해시 입력](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#abstractshareeventhistoryinterservice-l20)을 기준으로 새 행 검토 | F-04-019·020의 무결성·동시성 검증 후 사용 |
| 참고 제외 | service-default [removeCache](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharegroupeventlistener-l77) · persistence-jpa [채번 관찰](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareHistoryConcurrentVersionTest.java#L88) | 키 생성과 관찰 로그만으로 구현 완료를 설명할 수 없음 | F-03-004·F-05-015 해소 후 재분류 |
| 참고 제외 | graphql-service [모듈 사본](https://github.com/NowOne/now-msa/blob/061854db99f87264c75c9b9a1c3d3220950b4adc/now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareModelCache.graphqls) | 현행 화면 작업은 [관리 서버 SDL](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.history.graphqls#L21)에서 시작 | F-02-003의 사본 정비·동기화 확인 |

## 변경 시나리오

| 작업 | 시작 문서 → 변경 순서 | 검증해야 하는 누락 위험 |
|---|---|---|
| 신규 공유 엔티티 | [생성 절차](../../../../../../../docs/manual/source-generation-workflow.md#L37) → DBML → 입력 정의 → 승인된 최초 생성 → 계층별 직접 보완 | 인덱스·기본값·FK, 관리 서버 조립, SDL 및 권한, DTO 왕복. 표본의 불필요한 REST·UI 산출물 포함 금지 |
| 기존 이력 필드 변경 | [이력 규칙](../../../../../../../docs/reference/event-history.md#L24) → [DBML](../../../../../../../docs/db/dbml/share.dbml#L392) → [DTO와 Input](../../../../../../../now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java#L136) → [JPA 변환](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L134) → 공개 시 [SDL](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.history.graphqls#L51)·[페이지](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/a2ui/pages/share/share-history.a2ui.js#L9) | 기존 소스 직접 수정. 조회·부분 수정·롤백 복제·해시 재산출과 기존 클라이언트 동작 확인 |
| 저장 구현 교체 | [모듈 안내](../../../../../../../docs/modules/now-share.md#L25) → [저장 계약](../../../../../../../now-share/now-share-persistence/src/main/java/com/nowone/share/persistence/ShareDbCacheRepository.java) → [현행 잠금](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareDbCacheJPARepository.java#L38) → 관리 서버 의존·Bean 선택 | 원격 조회와 삭제를 분리하면 일회 소비 보장이 달라진다. 원자적 소비·만료·호출 실패·재시도·트랜잭션 취소 계약을 대조한다. 동등한 REST 구현은 미확인 |

## 생성 체계와 규칙 강제 수준

| 단계·규칙 | 실제 근거와 강제 방식 | 검출 한계·개선 |
|---|---|---|
| 입력 | [ShareGroupGenTest](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharegroupgentest-e26e1cea5-l13)와 [이력 정의](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharehistorygentest-e26e1cea5-l60)의 FieldInfo·EntityInfo. [DBML 우선 규칙](../../../../../../../docs/manual/source-generation-workflow.md#L30)은 문서와 리뷰 | R3. 제약과 입력의 차이를 목록화. F-02-009 |
| 산출 | [프로젝트별 생성](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharegroupgentest-e26e1cea5-l47), [REST 후보](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharegroupgentest-e26e1cea5-l122), [UI 후보](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharegroupgentest-e26e1cea5-l144). 실행 승인과 diff 검토 | R3. 메서드 존재는 실제 모듈 등록의 근거가 아니다. 기존 소스 재생성·덮어쓰기 방지 여부 재확인 |
| 주입 이름 | [템플릿](../../../../../../../now-misc/now-cm-gen/src/main/resources/template/service_default.txt#L30)과 [현행 서비스](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L30)는 repository 사용. [Java 규칙](../../../../../../../.agents/skills/java-coding-standards/SKILL.md#L12)은 shareHistoryRepository 요구 | F-06-001 R4. 타입 검사는 명명 불일치를 잡지 못한다. 템플릿 표본 검증부터 적용 |
| 형식·테스트 | [포맷터](../../../../../../../build.gradle#L65), [JUnit](../../../../../../../build.gradle#L104), [테스트 Javadoc 규칙](../../../../../../../.agents/skills/java-coding-standards/SKILL.md#L14) | 컴파일·포맷만으로 테스트 삭제, 단언 약화, 예외 은폐를 검출하기 어렵다. 변경된 테스트와 실패 경로를 수동 리뷰 |
| 문서·계약 | [검증 진입점](../../../../../../../scripts/check-docs.py), [GraphQL 표](../../../../../../../scripts/docs_contracts.py#L147), [DBML 검사](../../../../../../../scripts/docs_contracts.py#L197) | 정적 비교 범위 밖인 런타임 권한·이벤트·트랜잭션은 별도 필요. 자동 실행·필수 CI 차단은 미확인 |
| 변경 통제 | [저장소 지침](../../../../../../../AGENTS.md)과 Git diff, 승인·독립 검토 | 아키텍처 위반·보안 설정 약화·의존 변경·검증 실패 무시에 대한 필수 차단 증거 부족. F-06-005 유지 |

## 문서 개선과 인수인계

1. [모듈 안내](../../../../../../../docs/modules/now-share.md#L19)에 그룹 이동과 일회성 소비의 구현·테스트 쌍, 서버 SDL 경로를 연결한다. F-02-003의 잘못된 사본 선택을 줄인다.
2. [이력 참조](../../../../../../../docs/reference/event-history.md#L50)에 새로 산출할 필드와 원본 참조, 지원 유형, 충돌 정책의 결정 여부를 구분해 기록한다. F-04-019·020의 복제를 막는다.
3. 후속 검토자는 요구사항·기준 커밋·변경 이유·아직 정하지 않은 정책·실행 명령과 결과를 함께 인계받아야 한다. Markdown 경로와 [05의 명령](05-test-operation.md)만으로 재개 가능하다. 이번 검토에는 별도 모델의 독립 검증이나 실행 증거가 없다.

## 후속 평가 전달

신규 06 ID는 발급하지 않았다. F-06-001·005와 F-02-009를 재사용한다. P1은 기본 저장·롤백·채번 회귀 검증이며 P2는 무효화 설명과 SDL·생성 절차 정비다. [기존 07](../../07-final-evaluation.md)은 이번 결과 반영 전이다.

`git ls-files`, `git diff`, `rg`와 파일 직접 열람을 사용했다. Graphify 질의 시간 초과로 12월 11일 그래프 요약은 탐색에만 참고했다. 빌드·테스트·생성기·DB 접속은 수행하지 않았다. 점수는 4점 만점이며 HOLD는 증거 부족, N/A는 역할상 해당 없음이다.
