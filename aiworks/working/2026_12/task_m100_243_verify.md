# [#243](https://github.com/NowOne/now-msa/issues/243) HR-04 업무 사용자 상태 전환과 삭제·감사 정책 독립 검증

## 검증 1회차 · FINAL · FAIL

**같은 휴직 요청에 동일한 연락처 원문을 포함해 두 번 보내면 사용자 저장과 커밋 후 변경 이벤트가 각각 두 번 발생했다.** 업무 메일, 개인 메일, 휴대전화, 자택 전화 네 경우 모두 재현했다. [구현계획 v1의 2단계 3항](../../plans/2026_12/task_m100_243_impl.md#2단계--전환-정책과-감사-주체)과 [업무 기준 §4.2](../../../docs/reference/now-hr/membership.md#42-userstatus)는 두 번째 요청의 저장과 이벤트를 생략하도록 규정한다.

기존 필수 검사 157건과 소셜 가입 5건은 통과했다. 전체 회귀에서 남은 14건은 변경 전과 원인이 같았다. 이번 FAIL의 근거는 격리 환경에서 추가로 확인한 아래 결함 1건이다.

### 1. 대상과 독립성

- GitHub `NowOne/now-msa` · V1.0.0 · [#243 원문과 업무 결정](https://github.com/NowOne/now-msa/issues/243#issuecomment-7689522469) · CLOSED. [수행계획 v1](../../plans/2026_12/task_m100_243.md)과 [구현계획 v1](../../plans/2026_12/task_m100_243_impl.md) 승인 범위 전체를 대조했다.
- Full HIGH · 원 구현은 Batch 1~4단계 · 이번 검증은 종료 후 별도 요청이다. [이전 최종 보고서](../../report/2026_12/task_m100_243_report.md)와 승인 이력, 병합 및 이슈 상태는 유지했다.
- 검증자 `/root/verify_hr243`은 구현에 참여하지 않은 별도 에이전트다. 주관자가 원문과 비교용 기준 버전의 실행 결과를 제공했고 검증자가 후보에서 직접 검사와 추가 실험을 수행했다. [검증 규칙](../../agents/hyper-waterfall/verification.md) 버전은 `ff75e547ceca23ea8e7529ec0c0ed9b7f0c17282`다.
- 2026-12-14 17:41~17:44:53 KST · macOS · JDK 25.0.2 · Gradle Wrapper 9.1.0 오프라인 · Spring 트랜잭션 프록시와 격리 H2. 별도 검증의 첫 회차다.

| 기준 | 확인값 |
| --- | --- |
| 최초 기준 커밋 | `d5853a927b045641659868890b73479ee6981974` |
| 작업 트리 | `/Users/nowone/.codex/worktrees/task243/now-msa` · `local/task243` |
| 검증 HEAD | `99130d8eb850fe785cca156980474258f978e59a` |
| 병합 커밋 | `a2bfcf67c5e7e593260fe19cbf7a7d6706fbd272` |
| 검증·병합 공통 트리 | `3c4c53e04402171fe152d6f486242ec461343846` |

작업 트리에서 검증 전후 HEAD와 트리, 인덱스, 미반영·미추적 변경을 대조했다. 검증 대상이 유지됐고 병합 트리와 일치했다. 변경 29개 파일은 운영 Java 12개, 테스트 7개, GraphQL 스키마 1개, 문서 9개다. 실제 저장소에는 검증용 테스트를 추가하지 않았다.

### 2. 수락 조건과 설계 검토

| 수락 조건 | 확인한 코드와 증거 | 판정 |
| --- | --- | --- |
| 물리 삭제 거부 및 참조 보존 | [사용자 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java)와 HR 어댑터의 DTO·식별자 삭제 거부, 사용자·소속·메타·합성 로그인 참조 보존. 관리자 요청 처리자와 삭제 거부 확인 | PASS |
| 사용자 구분별 전환·재입사 | [정책 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserTransitionPolicyTest.java)에서 4개 구분 × 7개 시작 상태 × 7개 목적 상태 대조. 전용 입사 확정과 OUT 후 기존 식별자 재사용 거부 확인 | PASS |
| 같은 상태·정보의 재시도 | [기존 통합 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserLifecycleIntegrationTest.java)의 마스킹 값 재시도는 통과했다. 같은 원문을 재전송한 추가 4건은 모두 저장·이벤트가 반복됐다. | **FAIL** |
| 입사·휴직·복직 및 감사 | [상태 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserStatusService.java)의 대표 부서 지정과 예정 메타 정리, 실패 시 롤백, 휴직 소속 유지, 복직 자격과 [GraphQL 감사값·LEAVE 계약](../../../now-hr/now-hr-graphql-service-default-controller/src/test/java/com/nowone/hr/graphql/controller/HrUserMutationGqlControllerTest.java) 확인 | PASS |
| 퇴사·탈퇴 | [소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)의 대표 해제, 과거·현재·경계·미래·비활성 처리, 퇴사와 가입 경합 순서, 중간 실패 후 사용자·소속 복구 확인 | PASS |

사용자 행 잠금과 서비스 트랜잭션, 상태 변경 전후의 이벤트 값, 기존 테스트의 정책 변경 단언을 검토했다. 기존의 삭제 성공 기대는 거부와 참조 보존으로, 사용 여부는 실제 저장 상태와 DTO 판정 확인으로 바뀌었다. 관리자 OUT은 일반 수정 경로를 사용한다. 전용 `confirmAdmission`·`resign` 메서드는 서비스 프록시로 검증했으며 별도 운영 호출자는 확인되지 않았다. 기존 사용자 테스트에서 연락처 원문의 동일 요청을 반복하는 경우는 빠져 있었다.

### 3. 검사와 회귀 비교

[구현계획 §3](../../plans/2026_12/task_m100_243_impl.md#3-테스트-구성과-실행-순서)과 [수행계획 §4](../../plans/2026_12/task_m100_243.md#4-변경-전-검증과-완료-판정)의 명령을 사용했다. 각 Gradle 명령은 `--dry-run`으로 생성 작업 제외를 확인했다. 검사별 집계에는 같은 테스트가 중복되므로 합산하지 않는다.

| 검사 | 종료 코드 | 통과 | 실패 | 건너뜀 | 확인 결과 |
| --- | ---: | ---: | ---: | ---: | --- |
| 4단계 누적 필수 검사 | 0 | 157 | 0 | 0 | 서비스 153건, 컨트롤러 4건. 1~3단계 필터 포함 |
| 관리자 SNS 가입 별도 검사 | 0 | 5 | 0 | 0 | `SnsSignupTransactionTest` |
| 변경 전 비교 회귀 | 1 | 210 | 25 | 0 | 기준 커밋의 별도 사본에서 재실행 |
| 변경 후 비교 회귀 | 1 | 257 | 14 | 0 | 누락 0건, 추가 36건 모두 통과 |
| 캐시 제외 재실행 | 0 | 12 | 0 | 0 | HR GraphQL 서비스 12건과 Spotless 5개 모듈 통과 |
| 독립 추가 검사 | 1 | 3 | 4 | 0 | 아래 DEF-01 재현 |
| `git diff --check d5853a927 99130d8eb` | 0 | — | — | — | 공백 오류 없음 |

기준과 후보의 JUnit XML을 클래스·메서드별로 대조했다. 사용자 서비스 8건과 상태 서비스 3건이 해소됐다. [남은 실패 14건의 식별자와 예외](task_m100_243_stage4.md#잔존-실패)는 사용자 메타 9건, 그룹 이벤트 리스너 4건, 그룹 메타 1건이다. 예외 유형·전체 메시지·스택 추적이 기준과 일치했다. 수행계획에서 분리한 비교용 회귀로만 처리했다.

처음에 `UP-TO-DATE`로 표시된 검사는 주관자가 아래 명령으로 다시 실행했다.

```sh
./gradlew --offline --console=plain --rerun-tasks :now-hr:now-hr-graphql-service-default:test :now-hr:now-hr-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-hr:now-hr-persistence:spotlessCheck :now-hr:now-hr-persistence-jpa:spotlessCheck :now-hr:now-hr-graphql-service-default-controller:spotlessCheck
```

### 4. DEF-01 · 동일 연락처 재전송 시 저장과 이벤트 중복 · 수락 차단

1. 활성 직원 `u1`에 대해 `userStatus=LEAVE`와 `userEmail=work@example.com`을 함께 보낸다.
2. 첫 트랜잭션이 커밋된 뒤 동일한 요청을 한 번 더 보낸다. [H2 테스트 기반 코드](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserIntegrationSupport.java)의 `afterUserEdit`와 `afterCommit`에서 각각 저장 호출과 사용자 이벤트를 센다.
3. 두 요청을 합쳐 저장 1회, 커밋 이벤트 1회가 기대값이다. 실제로 두 번째 요청 뒤 두 값이 모두 2회였다. 검증에서 센 대상은 저장 호출과 커밋 이벤트다.

| 입력 | 기대 저장 / 이벤트 | 실제 저장 / 이벤트 | 결과 |
| --- | --- | --- | --- |
| 동일한 업무 메일 원문 | 1 / 1 | 2 / 2 | FAIL |
| 동일한 개인 메일 원문 | 1 / 1 | 2 / 2 | FAIL |
| 동일한 휴대전화 원문 | 1 / 1 | 2 / 2 | FAIL |
| 동일한 자택 전화 원문 | 1 / 1 | 2 / 2 | FAIL |
| 상태만 반복 | 1 / 1 | 1 / 1 | PASS |
| 첫 저장 후 조회된 마스킹 메일 재전송 | 1 / 1 | 1 / 1 | PASS |
| 표시값은 같지만 다른 메일 원문으로 수정 | 2 / 2 | 2 / 2 | PASS |

[HrUserJPAdapterRepository](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java) 553~557행에서 잠금 후 `convertToDTO(user, false)`로 마스킹 값을 반환한다. [DefaultHrUserService](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java) 190~214행과 239~268행은 저장된 표시값과 요청 원문을 직접 비교한다. 예를 들어 `w**k@example.com`과 `work@example.com`이 달라 프로필이 바뀌었다고 판단한다. 그 결과 상태가 같아도 저장과 EDIT 이벤트 발행으로 진행한다.

### 5. 추가 검사와 한계

검증 커밋을 `git archive`로 격리해 그 사본에만 아래 테스트를 추가했다. 기존 소스와 테스트는 유지했다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests '*HrUserContactRetryVerificationTest'
```

<details>
<summary>실행한 독립 재현 테스트 7건 보기</summary>

`now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrUserContactRetryVerificationTest.java`

```java
package com.nowone.hr.service.impl;

import static org.junit.jupiter.api.Assertions.*;

import com.nowone.hr.cmm.dto.HrUser;
import com.nowone.hr.persistence.jpa.entity.HrUserEntity;
import com.nowone.hr.service.HrUserService;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

class HrUserContactRetryVerificationTest extends HrGroupUserIntegrationSupport {
    @EnableTransactionManagement
    static class Config {}

    private final AtomicInteger saves = new AtomicInteger();
    private AnnotationConfigApplicationContext context;
    private HrUserService proxy;
    private final HrUser.DTO leave = HrUser.DTO.builder().oid("u1").userId("u1")
        .userName("u1").updateUser("actor").userStatus("LEAVE").build();

    @BeforeEach
    void wire() {
        context = new AnnotationConfigApplicationContext();
        context.register(Config.class);
        context.registerBean(JpaTransactionManager.class, () -> new JpaTransactionManager(factory));
        context.registerBean(DefaultHrUserService.class, () -> usersService);
        context.refresh();
        proxy = context.getBean(HrUserService.class);
        afterUserEdit = saves::incrementAndGet;
    }

    @AfterEach
    void close() {
        context.close();
    }

    private void repeat(HrUser.DTO request) {
        proxy.edit(request);
        assertEquals("LEAVE", tx(() -> users.get("u1", false)).getUserStatus());
        assertEquals(1, saves.get());
        assertEquals(1, userEvents.size());
        proxy.edit(request);
        assertAll(() -> assertEquals(1, saves.get(), "저장"), () -> assertEquals(1, userEvents.size(), "커밋 이벤트"));
    }

    /** 상태만 반복해 기본 멱등성에 문제가 없는지 대조한다. */
    @Test
    void stateOnly() {
        repeat(leave);
    }

    /** 휴직과 같은 업무 메일 원문을 두 번 보내면 저장과 이벤트는 첫 요청만 허용한다. */
    @Test
    void workEmail() {
        repeat(leave.toBuilder().userEmail("work@example.com").build());
    }

    /** 개인 메일 원문도 같은 입력을 반복하면 다시 저장하지 않는다. */
    @Test
    void personalEmail() {
        repeat(leave.toBuilder().personalEmail("home@example.com").build());
    }

    /** 휴대전화 원문 재요청에도 동일한 저장 생략 규칙을 적용한다. */
    @Test
    void mobilePhone() {
        repeat(leave.toBuilder().handPhone("01000000000").build());
    }

    /** 자택 전화 원문 재요청에도 동일한 저장 생략 규칙을 적용한다. */
    @Test
    void homePhone() {
        repeat(leave.toBuilder().homePhone("0200000000").build());
    }

    /** 마스킹된 기존 값을 보내는 경우 저장과 이벤트는 첫 요청만 허용한다. */
    @Test
    void maskedWorkEmail() {
        proxy.edit(leave.toBuilder().userEmail("work@example.com").build());
        String masked = tx(() -> users.get("u1", false)).getUserEmail();
        assertEquals("w**k@example.com", masked);
        proxy.edit(leave.toBuilder().userEmail(masked).build());
        assertEquals(1, saves.get());
        assertEquals(1, userEvents.size());
    }

    /** 같은 마스킹 값이라도 서로 다른 실제 메일이면 변경 사항을 저장한다. */
    @Test
    void differentOriginalSameMask() {
        proxy.edit(leave.toBuilder().userEmail("work@example.com").build());
        proxy.edit(leave.toBuilder().userEmail("walk@example.com").build());
        assertEquals(2, saves.get());
        assertEquals(2, userEvents.size());
        assertEquals("test:walk@example.com", tx(() -> em.find(HrUserEntity.class, "u1").getUserEmailEnc()));
    }
}
```

</details>

HR JPA 단독 테스트는 `NO-SOURCE`로 서비스의 H2 통합 검사를 사용했다. 관리자 SNS 검사는 승인된 범위대로 리소스 복사와 JS 축소를 제외했다. 전체 서버 기동, 운영 DB별 잠금과 고유 키, 실제 로그인 차단, [#244](https://github.com/NowOne/now-msa/issues/244)의 외부 이벤트 전달과 복구는 이번 검증에 포함하지 않았다. 제품 소스 변경이 없어 Graphify 갱신은 생략했다.

### 6. 회차 판정과 재검증 조건

**FAIL** · 구현 담당자는 연락처 원문을 같은 기준으로 정규화해 실제 변경 여부를 판별해야 한다. 새 원문을 마스킹한 뒤 표시값만 비교하면 서로 다른 메일의 변경까지 누락될 수 있다. 원문을 로그나 이벤트에 추가로 노출하지 않고 기존 마스킹 값 재전송도 보존해야 한다.

수정 후 위 7건과 승인된 필수 검사 전체를 다시 실행하고 비교용 회귀를 대조한다. 다음 결과는 이 파일에 2회차로 추가한다. 이번 검증에서는 소스 수정, 이슈 재개, 기존 승인 취소, 커밋 또는 병합을 수행하지 않았다.
