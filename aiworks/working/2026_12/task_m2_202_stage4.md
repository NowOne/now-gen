# #202 Stage 4 완료 — 저장소 기본 동작과 문서 정합성

- [Issue #202](https://github.com/NowOne/now-msa/issues/202) · `m2` · `local/task202` · [구현계획 v1](../../plans/2026_12/task_m2_202_impl.md).
- 수행계획 v1의 Stage 1~4 Batch 및 구현계획·소스·로컬 커밋 승인 범위.

## 변경 및 영향

- `CmRepository`의 `callByType`에 기본 빈 DTO 동작과 “미지원과 정상 빈 결과를 구분하지 못함”을 명시했다. `addAll`에는 이식 가능한 호출의 계약과 JPA의 null/빈 목록 무동작을 구분했다. 구현과 공개 시그니처는 바꾸지 않았다.
- `CmTreeRepository.plusSiblingSortOrder`의 존재하지 않는 `compOid` 설명을 제거하고 `CmSolidCacheRepository.removeByKey`에 삭제 키 계약을 추가했다.
- 신규 `CmRepositoryContractTest`는 기본 메서드가 인자를 받아 빈 DTO를 반환하며 다른 저장소 메서드를 호출하지 않음을 검증한다. 기존 `AbstractJPAAdapterAddAllTest`도 통과했다.

## 검증 결과

- 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-repository:test --tests com.nowone.cm.persistence.CmRepositoryContractTest --rerun :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageOffsetContractTest --tests com.nowone.cm.data.jpa.persistence.abst.AbstractJPAAdapterAddAllTest --rerun :now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck`.
- 포맷 미리보기와 동일 명령 `--dry-run` 종료 0. 지정한 테스트 태스크만 계획했다.
- 실제 명령 종료 **0**(48초), `now-msa-task202-stage4.log`. JUnit XML에서 기본 메서드 1건·JPA 21건, **22건 통과**(실패·오류·건너뜀 0), 네 모듈 Spotless 통과.
- Stage 4에서는 트리·캐시의 런타임 코드와 테스트를 바꾸지 않았으므로 Stage 2의 REST/트리 검증 3건과 Stage 3의 캐시 검증 17건을 재사용한다(스위트 중복 제외 총 42건). Graphify 결과는 최종 보고서에 기록한다. 공유 DB·외부 호출 및 GenTest는 수행하지 않았다.
