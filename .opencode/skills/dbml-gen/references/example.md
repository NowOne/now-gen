# 예시

저장소 루트에서 실행한다. Windows에서는 `./gradlew.bat`을 사용한다.

```sh
./gradlew :now-cm-gen:previewSources -Ptable=now_sync_connector -Partifacts=dto,jpa_entity -PoutputDir=build/now-gen-preview
./gradlew :now-cm-gen:previewProject -Pdomain=hr -PwithSources=true -PoutputDir=build/now-gen-preview
```

신규 파일을 요청받은 경우에만 [실행 절차](execution-workflow.md)를 따른다.
