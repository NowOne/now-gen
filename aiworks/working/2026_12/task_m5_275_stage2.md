# #275 · m5 · local/task275 · 2단계

기본 스키마 탐색 후 연결을 반환하고 앱에 속하는 메뉴만 조회한다. 관리자·권한 시험 59건이 통과해 브라우저에서 실제 로그인을 확인한다.

```text
[ID] → [회사별 스키마] → [CMS 조회]
                     └ [사용자와 앱 일치] → [메뉴 캐시 적중]
                       [앱 불일치] → [앱별 퍼미션 조회]
```

CompanyPoolTest에서 JpaConfig 초기화 후 사용 중인 연결은 기대 0개, 실제 1개였다. try-with-resources 적용 후 한 연결에서 A·B·A 전환과 없는 스키마 오류 뒤 PUBLIC 복원을 확인했다. CompanyIsolationTest에서 앱 A에 앱 B 메뉴도 보였다. AbstractHttpModelService와 ResourceMenuNodeInterService가 Client를 넘기고 AM이 기존 앱별 쿼리를 호출한다. 사용자마다 마지막 앱 한 건만 저장하며 무효화할 때 기존 목록과 함께 지운다.

```java
.filter(entry -> clientOid.equals(entry.clientOid()))
```

- ./gradlew --offline --console=plain -q :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*CompanyIsolationTest' --tests '*CompanyPoolTest' --tests '*AmAuthorizationWiringTest' :now-am:now-am-inter-default:test --rerun --tests '*DefaultAmModelInterService*Test' :now-am:now-am-service-default:test --rerun --tests '*DefaultAmCacheInvalidationServiceTest'
- 관리자 5건, AM 44+10건 통과. CMS sameNotice의 A·B·A 값과 타사 전용 키의 null, 메뉴 원본 변경 전후 캐시 적중과 무효화 확인. 단계 quick 320, gate 567, boundaries 10, architecture 3건 통과.
- Graphify는 누적 변경 후 실행한다. 앱은 기존 서버별 기본 설정을 따른다. 도메인별 동적 Client 결정은 #282 범위다.

최초 승인한 Full HIGH v1 범위에서 Skill Router, Java 코딩 규칙과 TDD를 적용했다. JDK 25, H2, 오프라인 Gradle 환경에서 자체 검사 PASS. 중간 독립 검증 대상은 없으며 전체 후보에서 verify를 수행한다. 품질 대시보드는 로컬 aiworks/quiality/2026-12-17/hyper-waterfall/10-25-30_all/index.html이다. 기준 커밋 36cfa4b58adc4e0a8887f1cb02bffd761f39d75c으로 python -B scripts/quality/waterfall.py stage --base 36cfa4b58adc4e0a8887f1cb02bffd761f39d75c --domain all --offline을 실행했다. 후보 4c6351907b8b8ef4999b2825eddb7bcfb4548d4f와 커밋의 결과 기록 외 차이는 상태 파일에 대조한다.
