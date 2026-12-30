# Board 공통 Tree 전환 Stage 3 완료보고서

## 1. 작업·승인 경계

- 이슈: #87 / `V1.0.0`(`m100`), 브랜치: `local/task87`
- 수행·구현계획서: `aiworks/plans/2026_10/task_m100_87.md`, `task_m100_87_impl.md`
- Stage 2 결과·Stage 1/2 단계별 커밋·Stage 3 착수를 작업지시자가 승인했다.
- 승인 범위 커밋: Stage 1 `b35c0d8b2`, Stage 2 `0b3af1140`.
- 추가 `승인`은 진행 승인으로 확인했으며 Stage 3 커밋 승인으로 확대하지 않았다.
- 보고서 제시 후 Stage 4 착수와 ModelMapper 추가를 승인받았고, 별도 질문에서 `Stage 3 커밋 승인`을 받았다. 본 단계 소스·테스트·보고서·계획 이력·오늘 할 일을 커밋한 뒤 Stage 4를 진행한다. ModelMapper 의존성 반영은 Stage 4에 구분한다.

## 2. 구현 요약

### 2.1 공통 helper의 후방 호환 확장

파일: `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java`

Stage 1에서 확정한 세 helper만 추가했다.

```java
protected D getLastChild(String compOid, String parentOid);
protected long nextSortOrder(String compOid, String parentOid);
protected D prepareTreePosition(D dto, D parentDTO, long sortOrder);
```

- 마지막 형제 query는 회사 조건을 필수로 포함하고 빈 부모는 `IS NULL`로 정규화한다. Board 타입 조건은 추가하지 않는다.
- 빈 형제 목록은 순서 0, 마지막 형제가 있으면 마지막 순서+1이다. null·음수·overflow를 임의 보정하지 않고 거부한다.
- 구조 계산 helper는 조회·저장·이벤트 없이 상속 builder로 부모/경로/깊이/순서만 설정한다.
- 기존 회사 없는 overload·`processChangeParentOrder`·상태 전파 로직은 변경하지 않았다. `CmTreeRepository`에도 새 필수 메서드를 추가하지 않았다.

### 2.2 Board 서비스 전환

파일:

- `now-cms/now-cms-service/src/main/java/com/nowone/cms/service/CmsBoardService.java`
- `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/impl/DefaultCmsBoardService.java`

`CmsBoardService extends CmTreeService`, `DefaultCmsBoardService extends AbstractTreeService`를 적용했다.

| 경로 | 적용 내용 |
| --- | --- |
| add | 회사·부모별 마지막 다음 순서를 서버에서 계산. 입력 sortOrder를 신뢰하지 않고 부모/경로/깊이도 공통 helper로 계산 |
| 독립 move | 공통 `validateTreeMove`로 자기/자손 부모를 거부하고 활성·회사 부모를 확인. 기존 순서를 보존하고 새 구조 저장+회사 범위 자손 갱신을 사용. 이벤트 추가 없음 |
| edit | 부모 변경 시 구조 저장으로 루트 NULL 반영. 순서는 저장값 보존. 기본 게시판 전환 시 기존 기본 해제를 부모 변경 여부와 무관하게 적용. 업무 필드·작업 사용자 병합 후 EDIT 1회 |
| 새 재정렬 | `changeParentOrder(CmsBoard.DTO request, String parentOid, String preOid)` 구현. 회사·대상·작업 사용자만 요청에서 사용하고 업무 값은 재조회한 대상에서 유지 |
| 상태·기본·삭제 | 기존 enable/disable/setDefault/remove 경로 유지. 상태/삭제 cascade나 새로운 soft-delete 정책 도입 없음 |

재정렬은 빈 parent/pre를 null로 정규화한다. pre=null은 첫 위치, 그 외에는 같은 회사·새 부모의 앞 형제 다음에 삽입한다. 자기 앞 형제, 다른 회사/부모의 앞 형제, 누락·잘못된 순서 값은 거부한다. 요청 검증 후 회사 범위 형제 증가→구조 저장→필요한 자손 갱신을 서비스 트랜잭션에서 실행한다. 성공 경로에서는 대상 EDIT 한 건만 발행한다.

회사 없는 `changeParentOrder(String,String,String)`, 회사/이전 경로 없는 `updateChildrenPath`, 공통 전파 의미의 `changeUseYn`은 명시적 미지원이다. 단건 상태 변경으로 조용히 대체하지 않는다.

## 3. 검증 설계·예산

모든 증거의 확인 책임은 본 작업 에이전트에 있다. 각각의 주장을 아래 최소 증거로 구분해 확인한다.

| 주장 | 결정적 증거 | 한계 |
| --- | --- | --- |
| 회사별 add 순서 및 재정렬 요청 검증 | Board 단위 테스트의 query 조건 capture·잘못된 요청 거부 + 실제 JPA 회사별 저장 결과 | 동시 요청의 순서 직렬화 보장은 아님 |
| 루트/부모 변경의 경로·깊이·순서 저장 | Spring proxy 서비스 호출 후 새 트랜잭션·clear·재조회 | 운영 DB·REST 다중 요청 검증 아님 |
| 자손 실패 시 대상/형제/먼저 저장한 자손/기본 해제 롤백 | 실제 자손 관계 오류를 후순위에 배치하고 외부 서비스 호출 실패 뒤 전체 row 재조회 | commit 실패 후 이미 발행된 이벤트 회수 보장은 아님 |
| Board 업무·이벤트 보존 | Board/콘텐츠-게시판 서비스 회귀 및 새 재정렬 이벤트 capture | 실제 화면·콘텐츠 매핑 HTTP 왕복은 Stage 4/5 |
| 공통 기존 경로 영향 구분 | helper 추가만인 diff 확인 및 HrGroup 기존 서비스/수명주기 테스트의 변경 전후 비교 | 동일 기존 실패 12건이 있어 회귀 전체 통과로 판정하지 않음. 전체 도메인 회귀는 Stage 5 |

## 4. 테스트 구성과 확인 항목

### 4.1 서비스 단위 테스트

파일: `now-cms/now-cms-service-default/src/test/java/com/nowone/cms/service/impl/DefaultCmsBoardServiceTest.java`

- 기존 move 테스트의 예상 쓰기 경로를 새 구조 계약으로 변경했다. 자손의 실제 저장은 아래 통합 테스트에서 검증한다.
- 회사+루트 NULL 조건 query capture, 다른 Board 타입을 포함한 마지막 형제 다음 순서, 잘못된 마지막 순서 거부.
- 재정렬에서 요청 업무 필드 무시·저장 업무 값 보존·작업 사용자 반영·EDIT 종류/전후 DTO·발행 1회 확인.
- 자기 부모/자손 부모/자기 앞 형제/다른 회사·부모 앞 형제/없는 앞 형제/회사 누락·대상 누락/잘못된 앞 순서 거부.
- 자손 쓰기 예외 시 이벤트 없음, edit 부모 변경 시 순서·기본 게시판·작업 사용자 유지.
- 회사 없는 공통 Tree 명령 미지원 확인.

### 4.2 실제 서비스→JPA 통합 테스트

새 파일: `now-cms/now-cms-webmvc-server/src/test/java/com/nowone/cms/persistence/jpa/CmsBoardTreeTransactionTest.java`

- 기존 서버 모듈에 Service/JPA/Boot Test/H2가 함께 있어 의존성 추가 없이 조합했다. 실제 실행 서버 애플리케이션을 기동한 것은 아니다.
- 명시적 테스트 Configuration에서 Board Service/Adapter와 기존 공통 Bean 설정만 조립하고 웹 환경은 NONE으로 둔다. 기존 서버용 application 설정 대신 테스트 전용 config location을 지정했다.
- DB는 `jdbc:h2:mem:cms_board_tree_stage3`이며 삭제 전에 실제 JDBC URL을 검사한다.
- 테스트 자체에 `@Transactional`을 붙이지 않는다. 서비스가 Spring AOP proxy인지 assert하고, 서비스 호출 자체의 커밋/롤백 이후 새 트랜잭션에서 영속성 문맥을 clear하고 읽는다.
- 독립 move 루트 NULL·자손 깊이 감소·기존 순서/운영자/기본 보존·이벤트 없음.
- 루트 첫 위치/앞 형제 다음 삽입·타회사와 자식의 순서 불변·작업 사용자/시간·단일 이벤트.
- 동일 부모 내 순서 동률인 형제 뒤 삽입 결과와 자손 경로 불변.
- 후순위 자손의 부모 불일치로 재정렬/독립 move/edit를 실패시켜 대상·증가된 루트 형제·먼저 저장된 자손·기본 해제가 모두 롤백됨을 확인.
- 자손 때문에 깊이 8을 넘는 이동은 롤백하고, 깊이 8의 leaf 추가는 실제 저장한다.
- 부모 변경 edit의 업무 필드·기본 해제·작업 사용자·서버 순서 커밋.
- add의 회사·부모별 마지막 다음 순서, 상태 비전파와 기존 물리 삭제/자식 보존.

## 5. 실행과 결과

### 5.1 중간 실패 및 수정

1. 서버 모듈의 테스트에서 ModelMapper 직접 import가 컴파일되지 않았다. 기존 라이브러리가 runtime에만 노출되었기 때문이다. testImplementation 추가 승인 질문에 답변이 없어 의존성을 추가하지 않고 기존 `AbstractCommonBeanConfig`를 재사용했다.
2. 통합 테스트가 기존 remove를 soft-delete로 가정해 실패했다. 공통 Adapter의 물리 삭제 경로를 확인했고 제품 동작을 바꾸지 않고 검증 기대값을 물리 삭제+자식 보존으로 바로잡았다.
3. 새 overload의 null 요청 테스트가 String/DTO overload 사이에서 모호해 컴파일 실패했다. 테스트 인자를 `(CmsBoard.DTO) null`로 명시했다.

### 5.2 최종 대상 실행

대상 최초 `--dry-run`에서 generator 테스트가 없음을 확인했다. 확장한 HrGroup/Path 대상도 생성 테스트가 아닌 정확한 FQCN만 지정했다.

```bash
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.jpa.CmsBoardTreeTransactionTest :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsBoardPathTest :now-cms:now-cms-graphql-service-default-controller:compileJava --console=plain
```

위 실행에서는 CMS 서비스·통합 테스트가 통과했으나 HrGroup에서 19건 중 12건이 실패하여 Gradle 전체 실행은 실패했다. 중단 뒤 Path/GraphQL 검증은 별도 실행했다.

HrGroup 원인 구분을 위해 임시 경로에 `git show HEAD:now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java`로 Stage 3 이전 공통 클래스를 추출하고, 일회성 Gradle init script에서 공통 `compileJava`의 해당 파일만 이전 파일로 대체했다. 작업 트리·HrGroup 소스는 바꾸지 않았다.

```bash
./gradlew --init-script <임시경로>/task87-baseline.init.gradle :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest --console=plain
```

변경 전에도 동일한 12개 테스트가 같은 위치에서 실패했다. 대표 원인은 `plusChildSortOrder(any(), any(), any())`에서 primitive 인자의 null 언박싱이며, 이후 Mockito matcher/verification 오류가 이어진다. 상태 정책 테스트에는 null 결과 및 기대 예외 미발생도 있었다. 모든 실패 원인을 matcher 하나로 단정하지 않으며, 이번 이슈 범위에서 HrGroup 테스트/제품을 수정하지 않았다.

| HrGroup 비교 | 실행 | 실패 | 결과 |
| --- | ---: | ---: | --- |
| 현재 공통 클래스 + ServiceTest/LifecyclePolicyTest | 19 | 12 | Service 8/12, Lifecycle 4/7 실패 |
| Stage 3 이전 공통 클래스 + 동일 테스트 | 19 | 12 | 동일 테스트·동일 실패 위치 재현 |

따라서 이 선택된 테스트 집합에서 **추가된 실패는 확인되지 않았으나 HrGroup 회귀 통과는 아니다.** 임시 baseline 소스/init script/비교용 JSON은 비교 후 삭제했다.

이후 임시 설정 없이 다음 명령으로 현재 공통 소스를 다시 컴파일하고 CMS 결과를 확인했다.

```bash
./gradlew :now-cms:now-cms-service-default:test --tests com.nowone.cms.service.impl.DefaultCmsBoardServiceTest --tests com.nowone.cms.service.impl.DefaultCmsContentBoardServiceTest :now-cms:now-cms-webmvc-server:test --tests com.nowone.cms.persistence.jpa.CmsBoardTreeTransactionTest :now-cms:now-cms-cmm:test --tests com.nowone.cms.cmm.util.CmsBoardPathTest :now-cms:now-cms-graphql-service-default-controller:compileJava --console=plain
```

`BUILD SUCCESSFUL`. 현재 공통 클래스를 다시 컴파일했다. CMS 테스트의 입력·산출물이 동일해 Service/통합 테스트는 Gradle의 UP-TO-DATE 결과를 재사용했고, Path 테스트는 실행했다.

| CMS 테스트 | 건수 | 실패/오류/skip |
| --- | ---: | --- |
| DefaultCmsBoardServiceTest | 49 | 0/0/0 |
| DefaultCmsContentBoardServiceTest | 24 | 0/0/0 |
| CmsBoardTreeTransactionTest | 12 | 0/0/0 |
| CmsBoardPathTest | 28 | 0/0/0 |
| 합계 | **113** | **0/0/0** |

각 모듈의 `build/test-results/test/TEST-{FQCN}.xml`에서 결과를 확인했다. CMS Service/통합은 2026-10-27 11:53 KST, Path는 11:56 KST 실행 결과다. GraphQL controller와 관련 interface 컴파일도 통과했다. JVM/Gradle/ModelMapper 기존 경고는 남아 있다.

### 5.3 변경 확인

- `git diff --check` 통과. 새 보고서/테스트 파일의 공백도 별도 확인한다.
- `graphify update .` 완료. 66,323 nodes·121,673 edges·5,543 communities로 그래프/보고서를 갱신했다. 기존 label 누락 등 225개 경고와 규모 제한에 따른 HTML 생략은 남아 있다.
- DBML·Entity·Repository 제품 소스·GraphQL·UI·Gradle 의존성 무변경이다. 생성·배포·외부 DB 보정·push·merge는 하지 않았다.
- Spring 트랜잭션 공식 자료(Context7 Spring Framework v7.0.5)를 참고했으며 실제 원자성 판단은 위 서비스 proxy→JPA 통합 결과를 사용한다.

## 6. 미보장 사항과 다음 승인

- #86의 REST 다중 요청 원자성은 해결하지 않았다. 서비스의 `@Transactional`만으로 원격 요청을 같은 DB 트랜잭션으로 묶을 수 없다.
- 동시 add/재정렬의 순서 유일성, 회사 전체 기본 게시판 동시성, 이벤트의 commit 이후 전달 보장은 이번 단계의 성공 주장에 포함하지 않는다.
- 경로 500 경계는 기존 Path 단위 테스트로 확인하며, DB의 OID 길이·깊이 제약을 함께 만족하는 운영 데이터 보정/검수는 Stage 5 범위다.
- GraphQL 로그인 회사/사용자 강제, REST HTTP 왕복/기존 응답 타입, 화면 재정렬 연결은 Stage 4에 남겼다.
- 콘텐츠-게시판 서비스 회귀를 재실행했으나 화면 연결/해제·대표 지정 실검수와 전체 공통 사용처 영향 검증은 Stage 4/5에서 한다.

Stage 3 결과 검토·본 단계 소스/테스트/보고서/오늘 할 일 커밋·Stage 4 착수 승인을 요청한다. 승인 전 다음 단계나 커밋을 진행하지 않는다.
