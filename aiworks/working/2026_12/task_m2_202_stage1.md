# #202 Stage 1 완료 — 조회 상한 계약 명확화

- [Issue #202](https://github.com/NowOne/now-msa/issues/202) · `m2` · `local/task202` · [구현계획 v1](../../plans/2026_12/task_m2_202_impl.md).
- 승인: 수행계획 v1 Stage 1~4 Batch 및 구현계획·소스·단계별 로컬 커밋 승인 범위.

## 변경 및 영향

- `now-cm/now-cm-repository/src/main/java/com/nowone/cm/persistence/CmRepository.java`: `list`와 `listWithPage`의 JPA 페이징 기준, 플래그 우선순위 및 단독 `limit`이 상한을 보장하지 않음을 문서화했다. 메서드 동작 및 시그니처는 그대로다.
- `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/JpaPageContractTest.java`: JPA 대역으로 `needPage=false`의 전체 정렬 경로, `needPage=true`의 page/size 적용을 검증한다. 기존 명시 offset/limit 경로는 유지했다.
- `GqlBatchLoadHelper.java:115–117`은 `needPage(true).offset(0).limit(...)`를 사용한다. `DefaultCmsWebhookEventService.java:143–147,188–203`은 JPA 기준으로 조회 상한을 보장하지 않는 `.limit(limit)` 단독 호출이 있고, 후자만 최종 스트림 상한을 추가 적용한다. 호출자 검토만 수행했으며 CMS는 변경하지 않았다.

## 검증 결과

- 기준선: 대상 컴파일, 지정 회귀 테스트와 네 모듈 Spotless 모두 종료 0. 두 검증 호출의 초기 중단은 [중단·재개 기록](../../report/2026_12/task_m2_202_report.md)에 별도 보존했다.
- 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --rerun :now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck`
- 첫 실행의 Spotless 실패는 작업 트리에 섞인 줄바꿈이었다. 작업지시자의 재검증 승인에 따라 대상 두 Java 파일의 줄바꿈만 CRLF로 통일했다.
- 동일 명령 재실행 종료 0(44초). 결과 XML: `now-cm/now-cm-data-jpa/build/test-results/test/`의 `JpaPageContractTest` 4건, `JpaPageOffsetContractTest` 7건(중첩 포함), `AbstractJPAAdapterAddAllTest` 10건(중첩 포함). **21건 통과 / 실패 0 / 오류 0 / 건너뜀 0**. 네 모듈 Spotless 및 `git diff --check HEAD` 통과. 로그: `now-msa-task202-stage1-retry.log`.
- 검증은 로컬이며 실제 운영 데이터의 결과나 그 성능을 입증하지 않는다. GenTest·원격 호출·운영 DB 미실행. Graphify는 변경 범위가 확정된 뒤 최종 검증 시 갱신한다.
