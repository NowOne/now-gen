# #202 Stage 3 완료 — 만료 캐시 삭제 계약 검증

- [Issue #202](https://github.com/NowOne/now-msa/issues/202) · `m2` · `local/task202` · [구현계획 v1](../../plans/2026_12/task_m2_202_impl.md).
- 수행계획 v1의 Stage 1~4 Batch 및 구현계획·소스·로컬 커밋 승인 범위.

## 변경 및 영향

- `CmSolidCacheRepository.removeExpiresAt`에 삭제 상한과 대상 선택의 순서 미보장을 명시했다. `removeOldest`의 FIFO 계약과 기존 SQL·인덱스·DBML은 그대로다.
- `ShareCacheTtlContractTest`가 DB 캐시·Solid 캐시 각각에서 만료 3건, 미만료·영구 각 1건으로 검증한다. 0·음수 무동작, 상한 2건과 만료 잔존 수, 후속 정리·빈 결과, 미만료·영구 항목 보존을 확인한다. 어떤 ID가 먼저 삭제되는지는 가정하지 않는다.

## 검증 결과

- 명령: `.\gradlew.bat --offline --no-daemon --console=plain :now-share:now-share-persistence-jpa:test --tests com.nowone.share.persistence.jpa.ShareCacheTtlContractTest --tests com.nowone.share.persistence.jpa.ShareCacheKeyContractTest --rerun :now-cm:now-cm-repository:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck :now-cm:now-cm-restclient-service:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck`.
- 해당 테스트와 Spotless는 착수 태스크 그래프에 포함됐다. 변경 대상 두 모듈의 비변경 `spotlessJava` 미리보기 종료 0, 포맷 차이 산출물 없음(`now-msa-task202-stage3-format-preview.log`).
- 실제 명령 종료 **0**(46초), `now-msa-task202-stage3.log`. share JPA의 JUnit XML에서 TTL 10건(신규 삭제 경계 2건 포함), 키 7건, **총 17건 통과**(실패·오류·건너뜀 0), 네 모듈 Spotless 통과.
- H2 결과는 운영 DB SQL·실행계획을 보장하지 않는다. GenTest, 공유 DB, 운영 인프라 미실행. Graphify는 최종 결과 확정 뒤 갱신한다.
