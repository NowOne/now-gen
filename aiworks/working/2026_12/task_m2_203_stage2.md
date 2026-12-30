# #203 Stage 2 — Share 일반 편집의 트리 구조 보존

- [NowOne/now-msa #203](https://github.com/NowOne/now-msa/issues/203) · `m2` (V1.0.0) · `local/task203` · 수행계획 v1 Batch Stage 2

## 변경 및 영향

`DefaultShareGroupService.edit`는 대상을 한 번 조회하고 기존 부모·경로·깊이·형제 순서를 저장 요청에 복사한다. 부모가 생략됐거나 동일하면 일반 속성만 변경한다. 명시한 부모가 다르면 저장 전에 `INVALID_STATUS(parentOid)`로 거절하며, 대상이 없으면 `DATA_NOT_FOUND(oid)`를 유지한다. 별도 `changeParentOrder`, 기존 트랜잭션, 저장 후 `EDIT` 이벤트는 유지했다. 생산 소스와 테스트 각 한 파일만 변경했다.

## 검증

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests com.nowone.share.service.impl.DefaultShareGroupServiceTest :now-share:now-share-service-default:spotlessCheck
```

- 사전 `--dry-run` 종료 0. 첫 실제 실행에서는 Mockito 기본형 매처가 원인이 되어 7개 중 6개가 실패(종료 1)해 보류했다. 사용자 승인 후 `anyInt()`로 변경해 테스트 7개가 모두 통과했지만 파일 줄바꿈 검사로 명령은 다시 종료 1이었다.
- 별도 승인 후 `-PspotlessIdeHook=<DefaultShareGroupServiceTest.java 절대 경로>`로 `:now-share:now-share-service-default:spotlessJavaApply`를 해당 파일에만 적용했다. 사전 및 실제 적용 종료 0, 줄바꿈 외 내용은 동일했다.
- 정착 상태에서 위 명령은 종료 0. 포맷만 변경되어 테스트는 `UP-TO-DATE`였다. 동일 코드 내용에서 실행한 XML(`now-share/now-share-service-default/build/test-results/test/TEST-com.nowone.share.service.impl.DefaultShareGroupServiceTest.xml`)은 통과 7, 실패·오류·건너뜀 0이고, `spotlessCheck`는 이번에 실제 실행해 통과했다.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 0, 그래프 42,204 노드, HTML 없음. 이 실행 이후 변경은 줄바꿈 통일뿐이다. 일부 Gradle/SQL 추출 경고가 있었고 그래프 산출물은 커밋하지 않는다.
- 격리 DB에서 편집 결과를 재조회하고 실제 이동·롤백을 확인하는 작업은 Stage 3 범위다. 현재 단위 테스트는 운영 DB나 동시 변경의 무결성을 보장하지 않는다.
