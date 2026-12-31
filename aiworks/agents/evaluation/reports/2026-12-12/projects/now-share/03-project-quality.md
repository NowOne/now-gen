# now-share · 03 프로젝트 품질

**자체 품질은 보완 필요. 그룹 이동은 변경 규칙과 검증이 연결되지만 기본 TTL 쓰기와 그룹 캐시 무효화는 공개 동작을 그대로 신뢰하기 어렵다.**

| 항목 | 내용 |
|---|---|
| 평가 회차 · 지시서 | [2026-12-12](../../README.md) · v3.1 · [03 단계](../../../../03-project-quality.md) |
| 평가 시각 · 상태 | 2026-12-13 22:46 KST · COMPLETED |
| 평가 대상 | `:now-share:now-share-*` 11개. 상위 `:now-share`는 구조 집계에서만 취급 |
| 회차 기준 → 이번 검토 | `local/devel` @ `e26e1cea5` → `devel` @ `57d7d73f95dd87821e52a8641106a2cd871cb295` · 시작 시 clean |
| 범위 | [01 목록](../../01-project-discovery.md) · [02 구조](../../02-architecture-foundation.md) · [공통 03](../../shared/03-project-quality.md) 연계. Gradle·소스·테스트 목록 전수 검색, 아래 경로 상세 표본 |
| 검증 수준 | 정적 검토. 두 커밋 사이 now-share 변경은 README에 한정. 조립 서버와 문서는 이번 커밋에서 다시 확인 |

## 프로젝트 종합 평가

[settings.gradle](../../../../../../../settings.gradle) 기준 운영 Java 115개와 테스트 Java 17개를 분류했다. 아래 프로젝트 링크는 직접 의존성을 선언한 빌드 파일이다. api·implementation의 project 선언만 집계했다. 실행 시 Bean 선택과 구분한다.

| 프로젝트 | 운영 / 테스트 | 직접 의존 | 역할과 표본 | B/F/G/K |
| --- | --- | --- | --- | --- |
| [now-share-cmm](../../../../../../../now-share/now-share-cmm/build.gradle) | 10 / 0 | now-cm-cmm, now-cm-event | DTO·Input·Event / [ShareHistory](../../../../../../../now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java#L95) | 3/3/3/2 |
| [now-share-inter](../../../../../../../now-share/now-share-inter/build.gradle) | 6 / 0 | now-cm-cmm, now-cm-event, now-share-cmm | 공개 연계 / [캐시 쓰기](../../../../../../../now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareSolidCacheInterService.java#L21) | 2/2/3/2 |
| [now-share-inter-default](../../../../../../../now-share/now-share-inter-default/build.gradle) | 7 / 2 | now-cm-cache, now-share-service, now-share-inter | 연계 구현 / [저장 위임](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareSolidCacheInterService.java#L52) | 2/2/3/2 |
| [now-share-service](../../../../../../../now-share/now-share-service/build.gradle) | 9 / 0 | now-cm-service, now-share-cmm | 업무 계약 / [이력](../../../../../../../now-share/now-share-service/src/main/java/com/nowone/share/service/ShareHistoryService.java#L26) | 3/3/3/3 |
| [now-share-service-default](../../../../../../../now-share/now-share-service-default/build.gradle) | 11 / 4 | now-cm-cache, now-cm-crypto, common, now-share-persistence, now-share-service | 업무 규칙 / [그룹](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java#L69) | 2/2/3/2 |
| [now-share-persistence](../../../../../../../now-share/now-share-persistence/build.gradle) | 9 / 0 | now-cm-repository, now-share-cmm | 저장 계약 / [이력](../../../../../../../now-share/now-share-persistence/src/main/java/com/nowone/share/persistence/ShareHistoryRepository.java) | 3/3/3/3 |
| [now-share-persistence-jpa](../../../../../../../now-share/now-share-persistence-jpa/build.gradle) | 27 / 9 | now-cm-data-jpa, now-share-persistence | 영속화 / [캐시 소비](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java#L217) | 3/3/3/2 |
| [now-share-graphql-service](../../../../../../../now-share/now-share-graphql-service/build.gradle) | 9 / 0 | now-cm-graphql-service, now-share-service | GraphQL 계약 / [그룹](../../../../../../../now-share/now-share-graphql-service/src/main/java/com/nowone/share/graphql/service/ShareGroupGqlService.java) | 3/2/3/2 |
| [now-share-graphql-service-default](../../../../../../../now-share/now-share-graphql-service-default/build.gradle) | 9 / 2 | now-share-graphql-service | GraphQL 위임 / [부모 변경](../../../../../../../now-share/now-share-graphql-service-default/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareGroupGqlService.java#L35) | 3/3/3/3 |
| [now-share-graphql-service-default-controller](../../../../../../../now-share/now-share-graphql-service-default-controller/build.gradle) | 18 / 0 | now-cm-graphql-controller, now-share-graphql-service | API 진입 / [그룹 Mutation](../../../../../../../now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareGroupMutationGqlController.java#L60) | 3/3/3/2 |
| [now-share-webmvc](../../../../../../../now-share/now-share-webmvc/build.gradle) | 0 / 0 | now-cm-data, now-cm-webmvc, now-share-service | 서버 조립 의존성. 독립 기능 표본 없음 | N/A/2/3/2 |

[공통 계약](../../../../../../../now-inter/common/build.gradle), AM·HR의 service-default와 graphql-service-default가 inter에 직접 의존한다. [관리 서버](../../../../../../../now-mvc-server/now-admin-mvc-server/build.gradle)는 구현·컨트롤러·조립 모듈 6개를 직접 참조한다. 의존 선언만으로 특정 메서드가 호출된다고 판단하지 않았다.

| 영역 | 점수 | 근거 | 발견 ID | 검증 한계 |
|---|---|---|---|---|
| B 코드 품질 | 2 | 계약과 구현은 분리됐으나 기본 쓰기 경로가 저장 전 종료 | F-03-003 | 실사용 빈도 미집계 |
| F 문서 일치 | 2 | 이력 용어는 일치, 캐시 설명과 SDL 선택 주의 | F-03-004, F-02-003 | 배포 리소스 미검사 |
| G 유지보수성 | 3 | 계층별 이름과 위임이 일정, 필드명 예외 존재 | F-06-001 | 전 클래스 스타일 검사 미실행 |
| K 변경 안전성 | 2 | 그룹 변경 회귀 표본 존재, 이력·TTL에 수동 연결 지점 다수 | F-03-003, F-02-008 | 동시성은 04·05 참조 |

## 자체 발견

### F-03-003 · 기본 TTL의 공유 캐시 쓰기가 저장 전에 종료

| 항목 | 내용 |
| --- | --- |
| 관련 평가 영역 · 발견 유형 | B·K · 자체 결함 |
| 원인 프로젝트 | now-share-inter-default |
| 영향 프로젝트 | now-share-inter 소비자, 캐시 서비스 |
| 심각도 · 확신도 · 확인 상태 | Medium · 높음 · 정적 확인 |
| AI 복제 위험도 · 개선 우선순위 | R3 · P1 |
| 관련 파일·심볼 | [공개 put](../../../../../../../now-share/now-share-inter/src/main/java/com/nowone/share/inter/ShareSolidCacheInterService.java#L21) → [기본 위임](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareSolidCacheInterService.java#L52) → [저장 호출과 catch](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultShareSolidCacheInterService.java#L74) → [상속 계약](../../../../../../../now-share/now-share-service/src/main/java/com/nowone/share/service/ShareSolidCacheService.java#L20) → [long 인자](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/CmSolidCacheService.java#L30) |
| 기대 동작 | 유효한 기본 put은 서비스의 기본 만료 규칙에 따라 한 번 저장한다. |
| 실제 동작 | 두 인자 put은 null을 넘기며 0 이하도 null로 바뀐다. 4인자 saveValue 호출 직전 Long을 long으로 풀 때 NullPointerException이 발생한다. catch에서 로그만 남기고 반환한다. |
| 발생 조건 및 영향 | 정상 키와 직렬화 가능한 값이라도 해당 L2 쓰기가 생략된다. [별도 set](../../../../../../../now-share/now-share-inter-default/src/main/java/com/nowone/share/inter/impl/DefaultSharePersistCacheInterService.java#L130)에도 [같은 원시형 계약](../../../../../../../now-share/now-share-service/src/main/java/com/nowone/share/service/ShareDbCacheService.java#L20)이 적용되며 명시적 null 전달 시 이 메서드 안에 catch가 없다. |
| 반대 근거 및 보완 장치 | [기본 서비스](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractSolidCacheService.java#L89)는 0L을 전달하지만 해당 오버로드를 거치지 않는다. [양수 TTL 경로](../../../../../../../now-inter/common/src/main/java/com/nowone/common/abst/AbstractLocalSolidCache.java#L103)는 이 예외의 대상에서 제외한다. |
| AI 복제 영향 | 옵션값을 그대로 primitive 인자에 넘기는 위임을 다른 캐시 구현에 복사할 수 있다. |
| 최소 개선안 | 기본 만료 정책과 단위를 명시하고 경계에서 누락·비양수 값을 서비스 기본값으로 정규화한다. 그룹 인자는 보존한다. |
| 완료 검증 방법 | 기본·null·0·음수·양수별 저장 횟수, 전달 TTL·그룹, 재조회 값을 검증한다. 키·값 거부 및 직렬화 실패는 별도 검증한다. |

### F-03-004 · 그룹 목록 무효화 설명과 실제 처리 불일치

| 항목 | 내용 |
| --- | --- |
| 관련 평가 영역 · 발견 유형 | F·B · 자체 결함 |
| 원인 프로젝트 | now-share-service-default |
| 영향 프로젝트 | 관리 서버 그룹 이벤트 소비자 |
| 심각도 · 확신도 · 확인 상태 | Low · 높음 · 정적 확인 |
| AI 복제 위험도 · 개선 우선순위 | R2 · P2 |
| 관련 파일·심볼 | [등록](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/bean/ShareBeanConfig.java#L22) → [리스너 설명](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java#L18) → [removeCache](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/event/ShareGroupEventListener.java#L67) · [키 테스트](../../../../../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/event/ShareGroupEventListenerTest.java#L42) |
| 기대 동작 | 커밋 후 처리에 대한 설명과 실제 부수 효과가 일치한다. |
| 실제 동작 | removeCache는 키를 만든 뒤 유효한 경우에도 제거 호출 없이 끝난다. TODO는 캐시 적용 결정을 유보한다. |
| 발생 조건 및 영향 | 그룹 변경 후 목록 갱신을 이 메서드에 맡길 경우 제거가 일어나지 않는다. 실제 오래된 값의 노출은 미확인이다. |
| 반대 근거 및 보완 장치 | [이력 기록](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharegroupeventlistener-l107)은 별도 경로이며 키 조립 테스트도 있다. 활성 목록 캐시가 없다면 삭제 기능은 불필요하다. |
| AI 복제 영향 | 메서드 이름을 믿고 동일한 빈 구현을 복사할 수 있다. |
| 최소 개선안 | 소비처부터 확인한다. 미사용이면 주석과 호출을 정리하고 사용 중이면 실제 저장소의 삭제와 연결한다. |
| 완료 검증 방법 | 미사용 시 호출·문서 일치를 확인한다. 사용 시 커밋 후 해당 그룹만 제거되고 트랜잭션 취소 시 보존되는지 검증한다. |

## 의존 위험과 문서 대조

| 문서·규칙 / 원인 | 실제 영향과 완화 | 판정·정비 방향 |
|---|---|---|
| [모듈 안내](../../../../../../../docs/modules/now-share.md#L19) · now-inter/common | 공개 계약에서 구현으로 추적 가능. 전이 노출 범위는 직접 호출보다 넓음 | F-02-001 부분 완화. 소비자별 직접 선언 확인 |
| [조립 모듈](../../../../../../../now-share/now-share-webmvc/build.gradle) | Java 0개, 관리 서버 의존 확인 | F-02-002. 기능 구현 대신 조립 목적 명시 |
| GraphQL 서비스와 서버 | 모듈의 [구 SDL 예](https://github.com/NowOne/now-msa/blob/061854db99f87264c75c9b9a1c3d3220950b4adc/now-share/now-share-graphql-service/src/main/resources/graphql/mvc.ShareModelCache.graphqls) 등 16개와 서버의 [이력 SDL](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.history.graphqls#L21) 등 9개 | F-02-003·008. 개수로 호환성을 판정할 수 없어 서버 필드와 리졸버를 대조해야 함 |
| [용어집](../../../../../../../docs/specs/now-share/GLOSSARY.md#L38) · [DBML](../../../../../../../docs/db/dbml/share.dbml#L393) | [rollbackOid 설정](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L78)은 문서와 일치 | 실제 업무 복원과 신규 행 무결성은 04에서 분리 평가 |
| [Java 규칙](../../../../../../../.agents/skills/java-coding-standards/SKILL.md#L12) | [생성자 인자](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareHistoryService.java#L30)와 repository 명명 기준 대조 | F-06-001 재확인. 생성본과 수작업 구간을 분리하여 점검 |

표본을 직접 설명하는 별도 ADR은 확인하지 못했다. 업무 규칙은 모듈 안내와 이력 참조 문서를 기준으로 삼았다.

## 변경 시나리오 및 대표 구현

1. **그룹 이동은 조건부 권장**. [Mutation](../../../../../../../now-share/now-share-graphql-service-default-controller/src/main/java/com/nowone/share/graphql/controller/ShareGroupMutationGqlController.java#L60) → [GraphQL 위임](../../../../../../../now-share/now-share-graphql-service-default/src/main/java/com/nowone/share/graphql/service/impl/DefaultShareGroupGqlService.java#L35) → [서비스](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java#L119) → [공통 트리](../../../../../../../now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java#L326) → [부모 범위 잠금](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareGroupJPAdapterRepository.java#L277) → [JPA](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareGroupJPARepository.java#L60). [일반 수정](../../../../../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java#L69)에서 구조 변경을 제한한다. [통합 테스트](../../../../../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/ShareGroupTreeIntegrationTest.java#L99)에서 하위 경로·깊이·형제 순서와 발행 중 실패 복귀를 검토한다. 커밋 후 비동기 실패는 따로 검증해야 한다.
2. **이력 필드 추가는 동시 변경 필요**. [생성 입력](https://github.com/NowOne/now-gen/blob/5eaf2ab3892bfe329dbf380b0772f95f442c6ec1/aiworks/archive/sources.md#sharehistorygentest-e26e1cea5-l60), [DTO](../../../../../../../now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java#L118), [Input](../../../../../../../now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java#L180), [변환](../../../../../../../now-share/now-share-cmm/src/main/java/com/nowone/share/cmm/dto/ShareHistory.java#L226), [엔티티](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/entity/ShareHistoryEntity.java#L102), [저장](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L128), [조회](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L166), [부분 갱신](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java#L242)을 대조한다. 공개 필드라면 [서버 입력](../../../../../../../now-mvc-server/now-admin-mvc-server/src/main/resources/graphqlall/share/share.history.graphqls#L51)과 [관리 화면 연산](../../../../../../../now-cm/now-cm-webui/src/main/resources/META-INF/resources/webjars/nowjs/2.0.0/base/a2ui/pages/share/share-history.a2ui.js#L9)도 확인한다. DB 왕복·누락값 처리·기존 쿼리 호환·해시 포함 여부를 검증한다.
3. **일회성 소비는 저장 계층 표본으로 권장**. [잠금·삭제](../../../../../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareDbCacheJPAdapterRepository.java#L217)와 [동시 소비 테스트](../../../../../../../now-share/now-share-persistence-jpa/src/test/java/com/nowone/share/persistence/jpa/ShareDbCacheConsumeContractTest.java#L96)를 함께 읽는다. 다른 저장소에서 동일한 원자성을 검증해야 한다.

## 후속 평가 전달

P1 F-03-003은 inter-default부터 보완하고 P2 F-03-004는 service-default의 캐시 사용 결정을 확인한다. [04 보안·무결성](04-security-integrity.md)에 이력과 트랜잭션 경계, [05 테스트·운영](05-test-operation.md)에 TTL 위임 테스트 공백을 전달한다.

`git ls-files`, `git diff`, `rg`와 파일 직접 열람을 사용했다. Graphify 질의 시간 초과로 12월 11일 그래프 요약은 탐색에만 참고했다. 빌드·테스트·생성기·DB 접속은 수행하지 않았다. 점수는 4점 만점이며 HOLD는 증거 부족, N/A는 역할상 해당 없음이다.
