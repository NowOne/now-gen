# #275 · m5 · local/task275 · 1단계

전역 ID 중복과 회사 매핑 누락을 차단했다. CompanyLoginTest 세 건과 단일 스키마 회귀가 통과해 풀 재사용 시험으로 진행한다.

```text
[ID] → [전역 유일 제약] → [회사 검증] → [회사별 스키마]
                         └ 누락 → 거부
```

- 두 LoginUserInfoEntity에 DBML의 uk_login_user_user_id를 반영했다. 운영 DB의 기존 중복 검사와 제약 배포는 제외했다.
- DefaultAuthInterService는 공백 회사, DefaultSchemaInterService는 다중 구성의 미매핑 회사를 거부한다. 매핑이 없는 단일 구성은 기본값을 유지한다.
- CompanyLoginTest의 중복 저장과 공백 회사·스키마 누락은 각각 예외 없이 성공해 실패했다. 최초 데이터의 two_factor_yn 누락은 재현에서 제외했다. 수정 후 세 건 모두 통과했다.
- `./gradlew --offline --console=plain -q :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*CompanyLoginTest' :now-cm:now-cm-multi-tenant:test --rerun :now-login:now-login-inter-default:test --rerun --tests '*DefaultLoginUserInterServiceTest' :now-login:now-login-persistence-jpa-entity-schema:compileJava`로 로그인 검증 2건과 기존 20+9건 통과, 스키마 변형 컴파일 성공. 세 번째 시험 추가 후 같은 관리자 필터로 3건 통과. 기준선 1,115건과 단계 quick 320, gate 567, boundaries 10, architecture 3건 통과. Graphify는 운영 변경이 모인 뒤 갱신한다.

```java
if (compOid == null || compOid.isBlank()) {
    throw new CmException(CmErrorCode.USER_NOT_FOUND);
}
```

최초 승인한 Full HIGH v1 범위에서 Skill Router, Java 코딩 규칙과 TDD를 적용했다. JDK 25, H2, 오프라인 Gradle 환경에서 자체 검사 PASS. 중간 독립 검증 대상은 없으며 전체 후보에서 verify를 수행한다. 품질 대시보드는 로컬 aiworks/quiality/2026-12-17/hyper-waterfall/10-25-30_all/index.html이다. 기준 커밋 36cfa4b58adc4e0a8887f1cb02bffd761f39d75c으로 python -B scripts/quality/waterfall.py stage --base 36cfa4b58adc4e0a8887f1cb02bffd761f39d75c --domain all --offline을 실행했다. 후보 3fbd1699659cdc84372a523b8a8c118eb6bb0b83와 커밋의 결과 기록 외 차이는 상태 파일에 대조한다.
