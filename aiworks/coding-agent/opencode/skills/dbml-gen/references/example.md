# 예시

저장소 루트에서 실행한다. Windows에서는 `./gradlew.bat`을 사용한다.

```sh
./gradlew :now-misc:now-cm-gen:previewSources -Ptable=now_sync_connector -Partifacts=dto,jpa_entity
./gradlew :now-misc:now-cm-gen:previewProject -Pdomain=hr -PwithSources=true
```

신규 파일을 요청받은 경우에만 [실행 절차](execution-workflow.md)를 따른다.
