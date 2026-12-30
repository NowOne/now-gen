# 영속 캐시 그룹 조회의 만료 항목 제외

2026-12-14 · Light · MEDIUM · `fix/share-group-expiry` · 기준 `local/devel` @ `4bf5ce59d`

사용자의 그룹 캐시 만료 항목 제외 요청에 따라 `getByGroup`의 반환 기준을 단건 조회와 맞췄다. 테스트 124건이 통과했으며 로컬 통합 승인을 기다린다.

## 동작과 영향

- `DefaultSharePersistCacheInterService`는 목록을 받은 뒤 기준 시각을 한 번 읽고 만료 시각이 그 시각과 같거나 이른 항목을 제외한다. 무기한 항목과 남은 시간이 있는 항목은 유지한다. 인터페이스 설명과 [캐시 개발 문서](../../../docs/reference/now-share/cache.md)에도 같은 기준을 적용했다.
- 저장소에서 DTO에 만료 시각을 전달하는 것을 확인했다. 기존 그룹 조회 한 번과 키 접두사 검사를 유지하며 조회 시 삭제하지 않는다. 그룹 삭제와 만료 배치에는 변화가 없다. 만료된 행도 정리 전까지는 DB에서 읽는다.
- 모듈 포맷 검사에서 발견한 `DefaultShareSolidCacheInterService`의 기존 공백 두 줄을 정리했다. `git diff -w`로 해당 파일의 로직이 동일함을 확인했다.

## 검증

수정 전 `DefaultSharePersistCacheInterServiceTest` 9건 중 신규 테스트 1건이 실패했다. 만료 1ms 전·정각·1ms 후·무기한을 함께 조회하면 4건 모두 반환됐다. 수정 후 유효한 2건만 반환하고 시각을 한 번 읽는지 확인했다. 기존 그룹 삭제 위임 검증도 통과했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-inter:spotlessCheck :now-share:now-share-inter-default:spotlessCheck --continue
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --check
```

테스트 124건 모두 통과, 두 모듈 Spotless 통과, 문서 188개와 링크 2,825개 검사 오류 0건, 공백 검사 통과. 초기 Graphify 질의가 지연되어 그래프 파일과 소스를 직접 확인했고 작업 트리에서 `graphify update .`를 완료했다. 운영 DB는 사용하지 않았다.
