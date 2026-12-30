# #160 구현계획 v1 — 페이지 계약 검증

`m100` · `local/task160` · [수행계획 v1](task_m100_160.md). 수행계획 및 Stage 1~3의 Batch 범위 승인 완료. 구현계획·테스트 소스 변경·단계 커밋은 별도 승인 대기다.

## Stage 1 — 기준선과 분기 확정

두 모듈의 오프라인 빌드 작업 그래프를 확인한 뒤 기준선 빌드 및 XML 건수를 기록한다. 소스 생성 또는 외부 연동 작업이 있으면 실행하지 않는다.

`SearchParam.getOffset/getLimit`이 `needPage`에 따라 page/size를 offset/limit으로 계산하므로, JPA `toPageable`의 `page-1` 코드가 모든 요청에 적용된다고 가정하지 않는다. `list`와 `listWithPage`를 분리해 실제 도달 분기와 입력을 표로 정리한다.

## Stage 2 — 특성 테스트와 비교표

- `DefaultMapDataServiceTest`에서 동일 순서의 ID 1~5, 명시적 ID 오름차순, 크기 2를 사용해 로컬의 실제 행 ID·페이지 번호·크기·전체 건수를 검증한다.
- `JpaPageContractTest`에서 동일 데이터와 검색 입력을 사용한다. 공개 조회 경계에서 기존 Mockito로 저장소 호출 형식(`Sort`/`Pageable`) 및 offset/size를 캡처하고 제어된 반환값으로 `PageResult` 변환을 검증한다. 쿼리 인자, 가짜 저장소가 반환한 행, 응답 메타데이터를 분리한다. 가짜 저장소 결과는 DB 실행 증거가 아니다.
- `page=0`, `page=1`, 이후 페이지, `page`와 충돌하는 명시 offset(페이지 크기의 배수가 아닌 값 포함), `needPage=false/true`를 실제 공개 진입점에서 대조한다. 무페이징 호출 여부도 별도 기록한다. 동일 결과를 강제하지 않고 실제 분기별 관찰값을 고정한다.
- 테스트 두 파일 이외의 소스는 수정하지 않는다. 새 의존성·DB·운영 코드 변경이 필요하면 `BLOCKED`로 중단한다.

## Stage 3 — 검증 및 보고

두 모듈 빌드를 다시 실행해 기존 및 신규 테스트, 포맷, 패키징을 확인한다. 최종 보고서에 요청·분기·offset/limit·행·응답 번호와 각 근거를 표로 정리한다. 공개 계약 또는 JPA 변경의 필요성은 권고로만 기록한다. HTML 없이 Graphify를 갱신하고 그 산출물은 커밋하지 않는다.

## 명령과 중단 기준

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build :now-cm:now-cm-data-jpa:build --dry-run
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build :now-cm:now-cm-data-jpa:build
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:test --tests com.nowone.cm.data.service.DefaultMapDataServiceTest :now-cm:now-cm-data-jpa:test --tests com.nowone.cm.data.jpa.persistence.abst.JpaPageContractTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:spotlessCheck :now-cm:now-cm-data-jpa:spotlessCheck
.\gradlew.bat --offline --console=plain :now-cm:now-cm-data:build :now-cm:now-cm-data-jpa:build --rerun-tasks
$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .
git diff --check
```

단계 완료 검증은 종료 0, 대상 XML 실실행 및 실패·오류·건너뜀 0, 허용 파일 목록 일치를 요구한다. 실패하면 미완료 단계 커밋 없이 중단한다. 기존 단계 커밋이 롤백 단위다. 통합·push·Issue 종료는 별도 승인이다.
